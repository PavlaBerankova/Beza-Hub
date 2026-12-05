package com.berpod.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI

private val appleIdPattern = Regex("(?:^|[/?&])id(\\d{3,})")
private val feedUrlField = Regex("\"feedUrl\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

private fun hostOf(url: String): String? = runCatching { URI(url).host?.lowercase() }.getOrNull()

/** The show's id in an Apple Podcasts link (podcasts.apple.com/cz/podcast/name/id1234567890); null for other links. */
fun applePodcastId(url: String): String? {
    val host = hostOf(url) ?: return null
    if (host != "podcasts.apple.com" && host != "itunes.apple.com") return null
    val path = runCatching { URI(url).rawPath.orEmpty() + "?" + URI(url).rawQuery.orEmpty() }.getOrNull() ?: return null
    return appleIdPattern.find(path)?.groupValues?.get(1)
}

/** Whether the link points at Spotify, which publishes no RSS feed to subscribe to. */
fun isSpotifyLink(url: String): Boolean = hostOf(url)?.let { it == "open.spotify.com" || it == "spotify.link" } == true

/** The RSS address in an iTunes lookup answer; null when Apple doesn't know one. */
fun parseItunesFeedUrl(json: String): String? =
    feedUrlField.find(json)?.groupValues?.get(1)
        ?.replace("\\/", "/")
        ?.trim()
        ?.takeIf { isWebUrl(it) }

/**
 * Turns a link to a podcast directory into the podcast's RSS feed: Apple Podcasts is asked through the public
 * iTunes lookup API; Spotify gets a clear message, as it keeps its shows to itself. Other links pass unchanged.
 */
class PodcastDirectoryLinks(private val client: OkHttpClient = appHttpClient(readTimeoutSeconds = 20)) {

    suspend fun toFeedUrl(url: String): String {
        if (isSpotifyLink(url)) {
            throw IllegalArgumentException(
                "Spotify nezveřejňuje RSS zdroje. Najděte podcast na webu autora nebo v Apple Podcasts a vložte tu adresu."
            )
        }
        val appleId = applePodcastId(url) ?: return url
        val json = withContext(Dispatchers.IO) {
            val request = Request.Builder().url("https://itunes.apple.com/lookup?id=$appleId&entity=podcast").build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw java.io.IOException("Apple Podcasts odpověděl ${response.code}")
                response.body.string()
            }
        }
        return parseItunesFeedUrl(json)
            ?: throw IllegalArgumentException("Apple Podcasts k tomuto podcastu nezveřejňuje RSS zdroj")
    }
}
