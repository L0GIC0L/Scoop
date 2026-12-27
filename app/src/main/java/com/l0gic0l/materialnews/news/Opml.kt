package com.l0gic0l.materialnews.news

import org.jsoup.Jsoup
import org.jsoup.parser.Parser

/** The list of feeds that other readers understand. */
object Opml {
    /** Names and addresses. */
    fun read(text: String): List<Pair<String, String>> = Jsoup.parse(text, "", Parser.xmlParser()).getAllElements().filter { it.normalName() == "outline" }
        .mapNotNull { e ->
            fun value(name: String) = e.attributes().firstOrNull { it.key.equals(name, true) }?.value?.trim().orEmpty()
            value("xmlUrl").takeIf(Links::isWeb)?.let { url -> value("title").ifEmpty { value("text") }.ifEmpty { Links.host(url) } to url }
        }.distinctBy { it.second }

    fun write(sources: List<Source>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<opml version=\"2.0\">\n  <head><title>Material News</title></head>\n  <body>\n")
        for (s in sources) for ((topic, url) in s.feeds) {
            val name = escape(if (s.feeds.size == 1) s.name else "${s.name}, ${topic.label}")
            append("    <outline type=\"rss\" text=\"$name\" title=\"$name\" xmlUrl=\"${escape(url)}\" htmlUrl=\"https://${escape(s.site)}\"/>\n")
        }
        append("  </body>\n</opml>\n")
    }

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
