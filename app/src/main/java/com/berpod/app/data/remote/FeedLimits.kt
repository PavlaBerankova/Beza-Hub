package com.berpod.app.data.remote

/**
 * Feeds are untrusted and may carry texts of any size. Android cannot read a database row over about 2 MB
 * (the CursorWindow limit), and one such row would crash every screen that lists it, at every launch.
 * Everything a feed supplies is therefore cut to a sane length before it is stored.
 */
object FeedLimits {
    /** Titles, authors, GUIDs. */
    const val SHORT_TEXT = 1_000
    /** Addresses (covers, links, audio). */
    const val URL = 4_000
    /** Podcast, episode and video descriptions. */
    const val DESCRIPTION = 64_000
    /** An article's summary or full text. */
    const val ARTICLE_TEXT = 256_000

    /** Episodes kept from one podcast feed: long-running shows have a few thousand. */
    const val EPISODES_PER_FEED = 5_000
    /** Articles taken from one refresh of a source; real feeds carry a few dozen. */
    const val ARTICLES_PER_FETCH = 200
    /** Videos taken from one refresh of a channel; YouTube feeds carry 15. */
    const val VIDEOS_PER_FETCH = 50

    /** Articles kept per source; the oldest go first. */
    const val ARTICLES_PER_SOURCE = 1_000
    /** Videos kept per channel; the oldest go first, except those queued or in progress. */
    const val VIDEOS_PER_CHANNEL = 500
}

/** At most [max] characters, without splitting a surrogate pair. */
fun String.capped(max: Int): String {
    if (length <= max) return this
    val end = if (Character.isHighSurrogate(this[max - 1])) max - 1 else max
    return substring(0, end)
}

/** [capped] for nullable values. */
fun String?.cappedOrNull(max: Int): String? = this?.capped(max)
