package com.berpod.app.data.repository

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Which parts of the app the user uses. At least one is always on. */
data class EnabledModules(
    val podcasts: Boolean = true,
    val youtube: Boolean = true,
    val articles: Boolean = true
) {
    val count: Int get() = listOf(podcasts, youtube, articles).count { it }

    /** Only one module is on: the queue of podcasts or videos gets its own tab. */
    val single: Boolean get() = count == 1
}

/**
 * The modules the user chose on first launch (and can change in Nastavení). Until [chosen] is true the app
 * shows the module picker; every module is on by default.
 */
class ModuleSettings(private val prefs: SharedPreferences) {

    private val _modules = MutableStateFlow(
        EnabledModules(
            podcasts = prefs.getBoolean(KEY_PODCASTS, true),
            youtube = prefs.getBoolean(KEY_YOUTUBE, true),
            articles = prefs.getBoolean(KEY_ARTICLES, true)
        ).takeIf { it.count > 0 } ?: EnabledModules()
    )
    val modules: StateFlow<EnabledModules> = _modules.asStateFlow()

    private val _chosen = MutableStateFlow(prefs.getBoolean(KEY_CHOSEN, false))
    val chosen: StateFlow<Boolean> = _chosen.asStateFlow()

    /** Saves [modules] and marks the choice made; a choice with nothing on is ignored. */
    fun setModules(modules: EnabledModules) {
        if (modules.count == 0) return
        prefs.edit()
            .putBoolean(KEY_PODCASTS, modules.podcasts)
            .putBoolean(KEY_YOUTUBE, modules.youtube)
            .putBoolean(KEY_ARTICLES, modules.articles)
            .putBoolean(KEY_CHOSEN, true)
            .apply()
        _modules.value = modules
        _chosen.value = true
    }

    private companion object {
        const val KEY_PODCASTS = "module_podcasts"
        const val KEY_YOUTUBE = "module_youtube"
        const val KEY_ARTICLES = "module_articles"
        const val KEY_CHOSEN = "modules_chosen"
    }
}
