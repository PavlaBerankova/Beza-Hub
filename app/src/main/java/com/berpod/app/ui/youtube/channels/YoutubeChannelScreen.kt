package com.berpod.app.ui.youtube.channels

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.berpod.app.R
import com.berpod.app.data.remote.webUrlOrNull
import com.berpod.app.ui.articles.czechCount
import com.berpod.app.ui.articles.relativeTimeLabel
import com.berpod.app.ui.common.EmptyState
import com.berpod.app.ui.common.MarkPlayedSwipe
import com.berpod.app.ui.common.TagPickerSheet
import com.berpod.app.ui.common.youtubeCategoryTexts
import com.berpod.app.ui.dot.DotIconButton
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.dot.DotOutlinedButton
import com.berpod.app.ui.dot.DotPrimaryButton
import com.berpod.app.ui.dot.isRecentEpisode
import com.berpod.app.ui.dot.rememberNowMillis
import com.berpod.app.ui.dot.upperCs
import com.berpod.app.ui.podcastlist.EpisodeFilter
import com.berpod.app.ui.podcastlist.EpisodeSort
import com.berpod.app.ui.podcastlist.EpisodesRow
import com.berpod.app.ui.podcastlist.colorsOnBlock
import com.berpod.app.ui.podcastlist.headerBlockColor
import com.berpod.app.ui.podcastlist.isLightTint
import com.berpod.app.ui.podcastlist.labelRes
import com.berpod.app.ui.podcastlist.publishingFrequency
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType
import com.berpod.app.ui.theme.LocalDarkTheme
import com.berpod.app.ui.theme.LocalDotColors
import com.berpod.app.ui.theme.TabAccent
import com.berpod.app.ui.youtube.applyVideoView
import com.berpod.app.ui.youtube.newvideos.CompactVideoRow
import com.berpod.app.ui.youtube.newvideos.VideoRowStyle
import com.berpod.app.ui.youtube.video.openInYoutube as openVideoInYoutube

