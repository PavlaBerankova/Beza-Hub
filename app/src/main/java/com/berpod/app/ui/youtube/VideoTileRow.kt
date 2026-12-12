package com.berpod.app.ui.youtube

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.berpod.app.R
import com.berpod.app.data.local.YoutubeVideoEntity
import com.berpod.app.ui.dot.DotIcon
import com.berpod.app.ui.dot.DotIconSpec
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.dot.upperCs
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType
import com.berpod.app.ui.youtube.video.openInBrowser
import com.berpod.app.ui.youtube.video.openInYoutube
import com.berpod.app.ui.youtube.video.shareVideo

private val ThumbGap = 10.dp
private val ButtonGap = 8.dp

/**
 * A video row in YouTube › Fronta and › Nové (design "návrh 2 / A", 2026-12-05): the 16:9 thumbnail (a play button on it opens the video in the YouTube app) with four square buttons beside it, stacked as tall as the thumbnail; below them "CHANNEL · WHEN"
 * and the title across the full width. The buttons: open in a browser, the two [actions] and share (Fronta: watched, in the queue; Nové: watched, add
 * to the queue). Tapping the row or the thumbnail opens the video's page.
 */
@Composable
fun VideoTileRow(
    video: YoutubeVideoEntity,
    channelTitle: String,
    whenLabel: String?,
    onOpenDetail: () -> Unit,
    actions: List<VideoTileAction>
) {
    val c = DotTheme.colors
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.choose_browser)
    val shareTitle = stringResource(R.string.action_share)

    Column(modifier = Modifier.fillMaxWidth().background(c.background)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenDetail)
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // n squares of side s with n − 1 gaps are as tall as the 16:9 thumbnail beside them:
                // 9/16 · (width − gap − s) = n·s + (n − 1)·buttonGap. n = browser + the row's actions + share.
                val n = actions.size + 2
                val side: Dp = ((maxWidth - ThumbGap) * (9f / 16f) - ButtonGap * (n - 1)) / (n + 9f / 16f)
                val thumbHeight = side * n + ButtonGap * (n - 1)
                Row(horizontalArrangement = Arrangement.spacedBy(ThumbGap)) {
                    Box(
                        modifier = Modifier.weight(1f).height(thumbHeight).clip(RoundedCornerShape(12.dp)).background(c.divider),
                        contentAlignment = Alignment.Center
                    ) {
                        DotIcon(DotIcons.YouTube, 32.dp, monochrome = c.textMuted)
                        if (video.thumbnailUrl != null) {
                            AsyncImage(model = video.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                        }
                        // The same play button as on the video's page: opens the video in the YouTube app.
                        val openLabel = stringResource(R.string.action_open_in_youtube)
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(c.accent.copy(alpha = 0.92f))
                                .clickable(role = Role.Button, onClickLabel = openLabel) { openInYoutube(context, video.videoUrl) }
                                .semantics { contentDescription = openLabel },
                            contentAlignment = Alignment.Center
                        ) {
                            DotIcon(DotIcons.PlaySolid, 22.dp, monochrome = c.onAccent)
                        }
                    }
                    Column(modifier = Modifier.width(side), verticalArrangement = Arrangement.spacedBy(ButtonGap)) {
                        SquareButton(DotIcons.Globe, stringResource(R.string.action_open_in_browser), side) {
                            openInBrowser(context, video.videoUrl, chooserTitle)
                        }
                        actions.forEach { action ->
                            SquareButton(action.icon, action.description, side, done = action.isDone) {
                                if (!action.isDone || action.togglesOff) action.onClick()
                            }
                        }
                        SquareButton(DotIcons.Share, shareTitle, side) { shareVideo(context, video, shareTitle) }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    listOfNotNull(channelTitle.takeIf { it.isNotBlank() }, whenLabel).joinToString(" · ").upperCs(),
                    style = DotType.meta.copy(fontSize = 10.sp, fontWeight = FontWeight.W600),
                    color = c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(video.title, style = DotType.episodeTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = c.divider)
    }
}

/**
 * One of a [VideoTileRow]'s own buttons. Once [isDone] (watched, queued) it gets an accent outline and its icon shows the
 * done state (with an accent check); pressing it then does nothing, unless it [togglesOff] (the queue button in Fronta,
 * which takes the video out of the queue).
 */
data class VideoTileAction(
    val icon: DotIconSpec,
    val description: String,
    val isDone: Boolean,
    val togglesOff: Boolean = false,
    val onClick: () -> Unit
)

/** An outlined square icon button; [done] = accent outline and the icon in its own colours (accent check). */
@Composable
private fun SquareButton(icon: DotIconSpec, description: String, side: Dp, done: Boolean = false, onClick: () -> Unit) {
    val c = DotTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(side)
            .clip(shape)
            .background(c.background)
            .border(if (done) 1.5.dp else 1.dp, if (done) c.accent else c.outline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        DotIcon(icon, 18.dp, monochrome = if (done) null else c.text)
    }
}
