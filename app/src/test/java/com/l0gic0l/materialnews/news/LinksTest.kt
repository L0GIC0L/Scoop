package com.l0gic0l.materialnews.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinksTest {
    @Test fun followersAreCutOff() {
        assertEquals("https://a.com/x", Links.clean("https://a.com/x?utm_source=rss&utm_medium=feed&fbclid=1"))
        assertEquals("https://a.com/x?id=3&b=2", Links.clean("https://a.com/x?id=3&utm_source=rss&b=2#here"))
        assertEquals("https://a.com/x", Links.clean("https://a.com/x"))
    }

    @Test fun hosts() {
        assertEquals("bbc.com", Links.host("https://www.BBC.com:443/news?x=1"))
        assertEquals("", Links.host("mailto:a@b.c"))
    }

    @Test fun typed() {
        assertEquals("https://example.com/feed", Links.typed(" example.com/feed "))
        assertNull(Links.typed("two words"))
        assertNull(Links.typed("word"))
        assertNull(Links.typed("javascript://alert.x"))
    }

    @Test fun opmlGoesRound() {
        val s = Source("a", "A & B", "a.com", mapOf(Topic.TOP to "https://a.com/feed?x=1&y=2"))
        assertEquals(listOf("A & B" to "https://a.com/feed?x=1&y=2"), Opml.read(Opml.write(listOf(s))))
    }

    @Test fun theCatalogIsSound() {
        val urls = Catalog.sources.flatMap { it.feeds.values }
        assertEquals(urls.size, urls.toSet().size)
        assertEquals(Catalog.sources.size, Catalog.sources.map { it.id }.toSet().size)
        assertEquals("every section has several usual publishers", emptyList<Topic>(), Topic.entries.filter { t -> Catalog.sources.count { it.usual && t in it.feeds } < 3 })
    }
}
