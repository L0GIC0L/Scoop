package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeptTest {
    private val story = Fixtures.stories.first()
    private fun kept(title: String, text: String, saved: Boolean = false) = Kept(story.copy(url = title, title = title, summary = "", source = "Paper"), saved, text)
    private val all = listOf(
        kept("A walk in the hills", "The caf\u00e9 by the lake is open all year.\nNobody was there in winter."),
        kept("The lake freezes", "It was the coldest night in a long time, and by the morning all of the water from the harbor to the far shore had turned to ice that carries a grown person, as people found out who walked to work along the old road instead of waiting for the ferry, which did not come.", saved = true),
    )

    @Test fun everyWordHasToBeThereAndTitlesComeFirst() {
        assertEquals(listOf("The lake freezes", "A walk in the hills"), all.find("LAKE").map { it.story.title })
        assertEquals(listOf("A walk in the hills"), all.find("lake cafe").map { it.story.title })
        assertEquals(listOf("A walk in the hills", "The lake freezes"), all.find("paper").map { it.story.title })
        assertTrue(all.find("lake desert").isEmpty()); assertTrue(all.find("  ").isEmpty())
    }

    @Test fun whatIsAroundIsCutBetweenWords() {
        assertEquals("Nobody was there in winter.", all.find("nobody").single().around)
        val long = all.find("shore").single().around!!
        assertTrue(long, long.startsWith("\u2026 ") && long.endsWith(" \u2026") && " far shore had " in long)
        assertEquals(null, all.find("freezes").single().around)
    }
}
