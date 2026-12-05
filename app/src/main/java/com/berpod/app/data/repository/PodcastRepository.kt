package com.berpod.app.data.repository

import com.berpod.app.data.local.PodcastFeedDao
import com.berpod.app.data.local.PodcastFeedEntity
import com.berpod.app.data.opml.OpmlFeed
import com.berpod.app.data.remote.FeedFetcher
import com.berpod.app.data.remote.PodcastDirectoryLinks
import com.berpod.app.data.remote.ParsedFeedMeta
import com.berpod.app.data.remote.normalizeSourceUrl
import kotlinx.coroutines.flow.Flow

class PodcastRepository(
    private val dao: PodcastFeedDao,
    private val feedFetcher: FeedFetcher,
    /** Apple Podcasts / Spotify links → the RSS feed behind them; null skips that step (tests). */
    private val directoryLinks: PodcastDirectoryLinks? = null
) {

    fun observeFeeds(): Flow<List<PodcastFeedEntity>> = dao.observeAll()

    fun observeFeed(feedId: Long): Flow<PodcastFeedEntity?> = dao.observeById(feedId)

    suspend fun getFeedById(feedId: Long): PodcastFeedEntity? = dao.getById(feedId)

    /**
     * Finds the podcast behind an address the user typed (a feed, a web page or an Apple Podcasts link),
     * without saving it.
     */
    suspend fun resolve(rawUrl: String): Result<ParsedFeedMeta> = runCatching {
        val url = requireNotNull(normalizeSourceUrl(rawUrl)) { "Zadejte adresu webu nebo RSS" }
        feedFetcher.fetchAndParse(directoryLinks?.toFeedUrl(url) ?: url)
    }

    /** Whether a podcast with this exact feed address is already added. */
    suspend fun isAdded(rssUrl: String): Boolean = dao.existsByUrl(rssUrl)

    /** Every podcast as an OPML entry, alphabetically, for the export. */
    suspend fun exportEntries(): List<OpmlFeed> =
        dao.getAll().sortedBy { it.title.lowercase() }.map { OpmlFeed(it.rssUrl, it.title) }

    suspend fun addFeed(meta: ParsedFeedMeta): Result<Long> = runCatching {
        require(!dao.existsByUrl(meta.feedUrl)) { "Tento podcast už je přidaný" }
        val now = System.currentTimeMillis()
        dao.insert(
            PodcastFeedEntity(
                rssUrl = meta.feedUrl,
                title = meta.title,
                imageUrl = meta.imageUrl,
                description = meta.description,
                dateAdded = now,
                lastFetchedAt = now,
                author = meta.author
            )
        )
    }

    /**
     * Points an existing podcast at a different feed address, keeping its episodes, tags and progress.
     * The new address is fetched first, so one that doesn't work is rejected instead of saved.
     */
    suspend fun updateRssUrl(feedId: Long, rawUrl: String): Result<Unit> = runCatching {
        val url = requireNotNull(normalizeSourceUrl(rawUrl)) { "Zadejte adresu webu nebo RSS" }
        val meta = feedFetcher.fetchAndParse(url)
        require(!dao.existsByUrlExcept(meta.feedUrl, feedId)) { "Tento podcast už je přidaný" }
        dao.updateRssUrl(feedId, meta.feedUrl)
    }

    /** Saves the podcast's custom link; a null [url] removes it (and its title). */
    suspend fun setLink(feedId: Long, title: String?, url: String?) {
        if (url == null) dao.updateLink(feedId, null, null) else dao.updateLink(feedId, title, url)
    }

    /** Marks or unmarks that the user pays a subscription for the podcast. */
    suspend fun setPaidSubscription(feedId: Long, paid: Boolean) = dao.updatePaidSubscription(feedId, paid)

    /** Deletes the podcast; its episodes, queue entries, tags and download rows go with it (cascading deletes). */
    suspend fun deleteFeed(feedId: Long) {
        dao.getById(feedId)?.let { dao.delete(it) }
    }

    /** Resolves and adds in one step. */
    suspend fun addFeed(rawUrl: String): Result<Long> = resolve(rawUrl).mapCatching { addFeed(it).getOrThrow() }
}
