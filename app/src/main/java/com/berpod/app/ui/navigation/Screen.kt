package com.berpod.app.ui.navigation

sealed class Screen(val route: String) {
    data object Podcasts : Screen("podcasts")
    data object YouTube : Screen("youtube")
    data object Articles : Screen("articles")
    data object Settings : Screen("settings")
    /** Podcasts › Fronta as a tab of its own, when podcasts are the only module. */
    data object Queue : Screen("queue")
    /** YouTube › Fronta as a tab of its own, when videos are the only module. */
    data object VideoQueue : Screen("youtube-queue")
    data object PodcastEpisodes : Screen("podcast/{feedId}") {
        const val ARG_FEED_ID = "feedId"
        fun createRoute(feedId: Long) = "podcast/$feedId"
    }
    data object EpisodeDetail : Screen("episode/{episodeId}") {
        const val ARG_EPISODE_ID = "episodeId"
        fun createRoute(episodeId: Long) = "episode/$episodeId"
    }
    data object Article : Screen("article/{articleId}?tag={tagId}") {
        const val ARG_ARTICLE_ID = "articleId"
        const val ARG_TAG_ID = "tagId"
        /** [tagId]: the category the list was filtered by (for "Další nepřečtený"); -1 = none. */
        fun createRoute(articleId: Long, tagId: Long?) = "article/$articleId?tag=${tagId ?: -1}"
    }
    data object ArticleSources : Screen("article-sources")
    data object Player : Screen("player")
    data object YoutubeChannel : Screen("youtube-channel/{channelId}") {
        const val ARG_CHANNEL_ID = "channelId"
        fun createRoute(channelId: Long) = "youtube-channel/$channelId"
    }
    data object YoutubeVideo : Screen("youtube-video/{videoId}") {
        const val ARG_VIDEO_ID = "videoId"
        fun createRoute(videoId: Long) = "youtube-video/$videoId"
    }
    data object YoutubeChannelSources : Screen("youtube-channel-sources")
}
