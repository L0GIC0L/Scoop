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

    /** The parts of a story in boxes of their own, with ads between them, as on the BBC's pages. */
    @Test fun keepsTheFirstPartOfAPageInParts() {
        fun part(vararg p: String) = "<div class=\"part\"><div><div><div><div>" + p.joinToString("") { "<p>$it</p>" } + "</div></div></div></div></div>"
        val page = "<html><head><title>Crowd crush in the north - Example</title><meta property=\"og:image\" content=\"https://news.example.com/o.jpg\"></head><body><main><article><div><h1>Crowd crush in the north</h1></div><div><p><span>Image caption, </span>The incident took place at the state government house, in the north-east of the country</p></div><div><div>By<b>Ada Writer</b></div><div>Published</div><div><time>1 hour ago</time></div></div>" +
            part("<b>At least 21 people have been killed and several injured in a crowd crush in the north, the police said.</b>", "Hundreds had gathered for food on Friday, a statement said.") + "<div class=\"ad-slot\"><p>Advertisement</p></div>" +
            part((1..4).joinToString(" ") { "Large crowds had also gathered in the capital, at the office of a campaign, after rumours spread, that rice, oil, and flour would be handed out there." }, "The crush there killed at least 19 people, with 16 others injured, and the group denied it had organised a hand-out, while an inquiry, the police said, is under way.", "The president, who was elsewhere, expressed his condolences to the families, and called for better planning, more helpers, and shorter lines.") +
            "<figure><img src=\"/b.jpg\" width=\"800\"></figure>" + part("The town will hold a service on Sunday, and the market stays closed until then, its mayor said in the evening.", "Schools open again on the fourth of January, a week later than planned, so that the halls can be used for help.") +
            "<div><ul><li><a href=\"/a\">Another story that is linked at the end of the page</a></li></ul></div></article></main></body></html>"
        val text = ArticleReader.read(page, "https://news.example.com/x")!!.blocks.map { it.text }
        assertEquals("The incident took place at the state government house, in the north-east of the country", text.first())
        assertTrue("$text", text[1].startsWith("At least 21 people"))
        assertTrue("$text", text.any { it.startsWith("The president") })
        assertTrue("$text", text.last().startsWith("Schools open again"))
        assertTrue("$text", text.none { "Another story" in it || "Ada Writer" in it || it == "Published" })
    }

    /** As on NPR's pages: the headline once more above the text, and a button in the caption. */
    @Test fun saysTheHeadlineOnce() {
        val page = Fixtures.PAGE.replace("<title>Volcano wakes near Grindavik - Example News", "<title>Volcano wakes near Grindavik : EXN").replace("<h1>Volcano wakes near Grindavik</h1>", "<h2>Volcano wakes near\u00a0Grindavik</h2><p>Lava by Ada Writer <b class=\"hide-caption\"><b>hide caption</b></b></p><p>Dec 26, 2026 at 11:27 am ET • 2 min read</p>")
        val text = ArticleReader.read(page, "https://news.example.com/x")!!.blocks.map { it.text }
        assertTrue("$text", text.none { it.startsWith("Volcano wakes") || "hide caption" in it || "min read" in it })
    }

    /** As on NPR's pages: a lot before the headline, which stands inside the story, and the photographer named twice. */
    @Test fun saysTheHeadlineOnceWhateverStandsBeforeIt() {
        val before = listOf("Listen", "Transcript", "Download", "Embed", "Politics").joinToString("") { "<div>$it</div>" }
        val page = Fixtures.PAGE.replace("<h1>Volcano wakes near Grindavik</h1>", "$before<h2>Volcano wakes near Grindavik</h2><p>Lava seen from the harbor road, late on Friday evening, after the ground had shaken. <b>Ada Writer/EX</b></p><p>Ada Writer/EX</p>")
        val text = ArticleReader.read(page, "https://news.example.com/x")!!.blocks.map { it.text }
        assertTrue("$text", text.none { it.startsWith("Volcano wakes") })
        assertEquals("$text", 1, text.count { it.endsWith("Ada Writer/EX") })
    }

    @Test fun shortHeadlinesLoseTheNameOfTheSiteToo() = assertEquals("Newspaper", ArticleReader.read(Fixtures.PAGE.replace("<h1>Volcano wakes near Grindavik</h1>", "<h1>Newspaper</h1>").replace("Volcano wakes near Grindavik - Example News", "Newspaper - Wikipedia"), "https://a.com/x")!!.title)
}
