package com.l0gic0l.materialnews.brief

import com.l0gic0l.materialnews.FakePen
import com.l0gic0l.materialnews.FakeWeb
import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.data.Store
import com.l0gic0l.materialnews.news.News
import java.io.IOException
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class BrieferTest {
    @get:Rule val folder = TemporaryFolder()
    private val web = FakeWeb()
    private val pen = FakePen()
    private var now = Fixtures.NOW
    private lateinit var news: News

    private fun TestScope.briefer(): Briefer {
        val d = StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(backgroundScope.coroutineContext + d)
        val store = Store(folder.root)
        news = News(web, store, scope, d, d) { now }
        return Briefer(news, pen, store, scope, d, ZoneOffset.UTC) { now }
    }

    @Test fun writesOnceADayAndRemembers() = runTest {
        val b = briefer()
        news.refresh()
        b.daily()
        val top = news.edition.value.briefing
        assertTrue(b.digest.value.about(top.first())!!.text.startsWith("More than four thousand people left Grindavik"))
        assertEquals("the model leaves the memory", 1, pen.rests)
        val asked = pen.asked.size
        b.daily()
        assertEquals(asked, pen.asked.size)
        val again = briefer()
        again.daily()
        assertEquals("the next start knows it", asked, pen.asked.size)
        assertEquals("Gemma 4 E2B", again.digest.value.by)
        now += 24 * 3600
        again.daily()
        assertEquals("nothing is new", asked, pen.asked.size)
    }

    @Test fun theModelReadsAnArticleAndAllHeadlines() = runTest {
        val b = briefer()
        news.refresh()
        b.write()
        val p = pen.asked.first { it.startsWith("Report by") && "Grindavik" in it }
        for (words in listOf("Report by BBC News", "Report by NPR", "about three kilometers long")) assertTrue(words, words in p)
        assertFalse("Advertisement" in p)
    }

    @Test fun nothingWithoutAModelOrWhenSwitchedOff() = runTest {
        val b = briefer()
        news.refresh()
        news.prefs { copy(written = false) }
        b.daily()
        news.prefs { copy(written = true) }
        pen.state = There.NO_APP
        b.daily()
        assertTrue(pen.asked.isEmpty())
        assertEquals("Tritomite is not installed", b.write())
        pen.state = There.READY
        b.daily()
        assertTrue("the model came the same day", pen.asked.isNotEmpty())
    }

    @Test fun aFailureIsNotTriedAgainAtOnceAndLosesNothing() = runTest {
        val b = briefer()
        news.refresh()
        var left = 1
        pen.answer = { p -> if ("Are A and B" in p) "NO" else if (left-- > 0) FakePen.said(p) else throw IOException("gone") }
        assertEquals("gone", b.write())
        assertFalse(b.writing.value)
        assertEquals(1, b.digest.value.told.size)
        val asked = pen.asked.size
        b.daily()
        assertEquals(asked, pen.asked.size)
        now += 4 * 3600
        left = 100
        b.daily()
        assertNull(news.edition.value.briefing.firstOrNull { b.digest.value.wants(it, now) })
    }

    @Test fun keepsTheBriefingsOfTheLastDays() = runTest {
        val b = briefer()
        news.refresh(); b.daily(); testScheduler.runCurrent()
        val first = b.days.value.single()
        assertEquals(news.edition.value.briefing.map { it.lead }, first.notes.map { it.story })
        assertTrue(first.notes.first().text.startsWith("More than four thousand people left Grindavik"))
        now += 24 * 3600
        val again = briefer()
        testScheduler.runCurrent(); news.sort(); testScheduler.runCurrent()
        assertEquals("old stories are not today's", listOf(first), again.days.value)
        news.refresh(); testScheduler.runCurrent()
        assertEquals(listOf(first.day + 1, first.day), again.days.value.map { it.day })
        now += 7 * 24 * 3600
        news.refresh(); testScheduler.runCurrent()
        assertTrue("a week is enough", again.days.value.none { it.day == first.day })
    }

    @Test fun writesOnceAWeekAboutWhatIsFollowed() = runTest {
        val b = briefer()
        news.refresh()
        news.follow("Iceland volcano"); news.follow("Something nobody writes about")
        b.weekly()
        val week = b.digest.value.week("iceland Volcano")!!
        assertEquals("one event is told once", 1, week.notes.size)
        assertTrue(week.notes.first().text.startsWith("More than four thousand people left Grindavik"))
        assertTrue(b.digest.value.week("Something nobody writes about")!!.notes.isEmpty())
        assertTrue("nobody waits for it", pen.waits.none { it })
        val asked = pen.asked.size
        now += 3 * 24 * 3600
        b.weekly()
        assertEquals("the week is not over", asked, pen.asked.size)
        news.flush()
        val again = briefer(); again.weekly()
        assertEquals("the next start knows it", week, again.digest.value.week("Iceland volcano"))
        news.unfollow("Iceland volcano"); now += 2 * 24 * 3600
        again.weekly()
        assertNull("it goes with the topic", again.digest.value.week("Iceland volcano"))
    }

    @Test fun noWeekWithoutAModelOrWhenSwitchedOff() = runTest {
        val b = briefer()
        news.refresh(); news.follow("Iceland volcano")
        news.prefs { copy(written = false) }; b.weekly()
        news.prefs { copy(written = true) }; pen.state = There.NO_MODEL; b.weekly()
        assertTrue(pen.asked.isEmpty()); assertTrue(b.digest.value.weeks.isEmpty())
        pen.state = There.READY; pen.answer = { throw IOException("gone") }; b.weekly()
        assertTrue(b.digest.value.weeks.isEmpty())
        val asked = pen.asked.size; b.weekly(); assertEquals("not again at once", asked, pen.asked.size)
    }

    /** A headline alone would make the model fill in the rest by itself. */
    @Test fun withoutTextNothingIsWritten() = runTest {
        web.pages = { throw IOException("down") }
        val b = briefer()
        news.refresh()
        b.write()
        val top = news.edition.value.briefing
        val thin = top.filter { c -> c.stories.sumOf { it.summary.length } < 120 }
        assertTrue(thin.isNotEmpty())
        for (c in thin) { assertNull(b.digest.value.about(c)); assertFalse("it is not asked again and again", b.digest.value.wants(c, now)) }
    }

    @Test fun storiesThatTheModelFindsTheSameBecomeOne() = runTest {
        val b = briefer()
        news.refresh()
        val apart = news.edition.value.all.size
        pen.answer = { p -> if ("Are A and B" in p) "YES" else FakePen.said(p) }
        b.write()
        val judged = b.digest.value.judged
        assertTrue("some are a little alike", judged.isNotEmpty())
        assertTrue(news.edition.value.all.size < apart)
        val again = briefer()
        news.refresh()
        assertEquals("it stays so after a start", b.digest.value.judged, again.digest.value.judged)
    }
}
