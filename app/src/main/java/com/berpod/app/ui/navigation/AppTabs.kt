package com.berpod.app.ui.navigation

import com.berpod.app.data.repository.EnabledModules
import com.berpod.app.ui.podcasts.PodcastsSection
import com.berpod.app.ui.youtube.YoutubeSection

/**
 * The bottom tabs for the chosen modules, in order. With a single podcast or video module its queue
 * leaves the section switcher and becomes a tab of its own; Nastavení is always last.
 */
fun bottomTabsFor(modules: EnabledModules): List<Screen> = buildList {
    if (modules.podcasts) add(Screen.Podcasts)
    if (modules.single && modules.podcasts) add(Screen.Queue)
    if (modules.youtube) add(Screen.YouTube)
    if (modules.single && modules.youtube) add(Screen.VideoQueue)
    if (modules.articles) add(Screen.Articles)
    add(Screen.Settings)
}

/** The sections the Podcasts tab switches between; without the queue, which then has its own tab. */
fun podcastsSectionsFor(modules: EnabledModules): List<PodcastsSection> =
    if (Screen.Queue in bottomTabsFor(modules)) listOf(PodcastsSection.Subscriptions) else PodcastsSection.entries

/** The sections the YouTube tab switches between; without the queue, which then has its own tab. */
fun youtubeSectionsFor(modules: EnabledModules): List<YoutubeSection> =
    if (Screen.VideoQueue in bottomTabsFor(modules)) YoutubeSection.entries - YoutubeSection.Queue else YoutubeSection.entries