/** One channel's page (tapping a tile in Kanály): a dark header like a podcast's, then its videos. */
@Composable
fun YoutubeChannelScreen(
    viewModelFactory: ViewModelProvider.Factory,
    onBack: () -> Unit,
    onVideoClick: (Long) -> Unit,
    onOpenQueue: () -> Unit
) {
    val viewModel: YoutubeChannelViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val c = DotTheme.colors
    val context = LocalContext.current

    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onBack() }
    val watchedMessage = stringResource(R.string.marked_watched)
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(uiState.watchedUndo) {
        if (uiState.watchedUndo == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(watchedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.onUndoMarkWatched() else viewModel.onWatchedMessageDismissed()
    }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onSnackbarMessageShown()
        }
    }

    val listState = rememberLazyListState()
    val showCompactBar by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val now = rememberNowMillis()
    val visibleVideos = remember(uiState.videos, uiState.sort, uiState.filter) { applyVideoView(uiState.videos, uiState.sort, uiState.filter) }
    val frequency = remember(uiState.videos) { publishingFrequency(uiState.videos.map { it.video.pubDateMillis }) }
    val blockColor = headerBlockColor(TabAccent.YouTube)
    // Opens the channel in the YouTube app (or, without it, wherever the phone opens links).
    val openInYoutube: (() -> Unit)? = webUrlOrNull(uiState.channelUrl)?.let { url -> { openVideoInYoutube(context, url) } }

    // The status bar icons follow the dark header while it is on screen.
    val view = LocalView.current
    val darkIcons = !LocalDarkTheme.current
    val showIconsOnBlock = !showCompactBar
    DisposableEffect(showIconsOnBlock, darkIcons) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = if (showIconsOnBlock) isLightTint(blockColor) else darkIcons
        onDispose { controller?.isAppearanceLightStatusBars = darkIcons }
    }


    Scaffold(contentWindowInsets = WindowInsets(0), containerColor = c.background, snackbarHost = { SnackbarHost(snackbarHostState) }) { paddingValues ->
        Box(Modifier.fillMaxSize().padding(paddingValues)) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                item(key = "header") {
                    ChannelHeader(
                        title = uiState.channelTitle,
                        thumbnailUrl = uiState.channelThumbnailUrl,
                        category = uiState.categoryNames.firstOrNull(),
                        countLine = listOfNotNull(
                            czechCount(uiState.videos.size, "video", "videa", "videí"),
                            frequency?.upperCs()
                        ).joinToString(" · "),
                        onOpenQueue = onOpenQueue,
                        onBack = onBack,
                        onCategories = viewModel::onOpenCategories,
                        onOpenInYoutube = openInYoutube,
                        onDelete = viewModel::onRequestDelete,
                        blockColor = blockColor
                    )
                    EpisodesRow(
                        filterLabel = stringResource(uiState.filter.videoShownRes()),
                        isFiltered = uiState.filter != EpisodeFilter.All,
                        onFilterClick = viewModel::onFilterClick,
                        sortLabel = stringResource(uiState.sort.labelRes()),
                        isOldestFirst = uiState.sort == EpisodeSort.OldestFirst,
                        onSortClick = viewModel::onSortClick,
                        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 8.dp)
                    )
                }
                when {
                    uiState.videos.isEmpty() -> item(key = "empty") {
                        EmptyState(icon = DotIcons.YouTube, title = stringResource(R.string.new_videos_empty), subtitle = "")
                    }
                    visibleVideos.isEmpty() -> item(key = "filtered-empty") {
                        EmptyState(icon = DotIcons.YouTube, title = stringResource(R.string.videos_filtered_empty), subtitle = stringResource(R.string.episodes_filtered_empty_hint))
                    }
                    else -> items(visibleVideos, key = { it.video.id }) { item ->
                        val isQueued = item.video.id in uiState.queuedVideoIds
                        Box(Modifier.padding(horizontal = 20.dp)) {
                            MarkPlayedSwipe(onToggle = { viewModel.onMarkWatched(item.video.id) }) {
                                CompactVideoRow(
                                    video = item.video,
                                    // The page is the channel's own, so the rows show just the date.
                                    channelTitle = "",
                                    whenLabel = relativeTimeLabel(item.video.pubDateMillis, now),
                                    onClick = { onVideoClick(item.video.id) },
                                    isNew = item.video.watchedAtMs == null && !item.video.hiddenFromNew && isRecentEpisode(item.video.pubDateMillis, now),
                                    // Like Fronta: a big thumbnail with the play button, the date and title under it.
                                    style = VideoRowStyle.FullWidthThumbnail
                                ) {
                                    // The queue toggle, as everywhere: an accent check and outline once queued.
                                    DotIconButton(
                                        icon = if (isQueued) DotIcons.QueuedCheck else DotIcons.Queue,
                                        contentDescription = stringResource(if (isQueued) R.string.action_remove_from_queue else R.string.action_add_to_queue),
                                        onClick = { viewModel.onToggleQueue(item.video.id) },
                                        radius = 12.dp,
                                        iconSize = 22.dp,
                                        accentBorder = isQueued
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Once the header scrolls away, a compact bar keeps the title and the way back.
            AnimatedVisibility(visible = showCompactBar, enter = fadeIn(), exit = fadeOut()) {
                Column(Modifier.background(c.background).statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DotIconButton(DotIcons.Back, stringResource(R.string.action_back), onBack)
                        Text(
                            uiState.channelTitle.upperCs(),
                            style = DotType.button,
                            color = c.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        )
                        openInYoutube?.let { DotIconButton(DotIcons.YouTube, stringResource(R.string.action_open_in_youtube), it) }
                        DotIconButton(DotIcons.QueuePlay, stringResource(R.string.action_open_queue), onOpenQueue)
                        ChannelMoreMenu(viewModel::onOpenCategories, viewModel::onRequestDelete)
                    }
                    HorizontalDivider(color = c.divider)
                }
            }
        }
    }

    uiState.categories?.let { state ->
        TagPickerSheet(
            title = state.podcastTitle,
            subtitle = state.subtitle,
            texts = youtubeCategoryTexts(),
            tags = state.tags,
            checkedTagIds = state.checkedTagIds,
            onToggle = viewModel::onToggleCategory,
            onCreate = viewModel::onCreateCategory,
            onDelete = viewModel::onDeleteCategory,
            errorMessage = state.errorMessage,
            onDismiss = viewModel::onDismissCategories,
            badge = { ChannelAvatar(uiState.channelThumbnailUrl, state.podcastTitle, 48.dp) }
        )
    }
    if (uiState.confirmDelete) {
        AlertDialog(
            onDismissRequest = viewModel::onCancelDelete,
            title = { Text(stringResource(R.string.delete_channel_title)) },
            text = { Text(stringResource(R.string.delete_channel_message, uiState.channelTitle)) },
            confirmButton = { TextButton(onClick = viewModel::onConfirmDelete) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::onCancelDelete) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

/**
 * The dark block at the top, laid out like a podcast's: actions, the channel's picture with its category,
 * name and video count beside it, then the "latest video" (or "continue") and queue buttons.
 */
@Composable
private fun ChannelHeader(
    title: String,
    thumbnailUrl: String?,
    category: String?,
    countLine: String,
    onOpenQueue: () -> Unit,
    onBack: () -> Unit,
    onCategories: () -> Unit,
    onOpenInYoutube: (() -> Unit)?,
    onDelete: () -> Unit,
    blockColor: androidx.compose.ui.graphics.Color
) {
    val base = DotTheme.colors
    val block by animateColorAsState(blockColor, label = "channelHeaderBlock")
    val c = colorsOnBlock(base, block)
    CompositionLocalProvider(LocalDotColors provides c) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(block)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DotIconButton(DotIcons.Back, stringResource(R.string.action_back), onBack)
                Spacer(Modifier.weight(1f))
                DotIconButton(DotIcons.Tag, stringResource(R.string.action_manage_categories), onCategories)
                ChannelMoreMenu(onCategories, onDelete)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ChannelAvatar(thumbnailUrl, title, 130.dp)
                // Centred beside the picture while it's short; a long name grows the column instead of being cut.
                Column(
                    modifier = Modifier.weight(1f).heightIn(min = 130.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    category?.let {
                        Text(it.upperCs(), style = DotType.label.copy(letterSpacing = 2.sp), color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(title.upperCs(), style = DotType.showTitle.copy(fontSize = 30.sp), color = c.text)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onOpenInYoutube != null) {
                    // YouTube's red with white text in both themes. In the dark theme the header itself is that red,
                    // so the button gets a white outline there to stay apart from it.
                    val youtubeRed = TabAccent.YouTube.lightAccent
                    CompositionLocalProvider(LocalDotColors provides c.copy(accent = youtubeRed, onAccent = Color.White)) {
                        DotPrimaryButton(
                            stringResource(R.string.nav_youtube),
                            DotIcons.YouTube,
                            onOpenInYoutube,
                            modifier = Modifier
                                .weight(1f)
                                .then(if (LocalDarkTheme.current) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(14.dp)) else Modifier)
                        )
                    }
                }
                DotOutlinedButton(stringResource(R.string.queue), DotIcons.QueuePlay, onOpenQueue)
            }
            Text(
                countLine,
                style = DotType.label.copy(letterSpacing = 1.5.sp),
                color = c.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Three dots: categories, delete the channel. (YouTube is the header's own button.) */
@Composable
private fun ChannelMoreMenu(onCategories: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        DotIconButton(DotIcons.More, stringResource(R.string.action_more), { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.action_manage_categories)) }, onClick = { expanded = false; onCategories() })
            DropdownMenuItem(text = { Text(stringResource(R.string.delete_channel_title)) }, onClick = { expanded = false; onDelete() })
        }
    }
}

private fun EpisodeFilter.videoShownRes(): Int = when (this) {
    EpisodeFilter.All -> R.string.shown_all_videos
    EpisodeFilter.Unplayed -> R.string.shown_unwatched
    EpisodeFilter.Played -> R.string.shown_watched
}
