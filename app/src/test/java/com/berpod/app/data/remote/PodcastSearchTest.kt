package com.berpod.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastSearchTest {

    private fun item(name: String?, feed: String?, artist: String? = "Autor", art: String? = "https://is1.mzstatic.com/a/600x600bb.jpg") =
        buildString {
            append("{\"wrapperType\":\"track\",\"kind\":\"podcast\"")
            name?.let { append(",\"collectionName\":\"$it\"") }
            artist?.let { append(",\"artistName\":\"$it\"") }
            feed?.let { append(",\"feedUrl\":\"$it\"") }
            art?.let { append(",\"artworkUrl600\":\"$it\"") }
            append("}")
        }

    private fun answer(vararg items: String) = "{\"resultCount\":${items.size},\"results\":[${items.joinToString(",")}]}"

    @Test
    fun `reads title, author, cover and feed`() {
        val hits = parseItunesSearch(answer(item("Vinohradská 12", "https:\\/\\/feeds.example.cz\\/vinohradska12.xml", "Český rozhlas")))
        assertEquals(
            listOf(PodcastSearchHit("Vinohradská 12", "Český rozhlas", "https://is1.mzstatic.com/a/600x600bb.jpg", "https://feeds.example.cz/vinohradska12.xml")),
            hits
        )
    }

    @Test
    fun `skips results without a web feed`() {
        val hits = parseItunesSearch(
            answer(
                item("Jen u Apple", null),
                item("Divná adresa", "javascript:alert(1)"),
                item("Soubor", "file:///sdcard/x.xml"),
                item("Dobrý", "https://example.com/feed")
            )
        )
        assertEquals(listOf("Dobrý"), hits.map { it.title })
    }

    @Test
    fun `skips results without a name and drops unsafe covers`() {
        val hits = parseItunesSearch(answer(item(null, "https://a.example/feed"), item("Pořad", "https://b.example/feed", art = "ftp://x/y.jpg")))
        assertEquals(1, hits.size)
        assertNull(hits[0].imageUrl)
    }

    @Test
    fun `the same feed listed twice shows once`() {
        val hits = parseItunesSearch(answer(item("A", "https://x.example/feed"), item("A znovu", "https://x.example/feed")))
        assertEquals(listOf("A"), hits.map { it.title })
    }

    @Test
    fun `long texts are capped and the list is limited`() {
        val long = "x".repeat(FeedLimits.SHORT_TEXT + 500)
        val items = (1..30).map { item(if (it == 1) long else "P$it", "https://f.example/$it") }.toTypedArray()
        val hits = parseItunesSearch(answer(*items))
        assertEquals(PODCAST_SEARCH_LIMIT, hits.size)
        assertTrue(hits[0].title.length <= FeedLimits.SHORT_TEXT)
    }

    @Test
    fun `an answer without results is an empty list`() {
        assertEquals(emptyList<PodcastSearchHit>(), parseItunesSearch("{\"resultCount\":0}"))
    }
}
