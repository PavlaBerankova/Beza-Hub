package com.berpod.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastDirectoryLinksTest {

    @Test
    fun `the show id is read from apple podcasts links`() {
        assertEquals("1234567890", applePodcastId("https://podcasts.apple.com/cz/podcast/vinohradska-12/id1234567890"))
        assertEquals("1234567890", applePodcastId("https://podcasts.apple.com/us/podcast/x/id1234567890?i=1000600000000"))
        assertEquals("987654", applePodcastId("https://itunes.apple.com/podcast/id987654"))
    }

    @Test
    fun `other links have no apple id`() {
        assertNull(applePodcastId("https://example.com/podcast/id1234567890"))
        assertNull(applePodcastId("https://podcasts.apple.com.evil.example/podcast/id1234567890"))
        assertNull(applePodcastId("https://podcasts.apple.com/cz/browse"))
    }

    @Test
    fun `spotify links are recognised`() {
        assertTrue(isSpotifyLink("https://open.spotify.com/show/2MAi0BvDc6GTFvKFPXnkCL"))
        assertFalse(isSpotifyLink("https://spotify.example.com/show/1"))
    }

    @Test
    fun `the feed address is taken from the itunes lookup answer`() {
        val json = """{"resultCount":1,"results":[{"wrapperType":"track","kind":"podcast","feedUrl":"https:\/\/feeds.example.cz\/show.xml","trackName":"Show"}]}"""
        assertEquals("https://feeds.example.cz/show.xml", parseItunesFeedUrl(json))
        assertNull(parseItunesFeedUrl("""{"resultCount":0,"results":[]}"""))
    }
}
