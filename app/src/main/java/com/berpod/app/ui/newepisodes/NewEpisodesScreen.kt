package com.berpod.app.ui.newepisodes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.berpod.app.R
import com.berpod.app.ui.common.CompactEpisodeRow
import com.berpod.app.ui.common.EpisodeMenuAction
import com.berpod.app.ui.common.EpisodeRowMenu
import com.berpod.app.ui.common.MarkPlayedSwipe
import com.berpod.app.ui.common.downloadToggleText

/**
 * The snackbars of the new-episode rows ("Zpět" after marking played or removing from Nové, download and queue messages).
 * Kept apart from [NewEpisodesList] so they still show (and "Zpět" still works) after the last new episode has left the list.
 */
@Composable
fun NewEpisodesMessages(viewModel: NewEpisodesViewModel, snackbarHostState: SnackbarHostState, listState: LazyListState) {
    val uiState by viewModel.uiState.collectAsState()
    var revealEpisodeId by remember { mutableStateOf<Long?>(null) }

    val playedMessage = stringResource(R.string.marked_played)
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(uiState.playedUndo) {
        if (uiState.playedUndo == null) return@LaunchedEffect
        val undoneId = uiState.playedUndo?.episodeId
        val result = snackbarHostState.showSnackbar(playedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) {
            revealEpisodeId = undoneId
            viewModel.onUndoMarkPlayed()
        } else {
            viewModel.onPlayedMessageDismissed()
        }
    }

    val removedMessage = stringResource(R.string.removed_from_new)
    LaunchedEffect(uiState.removedFromNewId) {
        if (uiState.removedFromNewId == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(removedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.onUndoRemoveFromNew() else viewModel.onRemovedFromNewDismissed()
    }

    // The list keeps its scroll anchor, so an episode restored by "Zpět" can land above the viewport; bring it back.
    LaunchedEffect(revealEpisodeId, uiState.episodes) {
        val id = revealEpisodeId ?: return@LaunchedEffect
        val index = uiState.episodes.indexOfFirst { it.episode.id == id }
        if (index < 0) return@LaunchedEffect
        if (index < listState.firstVisibleItemIndex) listState.animateScrollToItem(index)
        revealEpisodeId = null
    }

    val downloadText = uiState.downloadMessage?.let { downloadToggleText(it) }
    LaunchedEffect(uiState.downloadMessage) {
        val message = downloadText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.onDownloadMessageShown()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onSnackbarMessageShown()
        }
    }
}

/** Every new episode as a row, as the queue lists its episodes: swipe right to mark played, the menu to queue, download or hide it. */
@Composable
fun NewEpisodesList(
    viewModel: NewEpisodesViewModel,
    listState: LazyListState,
    onEpisodeClick: (Long) -> Unit,
    onOpenPodcast: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp)
    ) {
        items(uiState.episodes, key = { it.episode.id }) { item ->
            val isCurrent = uiState.currentlyPlayingEpisodeId == item.episode.id
            // Same shape as the row, so the swipe background never shows in its corners.
            MarkPlayedSwipe(onToggle = { viewModel.onMarkPlayed(item.episode.id) }, modifier = Modifier.clip(RoundedCornerShape(16.dp))) {
                CompactEpisodeRow(
                    episode = item.episode,
                    podcastTitle = item.podcastTitle,
                    podcastImageUrl = item.podcastImageUrl,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && uiState.isPlaying,
                    onPlayOrPause = { viewModel.onPlayOrPause(item) },
                    onClick = { onEpisodeClick(item.episode.id) },
                    showDescription = false
                ) {
                    // Nové never lists queued or played episodes; "remove" only hides the episode from here.
                    EpisodeRowMenu(item.episode.id, isQueued = false, isPlayed = false, canOpenPodcast = true, inNew = true) { action ->
                        when (action) {
                            EpisodeMenuAction.Download, EpisodeMenuAction.CancelDownload, EpisodeMenuAction.DeleteDownload ->
                                viewModel.onToggleDownload(item.episode.id)
                            EpisodeMenuAction.AddToQueue -> viewModel.onAddToQueue(item.episode.id)
                            EpisodeMenuAction.RemoveFromNew -> viewModel.onRemoveFromNew(item.episode.id)
                            EpisodeMenuAction.OpenEpisode -> onEpisodeClick(item.episode.id)
                            EpisodeMenuAction.OpenPodcast -> onOpenPodcast(item.episode.feedId)
                            EpisodeMenuAction.RemoveFromQueue, EpisodeMenuAction.MarkPlayed, EpisodeMenuAction.MarkUnplayed -> Unit
                        }
                    }
                }
            }
        }
    }
}
