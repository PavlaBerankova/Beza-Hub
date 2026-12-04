package com.berpod.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YoutubeChannelFetcherTest {

    @Test
    fun `a bare handle is turned into a youtube channel address`() {
        assertEquals("https://www.youtube.com/@kosmoscz", normalizeChannelUrl("@kosmoscz"))
        assertEquals("https://www.youtube.com/@kosmoscz", normalizeChannelUrl("  @kosmoscz  "))
    }

    @Test
    fun `an address that already names a host is left to the normal source normaliser`() {
        assertEquals("https://youtube.com/channel/UC123", normalizeChannelUrl("youtube.com/channel/UC123"))
        assertEquals("https://example.com/feeds/videos.xml?channel_id=UC1", normalizeChannelUrl("https://example.com/feeds/videos.xml?channel_id=UC1"))
        assertNull(normalizeChannelUrl("   "))
        assertNull(normalizeChannelUrl("@"))
    }

    @Test
    fun `the channel picture comes from og image, asked for at 240 px`() {
        val html = """<head><meta property="og:title" content="X"><meta property="og:image" content="https://yt3.googleusercontent.com/abc=s900-c-k-c0x00ffffff-no-rj"></head>"""
        assertEquals("https://yt3.googleusercontent.com/abc=s240-c-k-c0x00ffffff-no-rj", parseChannelAvatar(html))
    }

    @Test
    fun `a picture without a size suffix is kept as it is`() {
        val html = """<meta property="og:image" content="https://yt3.ggpht.com/abc">"""
        assertEquals("https://yt3.ggpht.com/abc", parseChannelAvatar(html))
    }

    @Test
    fun `only https pictures on YouTube image hosts pass`() {
        assertNull(parseChannelAvatar("""<meta property="og:image" content="http://yt3.googleusercontent.com/abc=s900">"""))
        assertNull(parseChannelAvatar("""<meta property="og:image" content="https://evil.example/abc=s900">"""))
        assertNull(parseChannelAvatar("""<meta property="og:image" content="https://googleusercontent.com.evil.example/a">"""))
        assertNull(parseChannelAvatar("<html>no picture here</html>"))
    }
}
