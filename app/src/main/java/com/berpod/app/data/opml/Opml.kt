package com.berpod.app.data.opml

import com.berpod.app.data.remote.isWebUrl

/** One subscription in an OPML file: the feed's address and the name the other app gave it. */
data class OpmlFeed(val url: String, val title: String?)

private val outlineTag = Regex("(?is)<outline\\b([^>]*)>")
private val attribute = Regex("(?is)([A-Za-z_:][-A-Za-z0-9_:.]*)\\s*=\\s*(\"([^\"]*)\"|'([^']*)')")
private val entity = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|amp|lt|gt|quot|apos);")

/**
 * The podcasts an OPML export lists (Pocket Casts, Podcast Addict, AntennaPod, Overcast, Castro…).
 * It reads the `<outline xmlUrl="…">` tags with a forgiving scan rather than a strict XML parser: exports from
 * some apps are not well-formed (a bare `&` in a title), and a scan never resolves DTDs or external entities.
 * Folders (outlines without an address) are skipped; addresses that are not http(s) and duplicates are left out.
 */
fun parseOpml(text: String): List<OpmlFeed> =
    outlineTag.findAll(text).mapNotNull { tag ->
        val attrs = attribute.findAll(tag.groupValues[1]).associate { m ->
            m.groupValues[1].lowercase() to decodeEntities(m.groupValues[3].ifEmpty { m.groupValues[4] })
        }
        val url = attrs["xmlurl"]?.trim()?.takeIf { isWebUrl(it) } ?: return@mapNotNull null
        val title = (attrs["text"] ?: attrs["title"])?.trim()?.takeIf { it.isNotEmpty() }
        OpmlFeed(url, title)
    }.distinctBy { it.url }.toList()

/** Whether the text looks like an OPML document at all (so a wrong file gets a clear message). */
fun looksLikeOpml(text: String): Boolean = Regex("(?i)<opml\\b").containsMatchIn(text.take(4096))

/** An OPML 2.0 document listing [feeds], which other podcast apps can import. */
fun writeOpml(title: String, feeds: List<OpmlFeed>): String = buildString {
    append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
    append("<opml version=\"2.0\">\n")
    append("  <head>\n    <title>").append(escapeXml(title)).append("</title>\n  </head>\n")
    append("  <body>\n")
    feeds.forEach { feed ->
        val name = escapeXml(feed.title ?: feed.url)
        append("    <outline type=\"rss\" text=\"").append(name)
            .append("\" title=\"").append(name)
            .append("\" xmlUrl=\"").append(escapeXml(feed.url)).append("\"/>\n")
    }
    append("  </body>\n</opml>\n")
}

private fun decodeEntities(value: String): String = entity.replace(value) { m ->
    when (val name = m.groupValues[1]) {
        "amp" -> "&"
        "lt" -> "<"
        "gt" -> ">"
        "quot" -> "\""
        "apos" -> "'"
        else -> {
            val code = if (name.startsWith("#x")) name.drop(2).toIntOrNull(16) else name.drop(1).toIntOrNull()
            code?.takeIf { Character.isValidCodePoint(it) }?.let { String(Character.toChars(it)) } ?: m.value
        }
    }
}

private fun escapeXml(value: String): String = buildString(value.length) {
    value.forEach { ch ->
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&apos;")
            else -> append(ch)
        }
    }
}
