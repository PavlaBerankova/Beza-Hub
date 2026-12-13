package com.berpod.app.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class PlainDescriptionTest {

    @Test
    fun `tags are removed and paragraphs become spaces`() {
        assertEquals("První odstavec. Druhý odstavec.", plainDescription("<p>První odstavec.</p><p>Druhý odstavec.</p>"))
    }

    @Test
    fun `line breaks and runs of white space collapse to one space`() {
        assertEquals("a b c", plainDescription("a\n\n  b<br/>c"))
    }

    @Test
    fun `entities are decoded`() {
        assertEquals("Tom & Jerry „říkají“ ‘ok’", plainDescription("Tom &amp; Jerry &#8222;říkají&#8220; &#x2018;ok&#x2019;"))
        assertEquals("a b", plainDescription("a&nbsp;b"))
    }

    @Test
    fun `scripts and styles disappear with their content`() {
        assertEquals("text", plainDescription("<style>p{color:red}</style>text<script>alert(1)</script>"))
    }

    @Test
    fun `links keep their text`() {
        assertEquals("Více na webu", plainDescription("Více na <a href=\"https://x.cz\">webu</a>"))
    }

    @Test
    fun `nothing to show gives an empty string`() {
        assertEquals("", plainDescription(null))
        assertEquals("", plainDescription("   "))
        assertEquals("", plainDescription("<p> </p>"))
    }

    @Test(timeout = 5_000)
    fun `hostile descriptions don't hang the list`() {
        listOf("<".repeat(1_000_000), "<p ".repeat(300_000), "<script".repeat(150_000)).forEach { plainDescription(it) }
    }

    @Test
    fun `only the opening of a long description is read`() {
        val long = "slovo ".repeat(10_000)
        assert(plainDescription(long).length <= 8_000)
    }
}
