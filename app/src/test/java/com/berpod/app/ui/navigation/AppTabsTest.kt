package com.berpod.app.ui.navigation

import com.berpod.app.data.repository.EnabledModules
import com.berpod.app.ui.podcasts.PodcastsSection
import com.berpod.app.ui.youtube.YoutubeSection
import org.junit.Assert.assertEquals
import org.junit.Test

class AppTabsTest {

    @Test
    fun `all modules give the four usual tabs`() {
        assertEquals(
            listOf(Screen.Podcasts, Screen.YouTube, Screen.Articles, Screen.Settings),
            bottomTabsFor(EnabledModules())
        )
        assertEquals(PodcastsSection.entries, podcastsSectionsFor(EnabledModules()))
        assertEquals(YoutubeSection.entries, youtubeSectionsFor(EnabledModules()))
    }

    @Test
    fun `podcasts only gets a queue tab and no section switcher`() {
        val m = EnabledModules(podcasts = true, youtube = false, articles = false)
        assertEquals(listOf(Screen.Podcasts, Screen.Queue, Screen.Settings), bottomTabsFor(m))
        assertEquals(listOf(PodcastsSection.Subscriptions), podcastsSectionsFor(m))
    }

    @Test
    fun `youtube only gets a video queue tab and keeps channels and new`() {
        val m = EnabledModules(podcasts = false, youtube = true, articles = false)
        assertEquals(listOf(Screen.YouTube, Screen.VideoQueue, Screen.Settings), bottomTabsFor(m))
        assertEquals(listOf(YoutubeSection.Channels, YoutubeSection.New), youtubeSectionsFor(m))
    }

    @Test
    fun `articles only is articles and settings`() {
        assertEquals(
            listOf(Screen.Articles, Screen.Settings),
            bottomTabsFor(EnabledModules(podcasts = false, youtube = false, articles = true))
        )
    }

    @Test
    fun `two modules keep the queue inside their tabs`() {
        val m = EnabledModules(podcasts = true, youtube = false, articles = true)
        assertEquals(listOf(Screen.Podcasts, Screen.Articles, Screen.Settings), bottomTabsFor(m))
        assertEquals(PodcastsSection.entries, podcastsSectionsFor(m))
    }
}
