package com.berpod.app.ui.common

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WebLinksOnlyTest {

    private fun withLinks(vararg urls: String): AnnotatedString = buildAnnotatedString {
        urls.forEachIndexed { i, url ->
            if (i > 0) append(' ')
            val start = length
            append("link$i")
            addLink(LinkAnnotation.Url(url), start, length)
        }
    }

    private fun AnnotatedString.urls() = getLinkAnnotations(0, length).map { (it.item as LinkAnnotation.Url).url }

    @Test
    fun `web links are kept as they are`() {
        val text = withLinks("https://example.cz/a?x=1&y=2", "http://example.cz")
        assertSame(text, webLinksOnly(text))
    }

    @Test
    fun `links to other schemes are dropped but their text stays`() {
        val text = withLinks(
            "https://ok.cz", "tel:+420123", "intent://x#Intent;end", "javascript:alert(1)", "/relative",
            "sms:123", "market://details?id=x", "content://media/1", "https://bad.cz:99999/"
        )
        val safe = webLinksOnly(text)
        assertEquals(listOf("https://ok.cz"), safe.urls())
        assertEquals(text.text, safe.text)
    }

    @Test
    fun `styles survive when a link is dropped`() {
        val text = buildAnnotatedString {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
            append("bold")
            pop()
            append(' ')
            val start = length
            append("call")
            addLink(LinkAnnotation.Url("tel:1"), start, length)
        }
        val safe = webLinksOnly(text)
        assertEquals(emptyList<String>(), safe.urls())
        assertEquals(text.spanStyles, safe.spanStyles)
    }
}
