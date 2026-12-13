package com.berpod.app.ui.youtube.video

import androidx.compose.runtime.getValue
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.berpod.app.R
import com.berpod.app.data.local.YoutubeVideoEntity
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.stateDescription
import com.berpod.app.data.local.VideoWithChannel
import com.berpod.app.ui.common.htmlText
import com.berpod.app.ui.dot.DotIcon
import com.berpod.app.ui.dot.DotIconButton
import com.berpod.app.ui.dot.DotIconSpec
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.dot.SectionSeparator
import com.berpod.app.ui.dot.formatDotDate
import com.berpod.app.ui.dot.upperCs
import com.berpod.app.ui.theme.DotTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.berpod.app.ui.podcastlist.colorsOnBlock
import com.berpod.app.ui.podcastlist.headerBlockColor
import com.berpod.app.ui.podcastlist.isLightTint
import com.berpod.app.ui.theme.LocalDarkTheme
import com.berpod.app.ui.theme.LocalDotColors
import com.berpod.app.ui.theme.TabAccent
import com.berpod.app.ui.theme.DotType
import com.berpod.app.ui.youtube.newvideos.CompactVideoRow

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Dot Matrix video detail (canvas "Y4 · Video"): the thumbnail opens the video in YouTube, then details. */
@Composable
fun VideoDetailScreen(viewModelFactory: ViewModelProvider.Factory, onBack: () -> Unit, onVideoClick: (Long) -> Unit) {
    val viewModel: VideoDetailViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val c = DotTheme.colors
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onSnackbarMessageShown()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = c.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).verticalScroll(rememberScrollState())
        ) {
            run {
                // Like the podcast and episode pages: a dark block behind the status bar holds the top bar, the
                // thumbnail, the channel, the title and the buttons; the rest sits below it.
                OnHeaderBlock {
                    val hc = DotTheme.colors
                    Row(
                        Modifier.fillMaxWidth().background(hc.background).statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DotIconButton(DotIcons.Back, stringResource(R.string.action_back), onBack)
                        Spacer(Modifier.weight(1f))
                        VideoShareButton(uiState.item?.video)
                    }
                }
            }
            val item = uiState.item
            when {
                item != null -> VideoContent(
                    item = item,
                    uiState = uiState,
                    viewModel = viewModel,
                    onVideoClick = onVideoClick
                )
                uiState.isLoaded -> Text(
                    stringResource(R.string.video_missing),
                    style = DotType.body,
                    color = c.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoContent(
    item: VideoWithChannel,
    uiState: VideoDetailUiState,
    viewModel: VideoDetailViewModel,
    onVideoClick: (Long) -> Unit
) {
    val c = DotTheme.colors
    val video = item.video
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.choose_browser)

    VideoPreview(video, onOpen = { openInYoutube(context, video.videoUrl) })

    OnHeaderBlock {
    @Suppress("NAME_SHADOWING") val c = DotTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().background(c.background).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Just the release date and the title under the thumbnail (no channel picture here).
        formatDotDate(video.pubDateMillis)?.let { Text(it, style = DotType.label, color = c.textMuted) }
        Text(
            video.title,
            style = DotType.title.copy(fontSize = 22.sp, lineHeight = 29.sp),
            color = c.text,
            modifier = Modifier.semantics { heading() }
        )
    }
    }

    Column(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SquareIconButton(
                icon = if (uiState.isQueued) DotIcons.QueuedCheck else DotIcons.Queue,
                description = stringResource(if (uiState.isQueued) R.string.action_remove_from_queue else R.string.action_add_to_queue),
                label = stringResource(if (uiState.isQueued) R.string.in_queue else R.string.to_queue),
                modifier = Modifier.weight(1f),
                outlinedAccent = uiState.isQueued,
                onClick = viewModel::onToggleQueue
            )
            WatchedSquare(isWatched = uiState.isWatched, modifier = Modifier.weight(1f), onClick = viewModel::onToggleWatched)
            SquareIconButton(
                icon = DotIcons.Globe,
                description = stringResource(R.string.action_open_in_browser),
                label = stringResource(R.string.browser_short),
                modifier = Modifier.weight(1f)
            ) {
                openInBrowser(context, video.videoUrl, chooserTitle)
            }
        }

        val description = remember(video.description) { htmlText(video.description, c.accent) }
        if (description != null) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionSeparator(stringResource(R.string.section_about_video))
                Text(description, style = DotType.reading, color = c.text)
            }
        }

        if (uiState.nextInQueue.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionSeparator(stringResource(R.string.section_next_in_queue), uiState.nextInQueue.size.toString())
                Column {
                    uiState.nextInQueue.forEachIndexed { index, next ->
                        CompactVideoRow(
                            video = next.video,
                            channelTitle = next.channelTitle,
                            whenLabel = null,
                            onClick = { onVideoClick(next.video.id) },
                            showDivider = index < uiState.nextInQueue.lastIndex
                        )
                    }
                }
            }
        }
    }
}

