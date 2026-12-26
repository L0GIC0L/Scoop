package com.l0gic0l.materialnews.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeedReaderTest {
    private val now = 1_798_300_000L
    private fun read(text: String, name: String? = "BBC News", id: String? = "bbc") = FeedReader.read(text.trimIndent().toByteArray(), "https://feeds.example.com/rss.xml", now, name, id, Topic.WORLD)

    @Test fun readsRss() {
        val f = read("""
            <?xml version="1.0" encoding="UTF-8"?>
            <rss xmlns:media="http://search.yahoo.com/mrss/" xmlns:dc="http://purl.org/dc/elements/1.1/" version="2.0"><channel>
              <title><![CDATA[BBC News]]></title><link>https://www.bbc.co.uk/news</link>
              <item><title><![CDATA[Volcano wakes &amp; town leaves]]></title><description><![CDATA[<p>Lava&nbsp;flows <b>again</b>.</p>]]></description>
                <link>https://www.bbc.com/news/articles/abc?at_medium=RSS&at_campaign=rss&id=7#top</link><pubDate>Sat, 26 Dec 2026 14:05:00 GMT</pubDate><dc:creator>Ada Writer</dc:creator>
                <media:thumbnail width="240" height="135" url="https://ichef.bbci.co.uk/ace/standard/240/cpsprodpb/1.jpg"/></item>
              <item><title>No link, no story</title></item>
            </channel></rss>""")!!
        assertEquals("BBC News", f.title)
        val s = f.stories.single()
        assertEquals("https://www.bbc.com/news/articles/abc?id=7", s.url)
        assertEquals("Volcano wakes & town leaves", s.title)
        assertEquals("Lava flows again.", s.summary)
        assertEquals("https://ichef.bbci.co.uk/ace/standard/800/cpsprodpb/1.jpg", s.image)
        assertEquals("Ada Writer", s.author)
        assertEquals(1_798_293_900L, s.at)
        assertEquals("bbc", s.sourceId)
    }

    @Test fun readsAtomWithAPictureInItsText() {
        val f = read("""
            <feed xmlns="http://www.w3.org/2005/Atom"><title>The Verge</title><link rel="self" href="https://x.com/self"/><link rel="alternate" href="https://www.theverge.com"/>
              <entry><title type="html">A &lt;em&gt;new&lt;/em&gt; phone</title><link rel="alternate" type="text/html" href="https://www.theverge.com/1"/><published>2026-12-26T09:00:00-05:00</published>
              <author><name>Sam</name></author><content type="html">&lt;img src="https://i.com/a.jpg?w=100&amp;amp;h=2" width="900"&gt;&lt;p&gt;Text&lt;/p&gt;</content></entry></feed>""", null, null)!!
        val s = f.stories.single()
        assertEquals("A new phone", s.title)
        assertEquals("https://i.com/a.jpg?w=100&h=2", s.image)
        assertEquals("The Verge", s.source)
        assertEquals("Sam", s.author)
        assertEquals("https://www.theverge.com", f.site)
    }

    @Test fun readsRdf() {
        val f = read("""
            <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#" xmlns="http://purl.org/rss/1.0/" xmlns:dc="http://purl.org/dc/elements/1.1/"><channel rdf:about="x"><title>DW</title><link>https://dw.com</link></channel>
              <item rdf:about="1"><title>One</title><link>https://www.dw.com/en/one/a-1?maca=en-rss</link><dc:date>2026-12-26T10:00:00Z</dc:date></item></rdf:RDF>""")!!
        assertEquals("https://www.dw.com/en/one/a-1", f.stories.single().url)
    }

    @Test fun findsThePublisherAndTheAddressInASearch() {
        val f = read("""
            <rss xmlns:News="https://www.bing.com/news/search" version="2.0"><channel><title>solar - BingNews</title>
              <item><title>Solar grows</title><link>http://www.bing.com/news/apiclick.aspx?ref=FexRss&amp;aid=&amp;tid=1&amp;url=https%3a%2f%2fwww.reuters.com%2fsolar%3fa%3d1&amp;c=2</link><pubDate>Sat, 26 Dec 2026 11:00:00 GMT</pubDate><News:Source>Reuters</News:Source><News:Image>http://www.bing.com/th?id=1&amp;pid=News</News:Image></item>
              <item><title>Wind grows too - AP News</title><link>https://news.google.com/rss/articles/CBM</link><source url="https://apnews.com">AP News</source></item>
            </channel></rss>""", null, null)!!
        assertEquals(listOf("https://www.reuters.com/solar?a=1", "https://news.google.com/rss/articles/CBM"), f.stories.map { it.url })
        assertEquals(listOf("Reuters", "AP News"), f.stories.map { it.source })
        assertEquals("Wind grows too", f.stories[1].title)
        assertEquals("https://www.bing.com/th?id=1&pid=News", f.stories[0].image)
    }

    @Test fun stampsAreNoPictures() = assertNull(read("""<rss><channel><title>CBS</title><item><title>a</title><link>https://a.com/1</link><image>https://assets1.cbsnewsstatic.com/hub/i/r/2026/12/26/a/thumbnail/60x60/b/c.jpg</image></item></channel></rss>""")!!.stories.single().image)

    @Test fun aPageIsNoFeedButCanTellOfOne() {
        val html = """<html><head><link rel="alternate" type="application/rss+xml" href="/feed/"></head><body>Hi</body></html>"""
        assertNull(read(html))
        assertEquals(listOf("https://a.com/feed/"), FeedReader.advertised(html, "https://a.com/x"))
    }

    @Test fun knowsTimesInAllTheirForms() {
        val at = 1_798_293_900L
        for (t in listOf("Sat, 26 Dec 2026 14:05:00 GMT", "Sat, 26 Dec 2026 09:05:00 EST", "Sat, 26 Dec 2026 09:05:00 -0500", "26 Dec 2026 14:05 +0000", "2026-12-26T14:05:00Z", "2026-12-26T14:05:00.000Z", "2026-12-26T09:05:00-05:00", "2026-12-26 14:05:00")) assertEquals(t, at, FeedReader.time(t))
        assertNull(FeedReader.time("yesterday"))
    }

    @Test fun nothingComesFromTheFuture() = assertEquals(now, read("""<rss><channel><title>x</title><item><title>a</title><link>https://a.com/1</link><pubDate>Sat, 26 Dec 2037 14:05:00 GMT</pubDate></item></channel></rss>""")!!.stories.single().at)
}
