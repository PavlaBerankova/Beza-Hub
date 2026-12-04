package com.berpod.app.ui.youtube

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

/**
 * A video as a card, YouTube style (Fronta and Nové): the video's picture across the whole width, then "WHEN · CHANNEL",
 * the title and buttons that open the video in the YouTube app or in a browser, so it needs no extra tap.
 * The picture and the text open the video's page (description, "zhlédnuto"); a divider closes each card.
 * [actions] come after the two buttons (Nové adds "add to queue" there).
 */
@Composable
fun VideoCard(
    video: YoutubeVideoEntity,
    channelTitle: String,
    /** The date or "před 2 h"; null leaves just the channel. */
    whenLabel: String?,
    onClick: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val c = DotTheme.colors
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.choose_browser)
    val openInApp = { openInYoutube(context, video.videoUrl) }

    Column(modifier = Modifier.fillMaxWidth().background(c.background)) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // YouTube's `hqdefault` is 4:3 with black bars around a 16:9 picture; cropping to 16:9 drops the bars.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(c.divider)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            DotIcon(DotIcons.YouTube, 36.dp, monochrome = c.textMuted)
            if (video.thumbnailUrl != null) {
                AsyncImage(model = video.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                listOfNotNull(whenLabel, channelTitle).joinToString(" · ").upperCs(),
                style = DotType.meta.copy(fontSize = 10.sp, fontWeight = FontWeight.W600),
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                video.title,
                style = DotType.episodeTitle,
                color = c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OpenButton(
                icon = DotIcons.YouTube,
                label = stringResource(R.string.in_youtube_button),
                description = stringResource(R.string.action_open_in_youtube),
                onClick = openInApp,
                modifier = Modifier.weight(1f)
            )
            OpenButton(
                icon = DotIcons.OpenExternal,
                label = stringResource(R.string.in_browser_button),
                description = stringResource(R.string.action_open_in_browser),
                onClick = { openInBrowser(context, video.videoUrl, chooserTitle) },
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
    // Separates one video from the next.
    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = c.divider)
    }
}

/** An outlined button with an icon and a label, like the ones on the video's page. */
@Composable
private fun OpenButton(icon: DotIconSpec, label: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = DotTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .border(1.dp, c.outline, shape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DotIcon(icon, 18.dp)
        Spacer(Modifier.width(8.dp))
        Text(label.upperCs(), style = DotType.label.copy(fontWeight = FontWeight.W700, letterSpacing = 1.sp), color = c.text, maxLines = 1)
    }
}
