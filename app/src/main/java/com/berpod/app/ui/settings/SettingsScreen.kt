package com.berpod.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import com.berpod.app.data.repository.DownloadRepository
import com.berpod.app.data.repository.DownloadSettings
import com.berpod.app.data.repository.ModuleSettings
import com.berpod.app.data.repository.DownloadStorage
import com.berpod.app.ui.episode.formatFileSize
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.berpod.app.R
import com.berpod.app.ui.dot.DotTitle
import com.berpod.app.ui.dot.SectionSeparator
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType
import com.berpod.app.ui.theme.LocalThemeController
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.berpod.app.ui.podcastimport.ImportPhase
import com.berpod.app.ui.podcastimport.PodcastImportController
import com.berpod.app.ui.podcastimport.rememberImportFilePicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The Nastavení tab: appearance now, more later; each group has its own separator. */
@Composable
fun SettingsScreen(
    downloadSettings: DownloadSettings,
    downloadRepository: DownloadRepository,
    podcastImport: PodcastImportController,
    moduleSettings: ModuleSettings
) {
    val c = DotTheme.colors
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        DotTitle(stringResource(R.string.nav_settings))

        SettingsGroup(stringResource(R.string.settings_modules)) {
            ModuleSettingsRows(moduleSettings)
        }

        SettingsGroup(stringResource(R.string.settings_appearance)) {
            val theme = LocalThemeController.current
            SettingsSwitchRow(
                title = stringResource(R.string.settings_dark_mode),
                hint = stringResource(R.string.settings_dark_mode_hint),
                checked = theme.isDark,
                onCheckedChange = { theme.toggle() }
            )
        }

        SettingsGroup(stringResource(R.string.settings_downloads)) {
            val wifiOnly by downloadSettings.wifiOnly.collectAsState()
            val deleteAfterPlayed by downloadSettings.deleteAfterPlayed.collectAsState()
            val storage by downloadRepository.storage.collectAsState(DownloadStorage(0, 0))
            val autoOnQueue by downloadSettings.autoDownloadOnQueue.collectAsState()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_downloads_auto),
                hint = stringResource(R.string.settings_downloads_auto_hint),
                checked = autoOnQueue,
                onCheckedChange = downloadSettings::setAutoDownloadOnQueue
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_downloads_wifi),
                hint = stringResource(R.string.settings_downloads_wifi_hint),
                checked = wifiOnly,
                onCheckedChange = {
                    downloadSettings.setWifiOnly(it)
                    scope.launch { downloadRepository.onWifiOnlyChanged() }
                }
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_downloads_delete),
                hint = stringResource(R.string.settings_downloads_delete_hint),
                checked = deleteAfterPlayed,
                onCheckedChange = downloadSettings::setDeleteAfterPlayed
            )
            SettingsValueRow(
                stringResource(R.string.settings_downloads_stored),
                if (storage.count == 0) stringResource(R.string.settings_downloads_none)
                else listOfNotNull("${storage.count}", formatFileSize(storage.bytes)).joinToString(" · ")
            )
            if (storage.count > 0) {
                Text(
                    stringResource(R.string.settings_downloads_delete_all),
                    style = DotType.rowTitle.copy(fontWeight = FontWeight.W700),
                    color = c.accent,
                    modifier = Modifier.clickable(role = Role.Button) { scope.launch { downloadRepository.removeAll() } }
                )
            }
        }

        SettingsGroup(stringResource(R.string.settings_transfer)) {
            TransferSettings(podcastImport)
        }

        SettingsGroup(stringResource(R.string.settings_about)) {
            val context = LocalContext.current
            val version = remember {
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.settings_app_name), style = DotType.title, color = c.text)
                Text(stringResource(R.string.settings_app_tagline), style = DotType.body, color = c.textMuted)
            }
            if (version.isNotEmpty()) {
                SettingsValueRow(stringResource(R.string.settings_version), version)
            }
            val uriHandler = LocalUriHandler.current
            SettingsActionRow(
                title = stringResource(R.string.settings_privacy),
                hint = stringResource(R.string.settings_privacy_hint),
                onClick = { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } }
            )
        }
    }
}

/** The privacy policy Google Play links to as well; the address must not change. */
private const val PRIVACY_POLICY_URL = "https://pavlaberankova.cz/beza-hub/soukromi/"

