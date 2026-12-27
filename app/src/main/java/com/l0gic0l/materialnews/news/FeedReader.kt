package com.l0gic0l.materialnews.news

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser

/** What a feed holds. */
class Feed(val title: String, val site: String?, val stories: List<Story>)

/** Reads RSS, RDF and Atom, as they are written and not only as they should be. */
object FeedReader {
    /** Null if [bytes] are no feed. Stories without a date count as published at [now]. */
    fun read(bytes: ByteArray, url: String, now: Long, source: String? = null, sourceId: String? = null, topic: Topic? = null): Feed? {
        val doc = runCatching { Jsoup.parse(bytes.inputStream(), null, url, Parser.xmlParser()) }.getOrNull() ?: return null
        val root = doc.children().firstOrNull { it.normalName().substringAfter(':') in ROOTS } ?: return null
        val channel = root.children().firstOrNull { it.normalName() == "channel" } ?: root
        val title = plain(channel.child("title")?.text().orEmpty()).ifEmpty { Links.host(url) }
        val items = root.getAllElements().filter { it.normalName() == "item" || it.normalName() == "entry" }
        val stories = items.mapNotNull { story(it, now, source ?: title, sourceId, topic) }.distinctBy { it.url }
        return Feed(title, link(channel)?.takeIf(Links::isWeb), stories)
    }

    /** The addresses of the feeds that the page [html] at [url] tells of. */
    fun advertised(html: String, url: String): List<String> =
        Jsoup.parse(html, url).select("link[rel~=(?i)alternate][type~=(?i)(rss|atom|rdf)]").mapNotNull { it.absUrl("href").takeIf(Links::isWeb) }.distinct()

    private val ROOTS = setOf("rss", "feed", "rdf")

    private fun Element.child(name: String): Element? = children().firstOrNull { it.normalName() == name }

    private fun story(item: Element, now: Long, source: String, sourceId: String?, topic: Topic?): Story? {
        val url = link(item)?.let(Links::unwrapped)?.let(Links::clean)?.takeIf(Links::isWeb) ?: return null
        // A search over many publishers names each one's own.
        val named = item.children().firstOrNull { it.normalName() in setOf("source", "news:source") && it.text().isNotBlank() }?.text()?.trim()
        val publisher = if (sourceId == null && item.normalName() == "item" && named != null) named else source
        var title = plain(item.child("title")?.text().orEmpty())
        if (named != null) title = title.removeSuffix(" - $named")
        if (title.isEmpty()) return null
        val body = listOf("content:encoded", "content").firstNotNullOfOrNull { item.child(it)?.wholeText()?.takeIf(String::isNotBlank) }
        val description = listOf("description", "summary", "media:description").firstNotNullOfOrNull { item.child(it)?.wholeText()?.takeIf(String::isNotBlank) } ?: body.orEmpty()
        // Google's descriptions repeat the headline.
        val summary = plain(description).let { if (it.startsWith(title)) "" else it }.let { if (it.length > MOST) it.take(MOST).substringBeforeLast(' ') + "…" else it }
        val time = listOf("pubdate", "published", "dc:date", "updated", "date").firstNotNullOfOrNull { item.child(it)?.text()?.let(::time) }
        val author = item.child("dc:creator")?.text() ?: item.child("author")?.let { it.child("name")?.text() ?: it.text() }
        return Story(
            url, title, publisher, sourceId, summary, image(item, description, body), author?.trim()?.takeIf { it.isNotEmpty() && it.length < 80 && '@' !in it },
            // Some publishers date stories ahead, which would keep them on top for hours.
            minOf(time ?: now, now), topic,
        )
    }

    private fun link(of: Element): String? {
        val links = of.children().filter { it.normalName() == "link" || it.normalName() == "atom:link" }
        val atom = links.firstOrNull { it.attr("href").isNotEmpty() && it.attr("rel").let { r -> r.isEmpty() || r == "alternate" } }
        val plain = links.firstOrNull { it.text().isNotBlank() }
        val guid = of.child("guid")?.text()?.trim()?.takeIf(Links::isWeb)
        return (plain?.text()?.trim() ?: atom?.let { it.absUrl("href").ifEmpty { it.attr("href") } } ?: guid)
    }

