package com.berpod.app.ui.podcastimport

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Larger than any real subscription list; a bigger file is surely something else. */
private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

/** The text of a file the user picked or shared, refused when it is suspiciously large. */
suspend fun readImportFile(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("Soubor nejde otevřít")
    stream.use { input ->
        // InputStream.readNBytes needs API 33; read in chunks and stop once past the limit.
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_IMPORT_BYTES) throw IOException("Soubor je příliš velký")
        }
        out.toString(Charsets.UTF_8.name())
    }
}

/**
 * Opens the system file picker and hands the chosen file to the import. Every type is offered: phones label
 * .opml files inconsistently (text/x-opml, text/xml, application/octet-stream…), so a narrower filter hides them.
 */
@Composable
fun rememberImportFilePicker(controller: PodcastImportController): () -> Unit {
    val context = LocalContext.current.applicationContext
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) controller.openFile { readImportFile(context, uri) }
    }
    return { launcher.launch(arrayOf("*/*")) }
}
