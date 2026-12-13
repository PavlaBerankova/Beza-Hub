package com.berpod.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class FeedLimitsTest {

    @Test
    fun `short texts are left alone, long ones cut`() {
        val short = "abc"
        assertSame(short, short.capped(10))
        assertEquals("abcde", "abcdefgh".capped(5))
        assertNull(null.cappedOrNull(5))
    }

    @Test
    fun `a cut never splits an emoji in half`() {
        val text = "ab😀cd" // a, b, 😀 (two chars), c, d
        assertEquals("ab", text.capped(3))
        assertEquals("ab😀", text.capped(4))
    }
}
