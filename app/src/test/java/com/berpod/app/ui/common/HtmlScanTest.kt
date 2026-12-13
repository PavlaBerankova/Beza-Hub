package com.berpod.app.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class HtmlScanTest {

    @Test
    fun `dropElements removes blocks with their content and void tags`() {
        assertEquals(
            "a b c",
            dropElements("a <script>x()</script>b <IMG src=\"p.png\"/>c<style>p{}</STYLE >", listOf("script", "style"), listOf("img"))
        )
        // A name that only starts like a dropped one stays.
        assertEquals("<scripted>x</scripted><imgx>", dropElements("<scripted>x</scripted><imgx>", listOf("script"), listOf("img")))
    }

    @Test
    fun `an unclosed block takes the rest of the text`() {
        assertEquals("before ", dropElements("before <script>never closed", listOf("script")))
        assertEquals("before ", dropElements("before <img src=x", emptyList(), listOf("img")))
    }

    @Test
    fun `stripTags removes tags and turns block tags into spaces`() {
        assertEquals("a b c", stripTags("<p>a</p><div class=\"x\">b</div><b>c</b>", listOf("p", "div")).trim().replace(Regex(" +"), " "))
        assertEquals("x", stripTags("<pre>x", listOf("p")))
    }

    @Test
    fun `a lone less-than sign is text`() {
        assertEquals("1 < 2", stripTags("1 < 2"))
        assertEquals("a<<<", stripTags("a<<<"))
    }

    @Test(timeout = 5_000)
    fun `hostile markup is handled in linear time`() {
        val n = 1_000_000
        listOf("<".repeat(n), "<p ".repeat(n / 3), "<script".repeat(n / 7), "<img".repeat(n / 4), "<a><".repeat(n / 4)).forEach { hostile ->
            stripTags(dropElements(hostile, listOf("script", "style", "figure"), listOf("img")), listOf("p", "div"))
        }
    }
}