    /** The largest picture there is, but none that is only there to count readers, and no stamp of 60 pixels, as CBS has them. */
    private fun image(item: Element, description: String, body: String?): String? {
        val media = item.getAllElements().filter { it.normalName() in setOf("media:content", "media:thumbnail", "enclosure") }
            .filter { e -> e.attr("type").let { it.isEmpty() || it.startsWith("image") } && e.attr("medium").let { it.isEmpty() || it == "image" } && e.attr("url").isNotEmpty() && !e.attr("url").contains(Regex("\\.(mp4|mp3|m3u8)(\\?|$)")) }
            .maxByOrNull { (it.attr("width").toIntOrNull() ?: 0).let { w -> if (w == 0 && it.normalName() == "media:thumbnail") -1 else w } }?.attr("url")
        val named = item.children().firstOrNull { it.normalName() in setOf("news:image", "image", "itunes:image") }?.let { it.attr("href").ifEmpty { it.child("url")?.text() ?: it.text() } }
        val inside = { listOfNotNull(description, body).firstNotNullOfOrNull { html -> if ('<' !in html) null else Jsoup.parse(html).select("img[src]").firstOrNull { it.attr("width").toIntOrNull().let { w -> w == null || w > 60 } }?.attr("src") } }
        val found = listOf(media, named).firstOrNull { !it.isNullOrBlank() } ?: inside()
        return found?.trim()?.let { if (it.startsWith("//")) "https:$it" else it }?.replaceFirst(Regex("^http://"), "https://")?.takeIf { Links.isWeb(it) && "/60x60/" !in it }?.let(::larger)
    }

    /** The BBC gives small pictures and has large ones. */
    private fun larger(url: String): String = if ("ichef.bbci.co.uk" in url) url.replace(Regex("/(standard|news)/(\\d{3})/"), "/$1/800/") else url

    /** The words of a piece of HTML. */
    fun plain(html: String): String {
        val text = if ('<' in html || '&' in html) Jsoup.parse(html).text() else html
        return text.replace('\u00a0', ' ').replace(Regex("\\s+"), " ").trim()
    }

    private val RFC = DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("[EEE, ][EEE ]d MMM yyyy H:mm[:ss]").toFormatter(Locale.US)
    private val ZONES = mapOf("GMT" to 0, "UT" to 0, "UTC" to 0, "Z" to 0, "EST" to -5, "EDT" to -4, "CST" to -6, "CDT" to -5, "MST" to -7, "MDT" to -6, "PST" to -8, "PDT" to -7, "BST" to 1, "CET" to 1, "CEST" to 2)

    /** The time that [text] tells, in seconds, in any of the ways feeds write it. */
    fun time(text: String): Long? {
        val t = text.trim()
        if (t.isEmpty()) return null
        runCatching { return OffsetDateTime.parse(t, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toEpochSecond() }
        runCatching { return Instant.parse(t).epochSecond }
        runCatching { return LocalDateTime.parse(t.replace(' ', 'T')).toEpochSecond(ZoneOffset.UTC) }
        // "Sat, 26 Dec 2026 14:05:00 EST": the zone is read apart, for Java does not know all of them.
        val zone = t.substringAfterLast(' ')
        val offset = when {
            zone.uppercase() in ZONES -> ZoneOffset.ofHours(ZONES.getValue(zone.uppercase()))
            Regex("[+-]\\d{2}:?\\d{2}").matches(zone) -> runCatching { ZoneOffset.of(zone) }.getOrNull()
            else -> null
        }
        val day = (if (offset != null) t.substringBeforeLast(' ') else t).replace("Sept ", "Sep ").replace(Regex("^\\p{L}+,?\\s*"), "")
        return runCatching { LocalDateTime.parse(day, RFC).toEpochSecond(offset ?: ZoneOffset.UTC) }.getOrNull()
            ?: runCatching { ZonedDateTime.parse(t, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond() }.getOrNull()
    }

    private const val MOST = 320
}
