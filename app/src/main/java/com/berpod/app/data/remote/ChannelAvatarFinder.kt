package com.berpod.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI

/**
 * YouTube's feed has no channel picture, but the channel's page names it in `og:image`
 * (a yt3.googleusercontent.com address). Reading stops as soon as it is found — it sits in the page's
 * first few hundred kB, while the whole page is over a megabyte.
 */
class ChannelAvatarFinder {

    /** The picture of the channel at [channelUrl], or null when the page doesn't name a usable one. */
    suspend fun find(channelUrl: String): String? = withContext(Dispatchers.IO) {
        require(isWebUrl(channelUrl)) { "Adresa musí začínat http:// nebo https://" }
        var current = channelUrl.trim()
        val deadline = System.nanoTime() + MAX_FIND_NANOS
        repeat(5) {
            val connection = (URI(current).toURL().openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", HTTP_USER_AGENT)
                setRequestProperty("Accept", "text/html")
            }
            try {
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location") ?: return@withContext null
                    current = redirectTarget(current, location)
                    return@repeat
                }
                if (code !in 200..299) return@withContext null
                return@withContext connection.inputStream.use { scanForAvatar(it, deadline) }
            } finally {
                connection.disconnect()
            }
        }
        null
    }

    /** Gives up at [deadline] (System.nanoTime): a server sending a byte at a time must not stall the refresh. */
    private fun scanForAvatar(input: InputStream, deadline: Long): String? {
        // ISO-8859-1 maps every byte to one char, so a chunk boundary can't break the (ASCII) tag we look for.
        val page = StringBuilder()
        val buffer = ByteArray(16 * 1024)
        while (page.length < MAX_SCAN_BYTES && System.nanoTime() < deadline) {
            val read = input.read(buffer)
            if (read < 0) break
            val searchFrom = (page.length - TAG_OVERLAP).coerceAtLeast(0)
            page.append(String(buffer, 0, read, Charsets.ISO_8859_1))
            parseChannelAvatar(page.substring(searchFrom))?.let { return it }
        }
        return null
    }

    private companion object {
        const val MAX_SCAN_BYTES = 2 * 1024 * 1024
        const val MAX_FIND_NANOS = 60L * 1_000_000_000
        /** Re-search this much of the previous text, so a tag split across two reads is still found. */
        const val TAG_OVERLAP = 1024
    }
}

private val ogImagePattern = Regex("""<meta\s+property="og:image"\s+content="([^"]+)"""")
private val sizeSuffix = Regex("""=s\d+(-|$)""")
private val avatarHosts = listOf("googleusercontent.com", "ggpht.com")

/**
 * The channel picture named in a YouTube page's `og:image`, asked for at 240 px instead of 900 (enough
 * for a cover in the grid). Only https addresses on YouTube's image hosts pass.
 */
fun parseChannelAvatar(html: String): String? {
    val url = ogImagePattern.find(html)?.groupValues?.get(1)?.replace("&amp;", "&") ?: return null
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val host = uri.host?.lowercase() ?: return null
    if (uri.scheme != "https" || avatarHosts.none { host == it || host.endsWith(".$it") }) return null
    val size = sizeSuffix.find(url) ?: return url
    return url.replaceRange(size.range, "=s240${size.groupValues[1]}")
}
