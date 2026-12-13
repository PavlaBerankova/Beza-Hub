package com.berpod.app.data.remote

import java.net.URI

/** Trimmed http(s) address; "example.cz" gets https://. Null when blank or not an address. */
fun normalizeSourceUrl(raw: String): String? {
    val trimmed = raw.trim().takeIf { it.isNotEmpty() } ?: return null
    val url = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    val host = runCatching { URI(url).host }.getOrNull()
    return url.takeIf { host != null && '.' in host && ' ' !in url }
}

/*
 * The page and the feed are untrusted, and backtracking regexes over them could run for minutes (`<link\b[^>]*>`
 * over "<link<link<link…", or nested lazy groups over "<??><??>…"). Both checks below scan the text linearly.
 */

/** <link> tags live in the page's <head>; nothing further down is searched. */
private const val HEAD_SEARCH_CHARS = 256 * 1024
/** A <link> tag longer than this is not a real one. */
private const val MAX_LINK_TAG_CHARS = 4 * 1024

private val linkStart = Regex("(?i)<link(?=[\\s/>])")
private fun attr(tag: String, name: String): String? =
    Regex("(?i)(?:^|[\\s\"'/])$name\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+))").find(tag)?.let { m ->
        m.groupValues.drop(1).firstOrNull { it.isNotEmpty() }
    }

/** RSS/Atom addresses a web page advertises with <link rel="alternate">, resolved against [pageUrl]. */
fun findFeedLinks(html: String, pageUrl: String): List<String> {
    val head = html.take(HEAD_SEARCH_CHARS)
    val found = mutableListOf<String>()
    var from = 0
    while (true) {
        val start = linkStart.find(head, from)?.range?.first ?: break
        val end = head.indexOf('>', start)
        if (end < 0) break // no tag closes after this point, so no further <link> can be complete
        from = end + 1
        if (end - start > MAX_LINK_TAG_CHARS) continue
        val tag = head.substring(start + "<link".length, end)
        val rel = attr(tag, "rel")?.lowercase() ?: continue
        val type = attr(tag, "type")?.lowercase() ?: continue
        if ("alternate" !in rel.split(' ', '\t', '\n', '\r', '\u000C')) continue
        if (type != "application/rss+xml" && type != "application/atom+xml") continue
        val href = attr(tag, "href") ?: continue
        runCatching { URI(pageUrl).resolve(href.trim()).toString() }.getOrNull()?.let(found::add)
    }
    return found.distinct()
}

private val feedRootNames = listOf("rss", "feed", "rdf:RDF")

/**
 * Whether a downloaded document is itself a feed (rather than a web page). Before the root there may be a BOM,
 * the XML declaration, other processing instructions (rss.com adds <?xml-stylesheet?>) and comments.
 */
fun looksLikeFeed(document: String): Boolean {
    val text = document.take(4096)
    var i = if (text.startsWith('\uFEFF')) 1 else 0
    while (true) {
        while (i < text.length && text[i].isWhitespace()) i++
        i = when {
            text.startsWith("<?", i) -> text.indexOf("?>", i + 2).takeIf { it >= 0 }?.plus(2) ?: return false
            text.startsWith("<!--", i) -> text.indexOf("-->", i + 4).takeIf { it >= 0 }?.plus(3) ?: return false
            else -> break
        }
    }
    if (i >= text.length || text[i] != '<') return false
    return feedRootNames.any { name ->
        val after = i + 1 + name.length
        text.regionMatches(i + 1, name, 0, name.length, ignoreCase = true) &&
            (after >= text.length || !(text[after].isLetterOrDigit() || text[after] == '_' || text[after] == ':' || text[after] == '-'))
    }
}
