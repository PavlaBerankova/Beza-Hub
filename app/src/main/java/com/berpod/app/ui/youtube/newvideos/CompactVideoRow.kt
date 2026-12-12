package com.berpod.app.ui.youtube.newvideos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.berpod.app.ui.youtube.video.openInYoutube
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.berpod.app.R
import androidx.compose.ui.res.stringResource
import com.berpod.app.data.local.YoutubeVideoEntity
import com.berpod.app.ui.dot.DotIcon
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.dot.upperCs
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType

/** How [CompactVideoRow] lays out a video. */
enum class VideoRowStyle {
    /** Text only: "CHANNEL · WHEN", title (up to 3 lines), queue button. */
    TextOnly,
    /** Full-width 16:9 thumbnail with a play button (opens YouTube), then the text with the queue button beside it. */
    FullWidthThumbnail
}

/**
 * The style every video row uses. TextOnly is on trial (from 2026-11-29); FullWidthThumbnail is the
 * kept alternative — switch here to try it.
 */
val DefaultVideoRowStyle = VideoRowStyle.TextOnly

/**
 * Compact Dot Matrix video row (Nové, Fronta, channel detail, "next in queue"), laid out per [style].
 * Optional [actions] hold the queue button. No play/pause square here — opening the row is how a video plays.
 */
@Composable
fun CompactVideoRow(
    video: YoutubeVideoEntity,
    channelTitle: String,
    whenLabel: String?,
    onClick: () -> Unit,
    showDivider: Boolean = true,
    /** Shows the "Nové" label after the date (an unwatched, recent video the user has not seen yet). */
    isNew: Boolean = false,
    style: VideoRowStyle = DefaultVideoRowStyle,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val c = DotTheme.colors
    val context = LocalContext.current
    Column {
        when (style) {
            VideoRowStyle.TextOnly -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClick)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VideoMetaLine(channelTitle, whenLabel, isNew)
                    Text(video.title, style = DotType.episodeTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                actions()
            }

            VideoRowStyle.FullWidthThumbnail -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClick)
                    .padding(top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(c.divider)) {
                    DotIcon(DotIcons.YouTube, 32.dp, monochrome = c.textMuted, modifier = Modifier.align(Alignment.Center))
                    if (video.thumbnailUrl != null) {
                        AsyncImage(model = video.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                    }
                    // The same play button as in Fronta and on the video's page: opens the video in the YouTube app.
                    val openLabel = stringResource(R.string.action_open_in_youtube)
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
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
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VideoMetaLine(channelTitle, whenLabel, isNew)
                        Text(video.title, style = DotType.episodeTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    actions()
                }
            }
        }
        if (showDivider) HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = c.divider)
    }
}

/** "CHANNEL · WHEN" (just "WHEN" for a blank channel, as on the channel's own page) with the optional "Nové" label. */
@Composable
private fun VideoMetaLine(channelTitle: String, whenLabel: String?, isNew: Boolean) {
    val c = DotTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            listOfNotNull(channelTitle.takeIf { it.isNotBlank() }, whenLabel).joinToString(" · ").upperCs(),
            style = DotType.meta.copy(fontSize = 10.sp, fontWeight = FontWeight.W600),
            color = c.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isNew) {
            Text(
                stringResource(R.string.badge_new_video).upperCs(),
                style = DotType.label.copy(fontSize = 10.sp, fontWeight = FontWeight.W700, letterSpacing = 1.sp),
                color = c.onAccent,
                maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(c.accent).padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
