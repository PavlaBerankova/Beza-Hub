package com.berpod.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.IntentCompat
import com.berpod.app.ui.podcastimport.readImportFile
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.berpod.app.ui.common.LocalDownloads
import com.berpod.app.ui.navigation.BerpodApp
import com.berpod.app.ui.theme.BerpodTheme

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* denial just means no visible notification */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch screen stays at least MIN_SPLASH_MS, so it doesn't just flicker past on a fast start.
        val shownAt = SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition { SystemClock.uptimeMillis() - shownAt < MIN_SPLASH_MS }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as BerpodApplication).container

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (savedInstanceState == null) handleImportIntent(intent)

        setContent {
            val darkMode by container.themeSettings.darkMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            BerpodTheme(
                darkOverride = darkMode,
                // Flips what is showing now, so the first tap on a light app always makes it dark.
                onToggle = { container.themeSettings.setDarkMode(!(darkMode ?: systemDark)) }
            ) {
                val downloads by container.downloadRepository.downloads.collectAsState()
                CompositionLocalProvider(LocalDownloads provides downloads) {
                    BerpodApp(container = container)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleImportIntent(intent)
    }

    /**
     * An OPML file opened with the app ("Otevřít v BEZA Hub") or shared to it from another podcast app's export
     * starts the import. A share may carry the file or, from some apps, its text.
     */
    private fun handleImportIntent(intent: Intent?) {
        intent ?: return
        val import = (application as BerpodApplication).container.podcastImport
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let { uri -> import.openFile { readImportFile(applicationContext, uri) } }
            Intent.ACTION_SEND -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                when {
                    uri != null -> import.openFile { readImportFile(applicationContext, uri) }
                    text != null -> import.openFile { text }
                    else -> return
                }
            }
            else -> return
        }
        // Handled once: a configuration change must not start the same import again.
        setIntent(Intent(this, MainActivity::class.java))
    }
}

/** How long the launch screen shows at the least. */
private const val MIN_SPLASH_MS = 1_200L
