package com.berpod.app.ui.common

import com.berpod.app.data.remote.PodcastSearchHit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddFeedControllerSearchTest {

    private val hit = PodcastSearchHit("Vinohradská 12", "Český rozhlas", null, "https://example.cz/v12.xml")
    private val searched = mutableListOf<String>()
    private val resolved = mutableListOf<String>()

    /** Past the typing pause; the controller runs in backgroundScope, which advanceUntilIdle doesn't wait for. */
    private fun TestScope.settle() {
        advanceTimeBy(1_000)
        runCurrent()
    }

    private fun TestScope.controller(withSearch: Boolean = true) = AddFeedController<String>(
        scope = backgroundScope,
        resolve = { url -> resolved += url; Result.success(url) },
        add = { _, _ -> Result.success(Unit) },
        observeTags = { flowOf(emptyList()) },
        createTagNamed = { Result.success(1L) },
        onAdded = {},
        search = if (withSearch) { term -> searched += term; Result.success(listOf(hit)) } else null
    ).also { it.open() }

    @Test
    fun `a name is searched and the hits are shown`() = runTest {
        val c = controller()
        c.onUrlChange("vinohradská")
        settle()
        assertEquals(listOf("vinohradská"), searched)
        assertEquals(FeedSearch.Results(listOf(hit)), c.state.value?.search)
        assertEquals(emptyList<String>(), resolved)
    }

    @Test
    fun `an address is looked up, not searched`() = runTest {
        val c = controller()
        c.onUrlChange("https://example.cz/feed.xml")
        settle()
        assertEquals(emptyList<String>(), searched)
        assertEquals(FeedSearch.Idle, c.state.value?.search)
        assertEquals(FeedLookup.Found("https://example.cz/feed.xml"), c.state.value?.lookup)
    }

    @Test
    fun `typing on searches only once for the last text`() = runTest {
        val c = controller()
        c.onUrlChange("vi")
        c.onUrlChange("vino")
        c.onUrlChange("vinohradská")
        settle()
        assertEquals(listOf("vinohradská"), searched)
    }

    @Test
    fun `a single letter is not searched`() = runTest {
        val c = controller()
        c.onUrlChange("v")
        settle()
        assertEquals(emptyList<String>(), searched)
        assertEquals(FeedSearch.Idle, c.state.value?.search)
    }

    @Test
    fun `picking a hit looks up its feed`() = runTest {
        val c = controller()
        c.onUrlChange("vinohradská")
        settle()
        c.pick(hit)
        settle()
        assertEquals(listOf(hit.feedUrl), resolved)
        assertEquals(FeedLookup.Found(hit.feedUrl), c.state.value?.lookup)
        assertEquals(FeedSearch.Idle, c.state.value?.search)
    }

    @Test
    fun `without a search a name does nothing`() = runTest {
        val c = controller(withSearch = false)
        c.onUrlChange("vinohradská")
        settle()
        assertEquals(FeedSearch.Idle, c.state.value?.search)
        assertEquals(FeedLookup.Idle, c.state.value?.lookup)
    }
}
