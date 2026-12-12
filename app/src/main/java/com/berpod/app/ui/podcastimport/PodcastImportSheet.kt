package com.berpod.app.ui.podcastimport

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.berpod.app.R
import com.berpod.app.ui.articles.czechCount
import com.berpod.app.ui.dot.DotIcon
import com.berpod.app.ui.dot.DotIconButton
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.dot.DotPrimaryButton
import com.berpod.app.ui.dot.DotProgress
import com.berpod.app.ui.dot.upperCs
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType

/**
 * "IMPORT PODCASTŮ": the podcasts found in the file with a tick each (those the user has are greyed out),
 * then the progress, then what was added, what the user had and what failed (with why).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastImportSheet(state: PodcastImportState, controller: PodcastImportController, onChooseOtherFile: () -> Unit) {
    val c = DotTheme.colors
    ModalBottomSheet(
        onDismissRequest = controller::dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp).size(width = 44.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(c.outline))
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.import_title).upperCs(),
                    style = DotType.title.copy(fontSize = 22.sp, fontWeight = FontWeight.W800, letterSpacing = 2.sp),
                    color = c.text,
                    modifier = Modifier.weight(1f)
                )
                DotIconButton(DotIcons.Close, stringResource(R.string.action_close), controller::dismiss)
            }

            if (state.fileError != null) {
                Text(state.fileError, style = DotType.body, color = c.text)
                Text(stringResource(R.string.settings_transfer_help), style = DotType.body.copy(fontSize = 13.sp), color = c.textMuted)
                DotPrimaryButton(label = stringResource(R.string.import_choose_other), icon = null, onClick = onChooseOtherFile)
                return@Column
            }

            Header(state, controller)

            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(state.items, key = { it.feed.url }) { item ->
                    ImportRow(item, state.phase, onToggle = { controller.toggle(item.feed.url) })
                    HorizontalDivider(color = c.divider)
                }
            }

            when (state.phase) {
                ImportPhase.Review -> DotPrimaryButton(
                    label = stringResource(R.string.import_start, state.toImport),
                    icon = null,
                    onClick = controller::start,
                    enabled = state.toImport > 0
                )
                ImportPhase.Running -> Text(
                    stringResource(R.string.import_running_hint),
                    style = DotType.body.copy(fontSize = 13.sp),
                    color = c.textMuted
                )
                ImportPhase.Done -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.failed > 0) {
                        DotPrimaryButton(label = stringResource(R.string.import_retry, state.failed), icon = null, onClick = controller::retryFailed)
                    }
                    Text(
                        stringResource(R.string.import_done).upperCs(),
                        style = DotType.rowTitle.copy(fontWeight = FontWeight.W700),
                        color = c.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button, onClick = controller::dismiss)
                            .padding(vertical = 14.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** The counts above the list, and "Vybrat vše" while choosing or the progress while importing. */
@Composable
private fun Header(state: PodcastImportState, controller: PodcastImportController) {
    val c = DotTheme.colors
    when (state.phase) {
        ImportPhase.Review -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                listOfNotNull(
                    czechCount(state.items.size, "podcast", "podcasty", "podcastů"),
                    state.alreadyAdded.takeIf { it > 0 }?.let { "${stringResource(R.string.import_summary_already)} $it".upperCs() }
                ).joinToString(" · "),
                style = DotType.label.copy(letterSpacing = 1.sp),
                color = c.textMuted,
                modifier = Modifier.weight(1f)
            )
            val allSelected = state.items.filter { it.status != ImportStatus.AlreadyAdded }.all { it.selected }
            Text(
                stringResource(if (allSelected) R.string.import_select_none else R.string.import_select_all).upperCs(),
                style = DotType.label.copy(fontWeight = FontWeight.W700, letterSpacing = 1.sp),
                color = c.accent,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = controller::toggleAll).padding(6.dp)
            )
        }
        ImportPhase.Running -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.import_running, state.runDone, state.runTotal).upperCs(),
                style = DotType.label.copy(fontWeight = FontWeight.W700, letterSpacing = 1.sp),
                color = c.text
            )
            DotProgress(if (state.runTotal == 0) 0f else state.runDone.toFloat() / state.runTotal, cells = 32)
        }
        ImportPhase.Done -> Text(
            listOf(
                "${stringResource(R.string.import_summary_added)} ${state.added}",
                "${stringResource(R.string.import_summary_already)} ${state.alreadyAdded}",
                "${stringResource(R.string.import_summary_failed)} ${state.failed}"
            ).joinToString(" · ").upperCs(),
            style = DotType.label.copy(fontWeight = FontWeight.W700, letterSpacing = 1.sp),
            color = c.text
        )
    }
}

@Composable
private fun ImportRow(item: ImportItem, phase: ImportPhase, onToggle: () -> Unit) {
    val c = DotTheme.colors
    val canToggle = phase == ImportPhase.Review && item.status != ImportStatus.AlreadyAdded
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canToggle) Modifier.clickable(role = Role.Checkbox, onClick = onToggle) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            when {
                phase == ImportPhase.Review && item.status != ImportStatus.AlreadyAdded -> Checkbox(
                    checked = item.selected,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = c.accent, checkmarkColor = c.onAccent, uncheckedColor = c.outline)
                )
                item.status == ImportStatus.Working -> CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, strokeWidth = 2.dp)
                // The check is drawn for accent backgrounds; here it needs a colour of its own.
                item.status == ImportStatus.Added -> DotIcon(DotIcons.Check, 20.dp, monochrome = c.accent)
                item.status == ImportStatus.AlreadyAdded -> DotIcon(DotIcons.Check, 20.dp, monochrome = c.textMuted)
                item.status is ImportStatus.Failed -> DotIcon(DotIcons.Close, 18.dp)
                else -> Box(Modifier.size(7.dp).clip(RoundedCornerShape(1.dp)).background(c.outline))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.title,
                style = DotType.rowTitle.copy(fontWeight = FontWeight.W600),
                color = if (item.status == ImportStatus.AlreadyAdded || (phase == ImportPhase.Review && !item.selected)) c.textMuted else c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val detail = when (val s = item.status) {
                ImportStatus.AlreadyAdded -> stringResource(R.string.import_status_already)
                ImportStatus.Added -> stringResource(R.string.import_status_added)
                ImportStatus.Working -> stringResource(R.string.import_status_working)
                is ImportStatus.Failed -> s.message
                ImportStatus.Waiting -> item.feed.url.removePrefix("https://").removePrefix("http://")
            }
            Text(
                detail,
                style = DotType.meta,
                color = if (item.status is ImportStatus.Failed) c.accent else c.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
