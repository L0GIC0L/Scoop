package com.l0gic0l.materialnews.work

import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.brief.Digest
import com.l0gic0l.materialnews.brief.Told
import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.Follow
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.News
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticesTest {
    private val now: ZonedDateTime = Instant.ofEpochSecond(Fixtures.NOW).atZone(ZoneOffset.UTC)
    private val edition = News.arrange(AppState(), Fixtures.stories, Fixtures.NOW)
    private fun due(p: UiPrefs, sent: Sent = Sent(), at: ZonedDateTime = now, follows: List<Follow> = emptyList()) = Notices.due(AppState(p, follows = follows), edition, emptyMap(), sent, at)

    @Test fun nothingUnlessAsked() = assertTrue(due(UiPrefs(), follows = listOf(Follow("volcano"))).notices.isEmpty())

    @Test fun oneBriefingADay() {
        val p = UiPrefs(briefing = true, briefingAt = 14 * 60)
        val first = due(p)
        assertEquals(3, first.notices.single().lines.size)
        assertTrue(due(p, first.sent).notices.isEmpty())
        assertEquals(1, due(p, first.sent, now.plusDays(1)).notices.size)
        assertTrue("not before its time", due(p.copy(briefingAt = 16 * 60)).notices.isEmpty())
        assertTrue("not hours late", due(p.copy(briefingAt = 8 * 60)).notices.isEmpty())
    }

    @Test fun followedStoriesOnceAndNotAtNight() {
        val p = UiPrefs(followAlerts = true)
        val f = listOf(Follow("volcano"))
        val first = due(p, follows = f)
        assertEquals("volcano", first.notices.single().title)
        assertTrue("one without a bell", due(p, follows = listOf(Follow("volcano", quiet = true))).notices.isEmpty())
        assertTrue(due(p, first.sent, follows = f).notices.isEmpty())
        assertTrue(due(p, at = now.withHour(23), follows = f).notices.isEmpty())
    }

    @Test fun quietHoursGoRoundMidnight() {
        val p = UiPrefs(quietFrom = 22 * 60, quietTo = 7 * 60)
        assertEquals(listOf(true, true, false, false), listOf(23, 3, 7, 12).map { Notices.quiet(p, it * 60) })
    }

    @Test fun theBriefingTellsWhatWasWritten() {
        assertEquals(null, Notices.briefing(edition)!!.whole)
        val first = edition.briefing.first()
        val digest = Digest(told = listOf(Told(listOf(first.stories.last().url), "Lava reached the U.S. base. It will slow down.", Fixtures.NOW)))
        val lines = Notices.briefing(edition, digest)!!.whole!!.lines()
        assertEquals("• Lava reached the U.S. base.", lines[0])
        assertEquals("• ${edition.briefing[1].lead.title}", lines[1])
    }
}
