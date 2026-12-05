package com.berpod.app.ui.youtube.channels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.berpod.app.data.local.VideoWithChannel
import com.berpod.app.data.repository.VideoQueueRepository
import kotlinx.coroutines.Job
import com.berpod.app.ui.common.TagAssignState
import com.berpod.app.data.local.TagEntity
import com.berpod.app.data.repository.YoutubeRepository
import com.berpod.app.ui.podcastlist.EpisodeFilter
import com.berpod.app.ui.podcastlist.EpisodeSort
import com.berpod.app.ui.podcastlist.nextEpisodeFilter
import com.berpod.app.ui.podcastlist.nextEpisodeSort
import com.berpod.app.ui.youtube.WatchedUndo
import com.berpod.app.ui.youtube.markWatched
import com.berpod.app.ui.youtube.undoMarkWatched
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class YoutubeChannelUiState(
    val channelTitle: String = "",
    val channelThumbnailUrl: String? = null,
    /** The channel's YouTube page, for "Otevřít v aplikaci YouTube". */
    val channelUrl: String? = null,
    /** Names of the channel's categories, in their own order; the first one shows above the title. */
    val categoryNames: List<String> = emptyList(),
    val filter: EpisodeFilter = EpisodeFilter.All,
    val sort: EpisodeSort = EpisodeSort.NewestFirst,
    val confirmDelete: Boolean = false,
    /** Set once the channel is deleted; the screen then goes back. */
    val deleted: Boolean = false,
    val videos: List<VideoWithChannel> = emptyList(),
    val queuedVideoIds: Set<Long> = emptySet(),
    val snackbarMessage: String? = null,
    val watchedUndo: WatchedUndo? = null,
    /** The categories sheet of this channel, opened by the tag button in the top bar. */
    val categories: TagAssignState? = null
)

/** One channel's page (tapping a tile in Kanály): a header like a podcast's, then its videos. */
class YoutubeChannelViewModel(
    private val youtubeRepository: YoutubeRepository,
    private val videoQueueRepository: VideoQueueRepository,
    private val channelId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(YoutubeChannelUiState())
    val uiState: StateFlow<YoutubeChannelUiState> = _uiState.asStateFlow()

    init {
        combine(youtubeRepository.observeChannels(), youtubeRepository.observeVideos()) { channels, videos ->
            channels.firstOrNull { it.id == channelId } to videos.filter { it.video.feedId == channelId }
        }
            .onEach { (channel, videos) ->
                _uiState.update {
                    it.copy(
                        channelTitle = channel?.title ?: it.channelTitle,
                        channelThumbnailUrl = channel?.thumbnailUrl,
                        channelUrl = channel?.channelUrl,
                        videos = videos
                    )
                }
            }
            .launchIn(viewModelScope)
        combine(youtubeRepository.observeTags(), youtubeRepository.observeTagIdsForChannel(channelId)) { tags, ids ->
            tags.filter { it.id in ids }.map { it.name }
        }
            .onEach { names -> _uiState.update { it.copy(categoryNames = names) } }
            .launchIn(viewModelScope)
        videoQueueRepository.observeQueuedVideoIds()
            .onEach { ids -> _uiState.update { it.copy(queuedVideoIds = ids) } }
            .launchIn(viewModelScope)
    }

    private var categoriesJob: Job? = null

    fun onOpenCategories() {
        categoriesJob?.cancel()
        _uiState.update { it.copy(categories = TagAssignState(channelId, it.channelTitle)) }
        categoriesJob = combine(youtubeRepository.observeTags(), youtubeRepository.observeTagIdsForChannel(channelId)) { tags, ids ->
            tags.map { TagEntity(it.id, it.name) } to ids.toSet()
        }
            .onEach { (tags, ids) -> _uiState.update { it.copy(categories = it.categories?.copy(tags = tags, checkedTagIds = ids)) } }
            .launchIn(viewModelScope)
    }

    fun onDismissCategories() {
        categoriesJob?.cancel()
        _uiState.update { it.copy(categories = null) }
    }

    fun onToggleCategory(tagId: Long, assigned: Boolean) {
        viewModelScope.launch { youtubeRepository.setAssigned(channelId, tagId, assigned) }
    }

    fun onCreateCategory(name: String) {
        viewModelScope.launch {
            youtubeRepository.createAndAssign(channelId, name)
                .onSuccess { _uiState.update { it.copy(categories = it.categories?.copy(errorMessage = null)) } }
                .onFailure { e -> _uiState.update { it.copy(categories = it.categories?.copy(errorMessage = e.message)) } }
        }
    }

    fun onDeleteCategory(tagId: Long) {
        viewModelScope.launch { youtubeRepository.deleteTag(tagId) }
    }

    /** Leaving the page for good: the new videos shown here have been seen. Outlives the view model's own scope. */
    override fun onCleared() {
        if (_uiState.value.deleted) return
        @OptIn(DelicateCoroutinesApi::class)
        GlobalScope.launch { runCatching { youtubeRepository.markChannelSeen(channelId) } }
    }

    /** Each tap moves on: all, unwatched, watched, all again. */
    fun onFilterClick() = _uiState.update { it.copy(filter = nextEpisodeFilter(it.filter)) }

    fun onSortClick() = _uiState.update { it.copy(sort = nextEpisodeSort(it.sort)) }

    fun onRequestDelete() = _uiState.update { it.copy(confirmDelete = true) }

    fun onCancelDelete() = _uiState.update { it.copy(confirmDelete = false) }

    fun onConfirmDelete() {
        _uiState.update { it.copy(confirmDelete = false) }
        viewModelScope.launch {
            youtubeRepository.deleteChannel(channelId)
            _uiState.update { it.copy(deleted = true) }
        }
    }

    fun onAddToQueue(videoId: Long) {
        viewModelScope.launch {
            videoQueueRepository.addToQueue(videoId)
                .onSuccess { _uiState.update { it.copy(snackbarMessage = "Přidáno do fronty") } }
                .onFailure { error -> _uiState.update { it.copy(snackbarMessage = error.message) } }
        }
    }

    /** The queue button: adds the video to the queue, or takes it out when it is already there. */
    fun onToggleQueue(videoId: Long) {
        if (videoId !in _uiState.value.queuedVideoIds) return onAddToQueue(videoId)
        viewModelScope.launch {
            videoQueueRepository.removeVideo(videoId)
            _uiState.update { it.copy(snackbarMessage = "Odebráno z fronty") }
        }
    }

    fun onMarkWatched(videoId: Long) {
        viewModelScope.launch {
            val undo = markWatched(videoId, youtubeRepository, videoQueueRepository)
            _uiState.update { it.copy(watchedUndo = undo) }
        }
    }

    fun onUndoMarkWatched() {
        val undo = _uiState.value.watchedUndo ?: return
        _uiState.update { it.copy(watchedUndo = null) }
        viewModelScope.launch { undoMarkWatched(undo, youtubeRepository, videoQueueRepository) }
    }

    fun onWatchedMessageDismissed() = _uiState.update { it.copy(watchedUndo = null) }

    fun onSnackbarMessageShown() = _uiState.update { it.copy(snackbarMessage = null) }

    companion object {
        fun factory(youtubeRepository: YoutubeRepository, videoQueueRepository: VideoQueueRepository, channelId: Long) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return YoutubeChannelViewModel(youtubeRepository, videoQueueRepository, channelId) as T
                }
            }
    }
}
