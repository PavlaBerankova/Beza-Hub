package com.berpod.app.data.remote

import com.prof18.rssparser.RssParser
import com.prof18.rssparser.model.RssChannel
import com.prof18.rssparser.model.RssItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import kotlin.coroutines.cancellation.CancellationException

/** Like [normalizeSourceUrl], but a bare "@handle" is turned into a youtube.com channel address first. */
fun normalizeChannelUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.startsWith("@") && trimmed.length > 1 && !trimmed.contains(' ')) {
        return normalizeSourceUrl("https://www.youtube.com/$trimmed")
    }
    return normalizeSourceUrl(trimmed)
}

/** What a YouTube video id looks like; it ends up in the player's JavaScript, so nothing else may pass. */
private val youtubeIdPattern = Regex("[A-Za-z0-9_-]{6,20}")

/** What a YouTube channel id looks like ("UC" and 22 more characters; a little leeway). */
private val channelIdPattern = Regex("[A-Za-z0-9_-]{1,64}")

data class ParsedYoutubeVideo(
    val guid: String,
    val title: String,
    val videoId: String,
    val videoUrl: String,
    val thumbnailUrl: String?,
    val description: String?,
    val pubDateMillis: Long?
)

/** A channel found at an address: the feed's own URL (not the page's), its id, name and videos. */
data class ParsedYoutubeChannel(
    val feedUrl: String,
    val channelId: String?,
    val title: String,
    val channelUrl: String?,
    val thumbnailUrl: String?,
    val videos: List<ParsedYoutubeVideo>
)

interface YoutubeChannelFetcher {
    /** Reads [url] as a feed, or as a channel page whose <link rel="alternate"> points to one. */
    suspend fun resolve(url: String): ParsedYoutubeChannel

    /** The channel's picture from its page (the feed has none); null when it can't be found. */
    suspend fun findAvatar(channelUrl: String): String? = null
}

class YoutubeChannelLoader(
    private val rssParser: RssParser = RssParser(),
    private val documentLoader: FeedDocumentLoader = FeedDocumentLoader(),
    private val avatarFinder: ChannelAvatarFinder = ChannelAvatarFinder()
) : YoutubeChannelFetcher {

    override suspend fun resolve(url: String): ParsedYoutubeChannel {
        val document = documentLoader.resolve(url)
        return withContext(Dispatchers.Default) { toChannel(document.url, rssParser.parse(document.text)) }
    }

    /** A missing picture is not worth failing anything over, so any error just means "no picture". */
    override suspend fun findAvatar(channelUrl: String): String? = try {
        avatarFinder.find(channelUrl)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun toChannel(feedUrl: String, channel: RssChannel): ParsedYoutubeChannel {
        // The id goes into an address and the database: only what a channel id can look like passes.
        val channelId = channel.youtubeChannelData?.channelId?.trim()?.takeIf { channelIdPattern.matches(it) }
        val videos = channel.items.asSequence().mapNotNull(::toVideo).take(FeedLimits.VIDEOS_PER_FETCH).toList()
        require(videos.isNotEmpty()) { "Na této adrese není YouTube kanál" }
        return ParsedYoutubeChannel(
            feedUrl = feedUrl,
            channelId = channelId,
            title = (channel.title?.trim()?.takeIf { it.isNotEmpty() } ?: hostOf(feedUrl)).capped(FeedLimits.SHORT_TEXT),
            channelUrl = channelId?.let { "https://www.youtube.com/channel/$it" },
            thumbnailUrl = webUrlOrNull(channel.image?.url)?.takeIf { it.length <= FeedLimits.URL },
            videos = videos
        )
    }

    private fun toVideo(item: RssItem): ParsedYoutubeVideo? {
        val data = item.youtubeItemData ?: return null
        val videoId = data.videoId?.trim()?.takeIf { youtubeIdPattern.matches(it) } ?: return null
        val title = (data.title ?: item.title)?.trim()?.takeIf { it.isNotEmpty() }?.capped(FeedLimits.SHORT_TEXT) ?: return null
        return ParsedYoutubeVideo(
            guid = (item.guid?.takeIf { it.isNotBlank() } ?: videoId).capped(FeedLimits.SHORT_TEXT),
            title = title,
            videoId = videoId,
            videoUrl = webUrlOrNull(data.videoUrl)?.takeIf { it.length <= FeedLimits.URL } ?: "https://www.youtube.com/watch?v=$videoId",
            thumbnailUrl = webUrlOrNull(data.thumbnailUrl)?.takeIf { it.length <= FeedLimits.URL },
            description = data.description?.takeIf { it.isNotBlank() }.cappedOrNull(FeedLimits.DESCRIPTION),
            pubDateMillis = item.pubDate?.let(::parseFeedDateMillis)
        )
    }

    private fun hostOf(url: String): String = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull() ?: url
}
