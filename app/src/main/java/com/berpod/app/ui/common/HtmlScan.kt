package com.berpod.app.ui.common

/*
 * Feed HTML is untrusted. Regexes like `<[^>]*>` or `<script\b.*?</script>` take quadratic time on input such as
 * "<<<<<<…" with no '>', which froze the app for minutes. These helpers walk the text once instead: when a tag or
 * a block never closes, the rest of the text is handled in one step rather than searched again from every '<'.
 */

/** Whether [html] has, at [at] (just after '<'), the tag name [name] followed by something that ends a name. */
private fun nameAt(html: String, at: Int, name: String): Boolean {
    if (!html.regionMatches(at, name, 0, name.length, ignoreCase = true)) return false
    val after = at + name.length
    return after >= html.length || !html[after].isLetterOrDigit()
}

private fun tagNameAt(html: String, at: Int, names: Collection<String>): String? = names.firstOrNull { nameAt(html, at, it) }

/**
 * [html] without the [blocks] elements and their content (`<script>…</script>`) and without the [voidTags]
 * (`<img …>`). A block or tag that is never closed takes the rest of the text with it.
 */
internal fun dropElements(html: String, blocks: Collection<String>, voidTags: Collection<String> = emptyList()): String {
    val out = StringBuilder(html.length)
    var i = 0
    while (i < html.length) {
        val lt = html.indexOf('<', i)
        if (lt < 0) {
            out.append(html, i, html.length)
            break
        }
        out.append(html, i, lt)
        val block = tagNameAt(html, lt + 1, blocks)
        if (block != null) {
            val close = html.indexOf("</$block", lt + 1, ignoreCase = true)
            if (close < 0) break
            val end = html.indexOf('>', close)
            if (end < 0) break
            i = end + 1
            continue
        }
        if (tagNameAt(html, lt + 1, voidTags) != null) {
            val end = html.indexOf('>', lt)
            if (end < 0) break
            i = end + 1
            continue
        }
        out.append('<')
        i = lt + 1
    }
    return out.toString()
}

/**
 * [html] with every tag removed; the [breaking] tags (block-level ones like `<p>`, also closing) become a space.
 * A '<' with no '>' after it is not a tag, so the rest of the text is kept as it is.
 */
internal fun stripTags(html: String, breaking: Collection<String> = emptyList()): String {
    val out = StringBuilder(html.length)
    var i = 0
    while (i < html.length) {
        val lt = html.indexOf('<', i)
        if (lt < 0) {
            out.append(html, i, html.length)
            break
        }
        out.append(html, i, lt)
        val end = html.indexOf('>', lt)
        if (end < 0) {
            out.append(html, lt, html.length)
            break
        }
        val nameStart = if (lt + 1 < html.length && html[lt + 1] == '/') lt + 2 else lt + 1
        if (tagNameAt(html, nameStart, breaking) != null) out.append(' ')
        i = end + 1
    }
    return out.toString()
}
