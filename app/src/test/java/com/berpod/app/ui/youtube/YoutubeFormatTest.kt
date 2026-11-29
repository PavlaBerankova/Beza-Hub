package com.berpod.app.ui.youtube

import com.berpod.app.data.local.VideoWithChannel
import com.berpod.app.data.local.YoutubeVideoEntity
import com.berpod.app.ui.podcastlist.EpisodeFilter
import com.berpod.app.ui.podcastlist.EpisodeSort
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

    @Test
    fun `the header button continues a started video, else offers the newest unwatched one`() {
        val watched = video(1, 300L).video.copy(watchedAtMs = 5L)
        val fresh = video(2, 200L).video
        val started = video(3, 100L).video.copy(lastPositionMs = 60_000L)

        assertEquals(HeaderVideo(started, isResume = true), pickHeaderVideo(listOf(watched, fresh, started)))
        assertEquals(HeaderVideo(fresh, isResume = false), pickHeaderVideo(listOf(watched, fresh)))
        assertEquals(HeaderVideo(watched, isResume = false), pickHeaderVideo(listOf(watched)))
        assertNull(pickHeaderVideo(emptyList()))
    }

    @Test
    fun `the channel list filters by watched and sorts oldest first with undated videos last`() {
        val newest = video(1, 300L)
        val watched = video(2, 200L).let { it.copy(video = it.video.copy(watchedAtMs = 5L)) }
        val oldest = video(3, 100L)
        val undated = video(4, null)
        val all = listOf(newest, watched, oldest, undated)

        assertEquals(listOf(1L, 3L, 4L), applyVideoView(all, EpisodeSort.NewestFirst, EpisodeFilter.Unplayed).map { it.video.id })
        assertEquals(listOf(2L), applyVideoView(all, EpisodeSort.NewestFirst, EpisodeFilter.Played).map { it.video.id })
        assertEquals(listOf(3L, 2L, 1L, 4L), applyVideoView(all, EpisodeSort.OldestFirst, EpisodeFilter.All).map { it.video.id })
    }
}
