package com.berpod.app.ui.youtube

import com.berpod.app.data.local.YoutubeVideoEntity
import com.berpod.app.ui.common.formatDuration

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
