package com.berpod.app.ui.youtube

import com.berpod.app.data.local.VideoWithChannel
import com.berpod.app.data.local.YoutubeVideoEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YoutubeFormatTest {

    private fun video(id: Long, pubDateMillis: Long?, durationMs: Long? = null, lastPositionMs: Long = 0) = VideoWithChannel(
        video = YoutubeVideoEntity(
            id = id, feedId = 1, guid = "g$id", videoId = "yt$id", title = "T$id",
            videoUrl = "https://youtube.com/watch?v=yt$id", thumbnailUrl = null, description = null,
            pubDateMillis = pubDateMillis, dateFetched = 0, durationMs = durationMs, lastPositionMs = lastPositionMs
        ),
        channelTitle = "C", channelThumbnailUrl = null
    )

    @Test
    fun `remaining text mirrors the episode one, null until duration is known`() {
        assertNull(remainingVideoText(video(1, null).video))
        assertEquals("24 min", remainingVideoText(video(1, null, durationMs = 24 * 60_000L).video))
        assertEquals("zbývá 14 min", remainingVideoText(video(1, null, durationMs = 24 * 60_000L, lastPositionMs = 10 * 60_000L).video))
    }
}
