package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.Follow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupingTest {
    private val now = Fixtures.NOW

    @Test fun storiesAboutTheSameThingComeTogether() {
        val clusters = Grouping.group(Fixtures.stories, now)
        val volcano = clusters.first { c -> c.stories.any { "olcano" in it.title } }
        assertEquals(clusters.map { c -> c.stories.map { it.title } }.toString(), setOf("BBC News", "NPR", "The Guardian", "CBS News"), volcano.stories.map { it.source }.toSet())
        assertEquals("nothing is lost", Fixtures.stories.size, clusters.sumOf { it.stories.size })
        assertTrue("others stay apart", clusters.filter { it != volcano }.all { it.sources <= 3 })
    }

    @Test fun wordsLoseTheirEndings() = assertEquals(listOf("volcano", "erupt", "iceland", "city"), Grouping.words("Volcanos erupted in Iceland's cities"))

    @Test fun manyPublishersComeFirst() {
        val top = News.arrange(AppState(), Fixtures.stories, now).topics.getValue(Topic.TOP)
        assertTrue(top.first().sources >= 3)
    }

    @Test fun likedThingsRise() {
        val story = Fixtures.stories.first { it.topic == Topic.SCIENCE }
        fun place(s: AppState) = News.arrange(s, Fixtures.stories, now).forYou.indexOfFirst { c -> c.stories.any { it.url == story.url } }
        val before = place(AppState())
        var taste = emptyMap<String, Float>()
        repeat(3) { taste = Taste.learned(taste, story, 1f) }
        assertTrue(place(AppState(taste = taste)) < before)
        assertTrue(Taste.factor(story, AppState(taste = Taste.learned(emptyMap(), story, -1f))) < 1)
    }

    @Test fun followingKnowsWordsInAnyForm() {
        val s = Fixtures.stories.first { "olcano" in it.title }
        assertTrue(Taste.matches(s, Follow("volcanoes")) || Taste.matches(s, Follow("volcano")))
        assertTrue(!Taste.matches(s, Follow("Pittsburgh Steelers")))
    }

    @Test fun mutedPublishersAreGone() = assertTrue(News.arrange(AppState(muted = setOf("NPR")), Fixtures.stories, now).all.flatMap { it.stories }.none { it.source == "NPR" })

    @Test fun whatIsOnlyALittleAlikeIsLeftToAModel() {
        fun story(id: String, title: String) = Story("https://example.com/$id", title, id, id, at = Fixtures.NOW)
        val more = listOf(story("a", "Volcano near Grindavik closes the Blue Lagoon spa for guests"), story("b", "Chess champion loses to a schoolboy in Oslo"))
        val clusters = Grouping.group(Fixtures.stories + more, Fixtures.NOW)
        fun of(url: String) = clusters.single { c -> c.stories.any { it.url == url } }
        val volcano = of(Fixtures.stories.first().url)
        val spa = of(more[0].url)
        assertTrue("their words are not enough", volcano != spa)
        val pairs = Grouping.doubtful(listOf(volcano, spa, of(more[1].url)), clusters)
        assertEquals(listOf(setOf(volcano, spa)), pairs.map { setOf(it.first, it.second) })
        val joined = Grouping.join(clusters, listOf(volcano.stories.last().url to more[0].url, "https://gone.example.com" to more[1].url), Fixtures.NOW)
        assertEquals(clusters.size - 1, joined.size)
        assertEquals(volcano.sources + 1, joined.single { c -> c.stories.any { it.url == more[0].url } }.sources)
    }
}
