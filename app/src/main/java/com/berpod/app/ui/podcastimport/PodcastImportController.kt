package com.berpod.app.ui.podcastimport

import com.berpod.app.data.opml.OpmlFeed
import com.berpod.app.data.opml.looksLikeOpml
import com.berpod.app.data.opml.parseOpml
import com.berpod.app.data.opml.writeOpml
import com.berpod.app.data.repository.EpisodeRepository
import com.berpod.app.data.repository.PodcastRepository
import com.berpod.app.ui.common.feedLookupMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Where one podcast of the file is in the import. */
sealed interface ImportStatus {
    /** Not imported yet; [ImportItem.selected] decides whether it will be. */
    data object Waiting : ImportStatus
    /** The user already has it (same feed address); never imported again. */
    data object AlreadyAdded : ImportStatus
    data object Working : ImportStatus
    data object Added : ImportStatus
    data class Failed(val message: String) : ImportStatus
}

data class ImportItem(val feed: OpmlFeed, val status: ImportStatus, val selected: Boolean = true) {
    val title: String get() = feed.title ?: feed.url
    /** Whether "Importovat" would take it: chosen and not there yet. */
    val willImport: Boolean get() = selected && (status == ImportStatus.Waiting || status is ImportStatus.Failed)
}

enum class ImportPhase { Review, Running, Done }

data class PodcastImportState(
    val items: List<ImportItem> = emptyList(),
    val phase: ImportPhase = ImportPhase.Review,
    /** The file could not be used at all (not OPML, no podcasts, unreadable). */
    val fileError: String? = null,
    /** The sheet is showing; closing it while the import runs leaves the import running. */
    val visible: Boolean = true,
    /** The feeds the current (or last) run is importing. */
    val runUrls: Set<String> = emptySet()
) {
    val toImport: Int get() = items.count { it.willImport }
    val added: Int get() = items.count { it.status == ImportStatus.Added }
    val alreadyAdded: Int get() = items.count { it.status == ImportStatus.AlreadyAdded }
    val failed: Int get() = items.count { it.status is ImportStatus.Failed }
    /** Podcasts this run has finished with (added, found already added or failed) out of [runTotal]. */
    val runDone: Int get() = items.count { it.feed.url in runUrls && it.status != ImportStatus.Working && it.status != ImportStatus.Waiting }
    val runTotal: Int get() = runUrls.size
}

/**
 * Moving over from another podcast app: reads an OPML export (Pocket Casts, Podcast Addict, AntennaPod, Overcast…),
 * lets the user pick which podcasts to take, then adds them a few at a time, each with its episodes.
 * It lives as long as the app, so the import keeps going when the user leaves the screen it was started from.
 */
class PodcastImportController(
    private val scope: CoroutineScope,
    private val podcasts: PodcastRepository,
    private val episodes: EpisodeRepository
) {
    private val _state = MutableStateFlow<PodcastImportState?>(null)
    /** null: no import open. */
    val state: StateFlow<PodcastImportState?> = _state.asStateFlow()

    /** Reads a chosen or shared file; [readText] runs off the main thread. A running import is not replaced. */
    fun openFile(readText: suspend () -> String) {
        if (_state.value?.phase == ImportPhase.Running) {
            _state.update { it?.copy(visible = true) }
            return
        }
        scope.launch {
            val text = runCatching { readText() }.getOrElse {
                _state.value = PodcastImportState(fileError = "Soubor se nepodařilo přečíst")
                return@launch
            }
            val feeds = parseOpml(text)
            if (feeds.isEmpty()) {
                _state.value = PodcastImportState(
                    fileError = if (looksLikeOpml(text)) "V souboru nejsou žádné podcasty" else "Tohle není soubor OPML s podcasty"
                )
                return@launch
            }
            val items = feeds.map { feed ->
                ImportItem(feed, if (podcasts.isAdded(feed.url)) ImportStatus.AlreadyAdded else ImportStatus.Waiting)
            }
            _state.value = PodcastImportState(items = items)
        }
    }

    fun toggle(url: String) = _state.update { s ->
        if (s == null || s.phase != ImportPhase.Review) s
        else s.copy(items = s.items.map { if (it.feed.url == url) it.copy(selected = !it.selected) else it })
    }

    /** Selects every podcast still to import, or deselects them all when they already are. */
    fun toggleAll() = _state.update { s ->
        if (s == null || s.phase != ImportPhase.Review) return@update s
        val candidates = s.items.filter { it.status != ImportStatus.AlreadyAdded }
        val selectAll = candidates.any { !it.selected }
        s.copy(items = s.items.map { if (it.status == ImportStatus.AlreadyAdded) it else it.copy(selected = selectAll) })
    }

    fun start() {
        val current = _state.value ?: return
        if (current.phase == ImportPhase.Running || current.toImport == 0) return
        val urls = current.items.filter { it.willImport }.map { it.feed.url }
        _state.update { s ->
            s?.copy(
                phase = ImportPhase.Running,
                runUrls = urls.toSet(),
                items = s.items.map { if (it.willImport) it.copy(status = ImportStatus.Waiting) else it }
            )
        }
        scope.launch {
            val limit = Semaphore(PARALLEL_IMPORTS)
            coroutineScope {
                urls.map { url -> async { limit.withPermit { importOne(url) } } }.awaitAll()
            }
            _state.update { it?.copy(phase = ImportPhase.Done) }
        }
    }

    /** Tries the podcasts that failed once more. */
    fun retryFailed() {
        _state.update { s ->
            if (s == null || s.phase != ImportPhase.Done) s
            else s.copy(phase = ImportPhase.Review, items = s.items.map { it.copy(selected = it.status is ImportStatus.Failed) })
        }
        start()
    }

    /** Opens the sheet of an import that runs (or finished) while it was hidden. */
    fun show() = _state.update { it?.copy(visible = true) }

    /** Closes the sheet; an import still running carries on and can be shown again. */
    fun dismiss() {
        val s = _state.value ?: return
        _state.value = if (s.phase == ImportPhase.Running) s.copy(visible = false) else null
    }

    /** The user's podcasts as an OPML document, for another app or as a backup. */
    suspend fun exportOpml(): String = writeOpml("BEZA Hub – podcasty", podcasts.exportEntries())

    private suspend fun importOne(url: String) {
        setStatus(url, ImportStatus.Working)
        val status = podcasts.resolve(url).fold(
            onSuccess = { meta ->
                if (podcasts.isAdded(meta.feedUrl)) {
                    // The address in the file redirects to a feed the user already has.
                    ImportStatus.AlreadyAdded
                } else {
                    podcasts.addFeed(meta).fold(
                        onSuccess = { feedId ->
                            // Best-effort: the podcast is there even if storing its episodes fails; a refresh fixes it.
                            episodes.storeFetchedEpisodes(feedId, meta)
                            ImportStatus.Added
                        },
                        onFailure = { ImportStatus.Failed(feedLookupMessage(it)) }
                    )
                }
            },
            onFailure = { ImportStatus.Failed(feedLookupMessage(it)) }
        )
        setStatus(url, status)
    }

    private fun setStatus(url: String, status: ImportStatus) = _state.update { s ->
        s?.copy(items = s.items.map { if (it.feed.url == url) it.copy(status = status) else it })
    }

    private companion object {
        /** Enough to be quick, few enough not to hammer slow podcast hosts or the phone. */
        const val PARALLEL_IMPORTS = 4
    }
}
