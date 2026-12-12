package com.berpod.app.ui.youtube

import com.berpod.app.data.local.VideoWithChannel
import com.berpod.app.data.local.YoutubeVideoEntity
import com.berpod.app.ui.common.formatDuration
import com.berpod.app.ui.podcastlist.EpisodeFilter
import com.berpod.app.ui.podcastlist.EpisodeSort

/** Seconds left to watch: the rest of a video in progress, otherwise its full duration; null when unknown. */
fun videoRemainingSeconds(video: YoutubeVideoEntity): Int? {
    val durationMs = video.durationMs ?: return null
    val remainingMs = if (video.lastPositionMs > 0) durationMs - video.lastPositionMs else durationMs
    return (remainingMs / 1000).toInt()
}

/** "zbývá N min" for a video in progress, otherwise its full duration; null until the duration is known. */
fun remainingVideoText(video: YoutubeVideoEntity): String? {
    val seconds = videoRemainingSeconds(video) ?: return null
    val text = formatDuration(seconds) ?: return null
    return if (video.lastPositionMs > 0) "zbývá $text" else text
}

/** A channel's videos as its page lists them; [videos] come newest first and undated ones stay at the end. */
fun applyVideoView(videos: List<VideoWithChannel>, sort: EpisodeSort, filter: EpisodeFilter): List<VideoWithChannel> {
    val shown = when (filter) {
        EpisodeFilter.All -> videos
        EpisodeFilter.Unplayed -> videos.filter { it.video.watchedAtMs == null }
        EpisodeFilter.Played -> videos.filter { it.video.watchedAtMs != null }
    }
    if (sort == EpisodeSort.NewestFirst) return shown
    val (dated, undated) = shown.partition { it.video.pubDateMillis != null }
    return dated.sortedBy { it.video.pubDateMillis } + undated
}
