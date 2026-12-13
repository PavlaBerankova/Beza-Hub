package com.berpod.app.ui.youtube.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.berpod.app.data.local.QueueVideoItem
import com.berpod.app.data.local.VideoWithChannel
import com.berpod.app.data.repository.VideoQueueRepository
import com.berpod.app.data.repository.YoutubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VideoDetailUiState(
    val isLoaded: Boolean = false,
    /** null once loaded = the video no longer exists. */
    val item: VideoWithChannel? = null,
    val isQueued: Boolean = false,
    val isWatched: Boolean = false,
    /** The queue entries after this video (or the whole queue, when this video isn't queued). */
    val nextInQueue: List<QueueVideoItem> = emptyList(),
    val snackbarMessage: String? = null
)

class VideoDetailViewModel(
    private val youtubeRepository: YoutubeRepository,
    private val videoQueueRepository: VideoQueueRepository,
    private val videoId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoDetailUiState())
    val uiState: StateFlow<VideoDetailUiState> = _uiState.asStateFlow()

    init {
        youtubeRepository.observeVideo(videoId)
            .onEach { item ->
                _uiState.update { it.copy(isLoaded = true, item = item, isWatched = item?.video?.watchedAtMs != null)}
            }
            .launchIn(viewModelScope)
        videoQueueRepository.observeQueuedVideoIds()
            .onEach { ids -> _uiState.update { it.copy(isQueued = videoId in ids) } }
            .launchIn(viewModelScope)
        videoQueueRepository.observeQueue()
            .onEach { queue ->
                val index = queue.indexOfFirst { it.video.id == videoId }
                val next = if (index >= 0) queue.drop(index + 1) else queue
                _uiState.update { it.copy(nextInQueue = next) }
            }
            .launchIn(viewModelScope)
    }

    fun onToggleQueue() {
        viewModelScope.launch {
            val message = if (_uiState.value.isQueued) {
                videoQueueRepository.removeVideo(videoId)
                "Odebráno z fronty"
            } else {
                videoQueueRepository.addToQueue(videoId).fold({ "Přidáno do fronty" }, { it.message })
            }
            _uiState.update { it.copy(snackbarMessage = message) }
        }
    }

    fun onToggleWatched() {
        viewModelScope.launch { youtubeRepository.setWatched(videoId, !_uiState.value.isWatched) }
    }

    fun onSnackbarMessageShown() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun factory(youtubeRepository: YoutubeRepository, videoQueueRepository: VideoQueueRepository, videoId: Long) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return VideoDetailViewModel(youtubeRepository, videoQueueRepository, videoId) as T
                }
            }
    }
}
