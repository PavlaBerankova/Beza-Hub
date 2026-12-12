package com.berpod.app.ui.youtube.queue

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.berpod.app.R
import com.berpod.app.data.local.YoutubeVideoEntity
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.youtube.VideoTileAction
import com.berpod.app.ui.youtube.VideoTileRow

/** A video in YouTube › Fronta: a [VideoTileRow] whose own buttons mark it watched and (the queue button) take it out of the queue. */
@Composable
fun QueueVideoRow(
    video: YoutubeVideoEntity,
    channelTitle: String,
    whenLabel: String?,
    onOpenDetail: () -> Unit,
    onMarkWatched: () -> Unit,
    onRemove: () -> Unit
) {
    val isWatched = video.watchedAtMs != null
    VideoTileRow(
        video = video,
        channelTitle = channelTitle,
        whenLabel = whenLabel,
        onOpenDetail = onOpenDetail,
        actions = listOf(
            VideoTileAction(
                icon = if (isWatched) DotIcons.WatchedCheck else DotIcons.Watching,
                description = stringResource(if (isWatched) R.string.status_watched else R.string.action_mark_watched),
                isDone = isWatched,
                onClick = onMarkWatched
            ),
            // Every video here is queued: the queue button shows it (accent check) and pressing it takes it out.
            VideoTileAction(
                icon = DotIcons.QueuedCheck,
                description = stringResource(R.string.action_remove_from_queue),
                isDone = true,
                togglesOff = true,
                onClick = onRemove
            )
        )
    )
}
