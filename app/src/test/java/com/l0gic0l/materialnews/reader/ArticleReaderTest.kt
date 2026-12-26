package com.l0gic0l.materialnews.reader

import com.l0gic0l.materialnews.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleReaderTest {
    private val a = ArticleReader.read(Fixtures.PAGE, "https://news.example.com/volcano")!!

    @Test fun keepsTheTextAndDropsTheRest() {
        val all = a.blocks.joinToString("\n") { it.text }
        assertTrue(all, "Lava reached the harbor road" in all)
        for (junk in listOf("Advertisement", "Buy now", "Subscribe to our newsletter", "Home", "tracking")) assertTrue("$junk in $all", junk !in all)
        assertEquals("no headline twice", 0, a.blocks.count { it.text.startsWith("Volcano wakes") })
    }

    @Test fun knowsWhatEachPartIs() {
        val kinds = a.blocks.map { it.kind }.toSet()
        assertTrue("$kinds", kinds.containsAll(listOf(BlockKind.TEXT, BlockKind.IMAGE, BlockKind.HEADING, BlockKind.QUOTE, BlockKind.ITEM)))
        val picture = a.blocks.first { it.kind == BlockKind.IMAGE }
        assertEquals("https://news.example.com/img/lava.jpg", picture.image)
        assertEquals("Lava at night", picture.text)
        assertEquals(listOf(1, 2), a.blocks.filter { it.kind == BlockKind.ITEM }.map { it.number })
    }

    @Test fun marksLieWhereTheyBelong() {
        val b = a.blocks.first { b -> b.marks.any { it.style == Style.LINK } }
        val link = b.marks.first { it.style == Style.LINK }
        assertEquals("the weather office", b.text.substring(link.start, link.end))
        assertEquals("https://news.example.com/office", link.link)
        val bold = a.blocks.flatMap { x -> x.marks.filter { it.style == Style.BOLD }.map { x.text.substring(it.start, it.end) } }
        assertTrue("$bold", "four thousand people" in bold)
    }

    @Test fun aTeaserIsNoArticle() = assertNull(ArticleReader.read("<html><body><p>Please enable JavaScript.</p></body></html>", "https://a.com"))
    @Test fun tellsHowLongItTakes() { assertNotNull(a); assertTrue(a.minutes >= 1) }
}