/** The share button in the top bar: the video's title and YouTube link through the system's share sheet. */
@Composable
private fun VideoShareButton(video: YoutubeVideoEntity?) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.action_share)
    DotIconButton(DotIcons.Share, shareTitle, onClick = { if (video != null) shareVideo(context, video, shareTitle) })
}

/**
 * Draws [content] with the colours for the dark header block (as on the podcast and episode pages); the content paints
 * the block itself with the provided background. Status bar icons follow the block while the page is open.
 */
@Composable
private fun OnHeaderBlock(content: @Composable () -> Unit) {
    val block = headerBlockColor(TabAccent.YouTube)
    val view = LocalView.current
    val systemDark = LocalDarkTheme.current
    val lightBlock = isLightTint(block)
    DisposableEffect(lightBlock, systemDark) {
        val controller = view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = lightBlock
        onDispose { controller?.isAppearanceLightStatusBars = !systemDark }
    }
    CompositionLocalProvider(LocalDotColors provides colorsOnBlock(DotTheme.colors, block), content = content)
}

/** The thumbnail of the video with a play button; tapping it opens the video in the YouTube app (nothing plays inside the app). */
@Composable
private fun VideoPreview(video: YoutubeVideoEntity, onOpen: () -> Unit) {
    val c = DotTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(c.divider)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.action_open_in_youtube), onClick = onOpen),
        contentAlignment = Alignment.Center
    ) {
        DotIcon(DotIcons.YouTube, 40.dp, monochrome = c.textMuted)
        if (video.thumbnailUrl != null) {
            AsyncImage(model = video.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
        Box(
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(c.accent.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            DotIcon(DotIcons.PlaySolid, 22.dp, monochrome = c.onAccent)
        }
    }
}

/**
 * One of the three equal buttons under the header (48 dp tall): queue, watched and browser, each an icon with a short
 * [label]. The YouTube app opens from the play button on the thumbnail. [outlinedAccent] = done (queued, watched):
 * accent outline and an accent check in the icon.
 */
@Composable
private fun SquareIconButton(
    icon: DotIconSpec,
    description: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    outlinedAccent: Boolean = false,
    onClick: () -> Unit
) {
    val c = DotTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .border(if (outlinedAccent) 1.5.dp else 1.dp, if (outlinedAccent) c.accent else c.outline, shape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        val tint = c.text
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Done (queued, watched): the icon in its own colours, so its check shows in the accent.
            DotIcon(icon, 20.dp, monochrome = if (outlinedAccent) null else tint)
            if (label != null) {
                Text(
                    label.upperCs(),
                    style = DotType.label.copy(fontSize = 11.sp, fontWeight = FontWeight.W700, letterSpacing = 0.8.sp),
                    color = tint,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * The watched toggle: an eye while not watched; once watched, an eye with an accent check and an accent outline.
 * Pressing it again takes the mark back.
 */
@Composable
private fun WatchedSquare(isWatched: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val stateText = stringResource(if (isWatched) R.string.status_watched else R.string.status_not_watched)
    SquareIconButton(
        icon = if (isWatched) DotIcons.WatchedCheck else DotIcons.Watching,
        description = stringResource(if (isWatched) R.string.action_mark_unwatched else R.string.action_mark_watched),
        label = stringResource(R.string.status_watched),
        modifier = modifier.semantics { stateDescription = stateText },
        outlinedAccent = isWatched,
        onClick = onClick
    )
}
