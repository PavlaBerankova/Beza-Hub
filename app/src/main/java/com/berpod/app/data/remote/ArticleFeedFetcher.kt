package com.berpod.app.data.remote

import com.prof18.rssparser.RssParser
import com.prof18.rssparser.model.RssChannel
import com.prof18.rssparser.model.RssItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI

data class ParsedArticle(
    val guid: String,
    val title: String,
    val link: String?,
    val author: String?,
    val pubDateMillis: Long?,
    val summary: String?,
    val content: String?
)

/** A source found at an address: the feed's own URL (not the page's), its name, site and articles. */
data class ParsedArticleFeed(
    val feedUrl: String,
    val title: String,
    val siteUrl: String?,
    val imageUrl: String?,
    val articles: List<ParsedArticle>
)

interface ArticleFeedFetcher {
    /** Reads [url] as a feed, or as a web page whose <link rel="alternate"> points to one. */
    suspend fun resolve(url: String): ParsedArticleFeed
}

class ArticleFeedLoader(
    private val rssParser: RssParser = RssParser(),
    private val documentLoader: FeedDocumentLoader = FeedDocumentLoader()
) : ArticleFeedFetcher {

    override suspend fun resolve(url: String): ParsedArticleFeed {
        val document = documentLoader.resolve(url)
        return withContext(Dispatchers.Default) { toFeed(document.url, rssParser.parse(document.text)) }
    }

    private fun toFeed(feedUrl: String, channel: RssChannel): ParsedArticleFeed {
        // Everything from the feed is cut to size before it can reach the database (see FeedLimits).
        val siteUrl = webUrlOrNull(channel.link)?.takeIf { it.length <= FeedLimits.URL }
        return ParsedArticleFeed(
            feedUrl = feedUrl,
            title = (channel.title?.trim()?.takeIf { it.isNotEmpty() } ?: siteUrl?.let(::hostOf) ?: hostOf(feedUrl))
                .capped(FeedLimits.SHORT_TEXT),
            siteUrl = siteUrl,
            imageUrl = webUrlOrNull(channel.image?.url)?.takeIf { it.length <= FeedLimits.URL },
            articles = channel.items.asSequence().mapNotNull(::toArticle).take(FeedLimits.ARTICLES_PER_FETCH).toList()
        )
    }

    private fun toArticle(item: RssItem): ParsedArticle? {
        val title = item.title?.trim()?.takeIf { it.isNotEmpty() }?.capped(FeedLimits.SHORT_TEXT) ?: return null
        val link = webUrlOrNull(item.link)?.takeIf { it.length <= FeedLimits.URL }
        return ParsedArticle(
            guid = (item.guid?.takeIf { it.isNotBlank() } ?: link ?: "fallback:${(title + item.pubDate.orEmpty()).hashCode()}")
                .capped(FeedLimits.SHORT_TEXT),
            title = title,
            link = link,
            author = item.author?.trim()?.takeIf { it.isNotEmpty() }.cappedOrNull(FeedLimits.SHORT_TEXT),
            pubDateMillis = item.pubDate?.let(::parseFeedDateMillis),
            summary = item.description?.takeIf { it.isNotBlank() }.cappedOrNull(FeedLimits.ARTICLE_TEXT),
            content = item.content?.takeIf { it.isNotBlank() }.cappedOrNull(FeedLimits.ARTICLE_TEXT)
        )
    }

    private fun hostOf(url: String): String = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull() ?: url
}
