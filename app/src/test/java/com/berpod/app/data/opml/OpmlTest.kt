package com.berpod.app.data.opml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpmlTest {

    @Test
    fun `reads the feeds of a typical export, folders included`() {
        val opml = """
            <?xml version="1.0" encoding="utf-8"?>
            <opml version="1.0">
              <head><title>Pocket Casts Feeds</title></head>
              <body>
                <outline text="feeds">
                  <outline type="rss" text="Studio N" xmlUrl="https://feeds.example.cz/studio-n.xml" />
                  <outline type="rss" title="Vinohradská 12" xmlUrl="https://example.cz/v12?format=rss&amp;lang=cs"/>
                </outline>
              </body>
            </opml>
        """.trimIndent()
        assertEquals(
            listOf(
                OpmlFeed("https://feeds.example.cz/studio-n.xml", "Studio N"),
                OpmlFeed("https://example.cz/v12?format=rss&lang=cs", "Vinohradská 12")
            ),
            parseOpml(opml)
        )
    }

    @Test
    fun `attribute names are matched regardless of case and quotes`() {
        val opml = "<opml><body><outline TEXT='A' XMLURL='https://a.example/feed'></outline></body></opml>"
        assertEquals(listOf(OpmlFeed("https://a.example/feed", "A")), parseOpml(opml))
    }

    @Test
    fun `a broken file still yields what it can`() {
        // A bare & makes the document invalid XML; the scan reads on.
        val opml = "<opml><body><outline text=\"Q & A\" xmlUrl=\"https://q.example/rss\"/><outline text=\"B\" xmlUrl=\"https://b.example/rss\"/>"
        assertEquals(listOf("https://q.example/rss", "https://b.example/rss"), parseOpml(opml).map { it.url })
    }

    @Test
    fun `duplicates, non web addresses and outlines without address are left out`() {
        val opml = """
            <opml><body>
              <outline text="A" xmlUrl="https://a.example/rss"/>
              <outline text="A again" xmlUrl="https://a.example/rss"/>
              <outline text="Local" xmlUrl="file:///sdcard/feed.xml"/>
              <outline text="Folder"/>
            </body></opml>
        """.trimIndent()
        assertEquals(listOf(OpmlFeed("https://a.example/rss", "A")), parseOpml(opml))
    }

    @Test
    fun `numeric entities are decoded`() {
        val opml = "<opml><body><outline text=\"Kafe &#x26; &#269;aj\" xmlUrl=\"https://k.example/rss\"/></body></opml>"
        assertEquals("Kafe & čaj", parseOpml(opml).single().title)
    }

    @Test
    fun `an export reads back the same`() {
        val feeds = listOf(
            OpmlFeed("https://a.example/rss?x=1&y=2", "Rádio <Wave> & \"spol\""),
            OpmlFeed("https://b.example/feed", null)
        )
        val written = writeOpml("BEZA Hub", feeds)
        assertTrue(looksLikeOpml(written))
        assertEquals(listOf(feeds[0], OpmlFeed("https://b.example/feed", "https://b.example/feed")), parseOpml(written))
    }

    @Test
    fun `other files are not taken for opml`() {
        assertFalse(looksLikeOpml("<rss><channel/></rss>"))
        assertFalse(looksLikeOpml("just some text"))
    }
}
