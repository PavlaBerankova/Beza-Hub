package com.berpod.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Each bottom tab carries its own accent colour. The pairs below keep at least 4.5:1 against their
 * background and under their own on-accent text, in both themes (see TabAccentTest).
 */
enum class TabAccent(
    val lightAccent: Color,
    val darkAccent: Color
) {
    Podcasts(Color(0xFFC2185B), Color(0xFFFF77B7)),
    YouTube(Color(0xFFD50000), Color(0xFFFF3B3B)),
    Articles(Color(0xFF146B3A), Color(0xFF4ADE80)),
    // Same raspberry as Podcasts.
    Settings(Color(0xFFC2185B), Color(0xFFFF77B7))
}

/** The same palette with this tab's accent; on-accent text stays white on light, near-black on dark. */
fun DotColors.withAccent(tab: TabAccent, dark: Boolean): DotColors =
    copy(accent = if (dark) tab.darkAccent else tab.lightAccent)

/** Which tab a route belongs to; its detail screens keep the tab's colour. */
fun tabAccentFor(route: String?): TabAccent = when {
    route == null -> TabAccent.Podcasts
    route.startsWith("youtube") -> TabAccent.YouTube
    route.startsWith("article") -> TabAccent.Articles
    route.startsWith("settings") -> TabAccent.Settings
    else -> TabAccent.Podcasts
}
