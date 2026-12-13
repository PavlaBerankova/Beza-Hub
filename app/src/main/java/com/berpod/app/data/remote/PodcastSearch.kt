package com.berpod.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** One podcast found by name: what the result list shows, and the RSS feed it adds. */
data class PodcastSearchHit(
    val title: String,
    val author: String?,
    val imageUrl: String?,
    val feedUrl: String
)

/** The most an answer from Apple may weigh; 15 results are some 50 kB. */
private const val MAX_SEARCH_BYTES = 1L * 1024 * 1024

/** How many results a search shows. */
const val PODCAST_SEARCH_LIMIT = 15

/**
 * The podcasts in an iTunes search answer. Results without a web feed address are left out (Apple lists some
 * shows it only streams itself), and every text is capped like anything else from outside.
 */
fun parseItunesSearch(json: String): List<PodcastSearchHit> {
    val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
    return (0 until results.length()).mapNotNull { i ->
        val item = results.optJSONObject(i) ?: return@mapNotNull null
        val feedUrl = item.optString("feedUrl").trim().takeIf { it.length <= FeedLimits.URL && isWebUrl(it) }
            ?: return@mapNotNull null
        val title = item.optString("collectionName").ifBlank { item.optString("trackName") }.trim()
            .takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        PodcastSearchHit(
            title = title.capped(FeedLimits.SHORT_TEXT),
            author = item.optString("artistName").trim().takeIf { it.isNotEmpty() }?.capped(FeedLimits.SHORT_TEXT),
            imageUrl = listOf("artworkUrl600", "artworkUrl100").map { item.optString(it).trim() }
                .firstOrNull { it.length <= FeedLimits.URL && isWebUrl(it) },
            feedUrl = feedUrl
        )
    }.distinctBy { it.feedUrl }.take(PODCAST_SEARCH_LIMIT)
}

/**
 * Finds podcasts by name through Apple's public iTunes search (no key, no account): the same service the app
 * already asks when an Apple Podcasts link is pasted. Czech store first, so Czech shows come up.
 */
class PodcastSearch(
    private val client: OkHttpClient = appHttpClient(readTimeoutSeconds = 20).newBuilder().callTimeout(30, TimeUnit.SECONDS).build()
) {

    suspend fun search(term: String): Result<List<PodcastSearchHit>> = runCatching {
        val url = "https://itunes.apple.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("media", "podcast")
            .addQueryParameter("entity", "podcast")
            .addQueryParameter("country", "CZ")
            .addQueryParameter("limit", (PODCAST_SEARCH_LIMIT + 5).toString())
            .addQueryParameter("term", term.trim().take(200))
            .build()
        val json = withContext(Dispatchers.IO) {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Apple Podcasts odpověděl ${response.code}")
                val source = response.body.source()
                if (source.request(MAX_SEARCH_BYTES + 1)) throw ResponseTooLargeException()
                source.buffer.readUtf8()
            }
        }
        withContext(Dispatchers.Default) { parseItunesSearch(json) }
    }
}
