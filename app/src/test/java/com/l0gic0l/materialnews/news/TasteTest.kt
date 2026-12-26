package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.data.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TasteTest {
    /** A day on which nearly everything is about politics, and many publishers write about each of it. */
    private val politics = (1..30).flatMap { i ->
        val words = listOf("Senate", "Governor", "Congress", "Mayor", "Court")[i % 5] + " item$i vote$i budget$i"
        (1..4).map { p -> story("us$p", Topic.US, "$words says$p", i, "$i-$p") }
    }
    private val rest = listOf(Topic.TECHNOLOGY, Topic.SCIENCE, Topic.LINUX, Topic.WORLD).flatMap { t -> (1..6).map { i -> story("${t.name.lowercase()}$i", t, "$t${i}a finding${t}$i discovery$i$t", i, "$t$i") } }

    private fun story(source: String, topic: Topic, title: String, hours: Int, id: String) = Story("https://example.com/$id", title, source, source, at = Fixtures.NOW - hours * 3600L, topic = topic)
    private fun picks(s: AppState = AppState()) = News.arrange(s, politics + rest, Fixtures.NOW)
    private fun List<Cluster>.of(topic: Topic) = count { it.lead.topic == topic }

    @Test fun scienceAndTechnologyAreThereOnADayFullOfPolitics() {
        val first = picks().forYou.take(12)
        for (t in listOf(Topic.TECHNOLOGY, Topic.SCIENCE, Topic.LINUX, Topic.WORLD)) assertTrue("$t in ${first.map { it.lead.topic }}", first.of(t) > 0)
        assertTrue(first.of(Topic.US) <= 6)
        assertEquals(setOf(Topic.TECHNOLOGY, Topic.SCIENCE, Topic.LINUX), picks().knowledge.map { it.lead.topic }.toSet())
    }

    @Test fun nothingIsLostOrTwice() {
        val e = picks()
        assertEquals(e.all.size, e.forYou.size)
        assertEquals(e.all.toSet(), e.forYou.toSet())
    }

    @Test fun whatIsReadComesMoreOften() {
        var s = AppState()
        for (story in rest.filter { it.topic == Topic.LINUX }.take(4)) s = s.copy(taste = Taste.learned(Taste.learned(s.taste, story, Taste.OPENED), story, Taste.FINISHED))
        assertTrue(picks(s).forYou.take(12).of(Topic.LINUX) > picks().forYou.take(12).of(Topic.LINUX))
        assertEquals("Linux", Taste.liked(s.taste).first())
    }

    @Test fun whatIsDislikedGoes() {
        var s = AppState()
        for (story in politics.take(4)) s = s.copy(taste = Taste.learned(s.taste, story, -1f))
        assertTrue(picks(s).forYou.take(12).of(Topic.US) < picks().forYou.take(12).of(Topic.US))
    }

    @Test fun oldHabitsFade() {
        val once = Taste.learned(emptyMap(), rest.first(), 1f)
        var taste = once
        repeat(300) { taste = Taste.learned(taste, politics[it % 100], 0.01f) }
        assertTrue(taste.getValue("t:TECHNOLOGY") < once.getValue("t:TECHNOLOGY") * 0.5f)
    }

    @Test fun theBriefingHasNoMoreThanTwoOfASectionWhileThereAreOthers() {
        fun big(topic: Topic, hours: Int) = (1..3).map { p -> story("p$p", topic, "Big${topic.name} matter${topic.name} everywhere${topic.name} says$p", hours, "big-$topic-$p") }
        val b = News.arrange(AppState(), politics + big(Topic.WORLD, 9) + big(Topic.SCIENCE, 12) + big(Topic.BUSINESS, 14), Fixtures.NOW).briefing
        assertEquals(5, b.size)
        assertEquals(2, b.of(Topic.US))
    }
}
