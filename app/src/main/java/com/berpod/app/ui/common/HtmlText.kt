package com.berpod.app.ui.common

import androidx.compose.ui.graphics.Color
import com.berpod.app.data.remote.isWebUrl
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration

// Images, scripts and styles have no place in plain reading text (images would show as a placeholder glyph).
private val droppedBlocks = listOf("script", "style", "figure", "iframe")
private val droppedTags = listOf("img")

/**
 * Links in feed text may lead anywhere (`intent:`, `tel:`, ...): only web addresses stay tappable. The check runs
 * on the links the HTML parser produced, so no trick in the raw markup (quotes, entities, odd spacing) can hide one.
 * A dropped link keeps its text, without the link styling.
 */
internal fun webLinksOnly(text: AnnotatedString): AnnotatedString {
    val links = text.getLinkAnnotations(0, text.length)
    if (links.all { (it.item as? LinkAnnotation.Url)?.url.let(::isWebUrl) }) return text
    return text.flatMapAnnotations { range ->
        val item = range.item
        if (item is LinkAnnotation && (item !is LinkAnnotation.Url || !isWebUrl(item.url))) emptyList() else listOf(range)
    }
}

/** HTML (or plain text with line breaks) as styled text with tappable links; null when there's no text. */
fun htmlText(raw: String?, linkColor: Color): AnnotatedString? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val html = if (text.contains('<')) dropElements(text, droppedBlocks, droppedTags) else text.replace("\n", "<br>")
    val parsed = AnnotatedString.fromHtml(
        html.trim(),
        linkStyles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
    )
    return webLinksOnly(parsed).takeIf { it.text.isNotBlank() }
}