/** One switch per module; the last one that is on can't be turned off. */
@Composable
private fun ModuleSettingsRows(moduleSettings: ModuleSettings) {
    val c = DotTheme.colors
    val modules by moduleSettings.modules.collectAsState()
    Text(stringResource(R.string.settings_modules_hint), style = DotType.body.copy(fontSize = 13.sp), color = c.textMuted)
    val lastHint = stringResource(R.string.settings_modules_last)
    SettingsSwitchRow(
        title = stringResource(R.string.nav_podcasts),
        hint = if (modules.single && modules.podcasts) lastHint else null,
        checked = modules.podcasts,
        enabled = !(modules.single && modules.podcasts),
        onCheckedChange = { moduleSettings.setModules(modules.copy(podcasts = it)) }
    )
    SettingsSwitchRow(
        title = stringResource(R.string.nav_youtube),
        hint = if (modules.single && modules.youtube) lastHint else null,
        checked = modules.youtube,
        enabled = !(modules.single && modules.youtube),
        onCheckedChange = { moduleSettings.setModules(modules.copy(youtube = it)) }
    )
    SettingsSwitchRow(
        title = stringResource(R.string.nav_articles),
        hint = if (modules.single && modules.articles) lastHint else null,
        checked = modules.articles,
        enabled = !(modules.single && modules.articles),
        onCheckedChange = { moduleSettings.setModules(modules.copy(articles = it)) }
    )
}

/** Import from another app's OPML export, export of the user's own podcasts, and how to get the file. */
@Composable
private fun TransferSettings(podcastImport: PodcastImportController) {
    val c = DotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val importState by podcastImport.state.collectAsState()
    val pickFile = rememberImportFilePicker(podcastImport)
    val exportDone = stringResource(R.string.settings_export_done)
    val exportFailed = stringResource(R.string.settings_export_failed)
    val exportEmpty = stringResource(R.string.settings_export_empty)
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-opml")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val message = runCatching {
                val opml = podcastImport.exportOpml()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(opml.toByteArray(Charsets.UTF_8)) }
                        ?: error("no stream")
                }
                exportDone.format(opml.split("<outline ").size - 1)
            }.getOrElse { exportFailed }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // An import the user hid while it ran (or that finished meanwhile) can be shown again from here.
    val hidden = importState?.takeIf { !it.visible }
    val importHint = when {
        hidden == null -> stringResource(R.string.settings_import_hint)
        hidden.phase == ImportPhase.Running -> stringResource(R.string.settings_import_running, hidden.runDone, hidden.runTotal)
        else -> stringResource(R.string.settings_import_done)
    }
    SettingsActionRow(
        title = stringResource(R.string.settings_import),
        hint = importHint,
        onClick = { if (hidden != null) podcastImport.show() else pickFile() }
    )
    SettingsActionRow(
        title = stringResource(R.string.settings_export),
        hint = stringResource(R.string.settings_export_hint),
        onClick = {
            scope.launch {
                if (podcastImport.exportOpml().contains("<outline ")) createFile.launch("beza-hub-podcasty.opml")
                else Toast.makeText(context, exportEmpty, Toast.LENGTH_SHORT).show()
            }
        }
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.settings_transfer_help_title), style = DotType.rowTitle.copy(fontWeight = FontWeight.W700), color = c.text)
        Text(stringResource(R.string.settings_transfer_help), style = DotType.body.copy(fontSize = 13.sp), color = c.textMuted)
    }
}

/** A row that does something when tapped: a title with a hint under it and an arrow. */
@Composable
private fun SettingsActionRow(title: String, hint: String, onClick: () -> Unit) {
    val c = DotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = DotType.rowTitle.copy(fontWeight = FontWeight.W700), color = c.accent)
            Text(hint, style = DotType.body.copy(fontSize = 13.sp), color = c.textMuted)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionSeparator(title)
        content()
    }
}

@Composable
private fun SettingsSwitchRow(title: String, hint: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = DotTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = DotType.rowTitle.copy(fontWeight = FontWeight.W700), color = c.text)
            if (hint != null) Text(hint, style = DotType.body.copy(fontSize = 13.sp), color = c.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                // The last module that is on: still shown on, but it can't be switched off.
                disabledCheckedThumbColor = c.onAccent,
                disabledCheckedTrackColor = c.accent.copy(alpha = 0.45f),
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                uncheckedThumbColor = c.textMuted,
                uncheckedTrackColor = c.background,
                uncheckedBorderColor = c.outline
            )
        )
    }
}

@Composable
private fun SettingsValueRow(label: String, value: String) {
    val c = DotTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = DotType.rowTitle, color = c.text, modifier = Modifier.weight(1f))
        Text(value, style = DotType.rowTitle, color = c.textMuted)
    }
}
