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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.berpod.app.ui.dot.DotProgress
import com.berpod.app.ui.dot.upperCs
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType
import com.berpod.app.ui.youtube.remainingVideoText

/** How [CompactVideoRow] lays out a video. */
enum class VideoRowStyle {
    /** Text only: "CHANNEL · WHEN", title (up to 3 lines), duration with a small progress strip, queue button. */
    TextOnly,
    /** Full-width 16:9 thumbnail (duration badge + progress on it), then the text with the queue button beside it. */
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
    val fraction = episodeProgressFractionMs(video.lastPositionMs, video.durationMs)
    val remaining = remainingVideoText(video)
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
                    if (remaining != null || fraction != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            remaining?.let {
                                Text(it.upperCs(), style = DotType.chip.copy(fontWeight = FontWeight.W700), color = c.accent, maxLines = 1)
                            }
                            if (fraction != null) DotProgress(fraction, cells = 16, modifier = Modifier.width(96.dp))
                        }
                    }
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
                    remaining?.let {
                        Text(
                            it.upperCs(),
                            style = DotType.chip.copy(fontSize = 11.sp, fontWeight = FontWeight.W700),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.75f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    if (fraction != null) {
                        DotProgress(fraction, cells = 40, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp, vertical = 4.dp))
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

private fun episodeProgressFractionMs(lastPositionMs: Long, durationMs: Long?): Float? {
    if (lastPositionMs <= 0L || durationMs == null || durationMs <= 0L) return null
    return (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}
