package com.berpod.app.ui.youtube.channels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.berpod.app.ui.articles.initials
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType

/**
 * A channel's picture as a rounded square, like a podcast cover: the real picture via Coil when known
 * (read from the channel's page), else a gradient with initials. [size] null fills the available width
 * (the channels grid). [unreadCount] adds the same corner badge podcast covers have.
 */
@Composable
fun ChannelAvatar(thumbnailUrl: String?, title: String, size: Dp?, unreadCount: Int = 0) {
    val c = DotTheme.colors
    // The badge sits on the corner and sticks out of it, so only the picture itself is clipped.
    Box {
        BoxWithConstraints(
            modifier = Modifier
                .then(if (size != null) Modifier.size(size) else Modifier.fillMaxWidth().aspectRatio(1f))
                .clip(RoundedCornerShape(cornerFor(size)))
                .background(Brush.linearGradient(listOf(c.accent, c.accent.copy(alpha = 0.55f)))),
            contentAlignment = Alignment.Center
        ) {
            if (thumbnailUrl != null) {
                AsyncImage(model = thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            } else {
                Text(
                    initials(title),
                    style = DotType.chip.copy(fontSize = (maxWidth.value / 3).sp, fontWeight = FontWeight.W800, letterSpacing = 1.sp),
                    color = c.onAccent
                )
            }
        }
        if (unreadCount > 0) {
            val shape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .clip(shape)
                    .background(c.accent)
                    .border(2.dp, c.background, shape)
                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (unreadCount > 99) "99+" else unreadCount.toString(),
                    style = DotType.label.copy(fontSize = 11.sp, fontWeight = FontWeight.W800, letterSpacing = 0.sp),
                    color = c.onAccent,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Grid covers round like podcast covers (14 dp); small pictures round in proportion. */
private fun cornerFor(size: Dp?): Dp = if (size == null) 14.dp else (size * 0.22f).coerceAtMost(14.dp)
