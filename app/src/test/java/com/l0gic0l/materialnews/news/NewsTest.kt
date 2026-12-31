package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.FakeWeb
import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.data.Store
import com.l0gic0l.materialnews.data.WebError
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class NewsTest {
    @get:Rule val folder = TemporaryFolder()
    private val web = FakeWeb()
    private var now = Fixtures.NOW
    private fun TestScope.news(): News { val d = StandardTestDispatcher(testScheduler); return News(web, Store(folder.root), CoroutineScope(backgroundScope.coroutineContext + d), d, d) { now } }

    @Test fun fetchesSortsAndKeeps() = runTest {
        val n = news()
        n.refresh()
        assertEquals(Fixtures.stories.size, n.edition.value.all.sumOf { it.stories.size })
        assertNull(n.status.value.problem)
        val asked = web.asked.size
        n.refresh()
        assertEquals("nothing is asked twice within minutes", asked, web.asked.size)
        // The next start has them without a connection.
        web.down = UnknownHostException()
        val again = news()
        advanceTimeBy(1_000)
        assertEquals(Fixtures.stories.size, again.edition.value.all.sumOf { it.stories.size })
        now += 3600
        again.refresh()
        assertEquals("No connection", again.status.value.problem)
        assertEquals("the old ones stay", Fixtures.stories.size, again.edition.value.all.sumOf { it.stories.size })
    }

    @Test fun readingToTheEndCountsOnce() = runTest {
        val n = news()
        val s = Fixtures.stories.first { it.topic == Topic.SCIENCE }
        n.finish(s)
        assertTrue("what was not opened was not read", n.state.value.taste.isEmpty())
        n.open(s)
        val opened = n.state.value.taste.getValue("t:SCIENCE")
        n.finish(s)
        val finished = n.state.value.taste
        assertTrue(finished.getValue("t:SCIENCE") > opened)
        n.finish(s)
        assertEquals(finished, n.state.value.taste)
    }

    @Test fun savedStoriesAreReadWithoutAConnection() = runTest {
        val n = news()
        n.refresh()
        val s = Fixtures.stories.first()
        n.save(s, true)
        advanceTimeBy(1_000)
        web.down = IOException("down")
        assertTrue(n.article(s).blocks.isNotEmpty())
        val other = runCatching { n.article(Fixtures.stories.last()) }
        assertTrue(other.isFailure)
    }

    @Test fun keepsStoriesForOffline() = runTest {
        val n = news()
        n.refresh()
        n.download(3)
        web.down = IOException("down")
        n.edition.value.forYou.take(3).forEach { n.article(it.lead) }
    }

    @Test fun switchingAPublisherOffTakesItsStories() = runTest {
        val n = news()
        n.refresh()
        n.switch(Catalog["npr"]!!, false)
        n.refresh()
        advanceTimeBy(1_000)
        assertTrue(n.edition.value.all.flatMap { it.stories }.none { it.source == "NPR" })
    }

    @Test fun searchesAndFollows() = runTest {
        val n = news()
        n.refresh()
        assertNull(n.search("Iceland volcano"))
        assertTrue(n.about("Iceland volcano").flatMap { it.stories }.any { "elsewhere" in it.url })
        n.follow("  Iceland ")
        n.follow("iceland")
        assertEquals(1, n.state.value.follows.size)
        n.unfollow("ICELAND")
        assertTrue(n.state.value.follows.isEmpty())
    }

    @Test fun followsWithMoreCare() = runTest {
        val n = news()
        for (w in listOf("Iceland", "Climate", "Chess")) n.follow(w)
        assertTrue("nothing from before is new", n.state.value.follows.all { it.seen > 0 })
        n.arrangeFollows(listOf("Chess", "Iceland"))
        assertEquals(listOf("Chess", "Iceland", "Climate"), n.state.value.follows.map { it.words })
        n.ring("Iceland", true)
        assertTrue(n.state.value.prefs.followAlerts)
        assertEquals("the first bell rings alone", listOf("Iceland"), n.state.value.follows.filterNot { it.quiet }.map { it.words })
        n.ring("Chess", true); n.ring("Iceland", false)
        assertEquals(listOf("Chess"), n.state.value.follows.filterNot { it.quiet }.map { it.words })
        n.visit("nothing that is followed")
        assertEquals(3, n.state.value.follows.size)
    }

    @Test fun addsFeedsOnlyWhereThereIsOne() = runTest {
        val n = news()
        assertEquals("bbc", n.addFeed("https://feeds.bbci.co.uk/news/rss.xml").getOrThrow().id)
        assertEquals("That is not an address", News.words(n.addFeed("nothing at all").exceptionOrNull()))
        assertEquals("The page is gone", News.words(n.addFeed("example.com").exceptionOrNull()))
    }

    @Test fun backupsGoRoundAndRubbishDoesNot() = runTest {
        val n = news()
        n.follow("Iceland")
        val b = n.backup()
        n.unfollow("Iceland")
        assertFalse(n.restore("hello"))
        assertTrue(n.restore(b))
        assertEquals("Iceland", n.state.value.follows.single().words)
    }

    @Test fun oneSilentPublisherIsNoProblem() = runTest {
        val n = news()
        n.refresh()
        val own = Source("own:x", "Quiet", "quiet.example.com", mapOf(Topic.TOP to "https://quiet.example.com/feed"), own = true)
        n.update { copy(own = listOf(own), switched = mapOf(own.id to true)) }
        n.refresh()
        assertEquals("https://quiet.example.com/feed", web.asked.last())
        assertNull(n.status.value.problem)
    }

    @Test fun hiddenWordsHideStoriesButNotFromWhoAsks() = runTest {
        val n = news()
        n.refresh()
        fun shown() = n.edition.value.let { e -> (e.all + e.briefing + e.forYou).flatMap { it.stories }.map { it.title } }
        assertFalse("nearly every story has it", n.hide("the"))
        assertTrue(n.hide("  Iceland   volcanoes ")); n.hide("iceland volcanoes")
        assertEquals(listOf("Iceland volcanoes"), n.state.value.hidden)
        n.hide("gifts goalkeeper")
        n.sort()
        assertTrue(shown().none { "volcano" in it.lowercase() })
        assertTrue("all of the words have to be there", shown().any { "gifts" in it }); assertTrue(shown().any { "goalkeeper" in it })
        n.search("Iceland volcano")
        assertTrue(n.about("Iceland volcano").isNotEmpty())
        assertTrue(n.about("Grindavik").flatMap { it.stories }.none { "volcano" in it.title.lowercase() })
        n.unhide("Iceland volcanoes"); n.sort()
        assertTrue(shown().any { "volcano" in it.lowercase() })
    }

    @Test fun aStoryIsLeftSomewhereAndFoundThereAgain() = runTest {
        val n = news()
        val s = Fixtures.stories.first()
        n.leave(s, 5); assertEquals("it was never opened", 0, n.place(s))
        n.open(s); n.leave(s, 5); n.finish(s)
        n.open(Fixtures.stories.last()); n.open(s)
        assertEquals(5, n.place(s))
        assertTrue("opened again it is still read", n.state.value.history.first().finished)
        assertEquals(2, n.state.value.history.size)
    }

    @Test fun errorsInWords() {
        assertEquals("The site answered with error 403", News.words(WebError(403)))
        assertEquals("No connection", News.words(UnknownHostException()))
    }
}
