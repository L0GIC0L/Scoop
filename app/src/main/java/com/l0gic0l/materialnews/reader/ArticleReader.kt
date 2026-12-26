package com.l0gic0l.materialnews.reader

import com.l0gic0l.materialnews.news.Links
import net.dankito.readability4j.Readability4J
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** Finds the article in a page with Mozilla's Readability, which is behind the reader of Firefox, and takes it apart into blocks. */
object ArticleReader {
    /** Fewer words than this are a teaser, a video or a question about cookies. */
    private const val LEAST = 60

    /** What stands between the paragraphs and does not belong to them. */
    private const val JUNK = "script,style,noscript,form,button,input,iframe,object,embed,svg,nav,aside,[aria-hidden=true],[class*=newsletter],[class*=related-],[class*=promo],[class*=social-share],[id*=google_ads],[class*=ad-slot],[class*=advert]"
    private val NOISE = Regex("^(advertisement|advert|ad|sponsored|read more|read more:.*|related:.*|sign up( for| to).*|subscribe.*newsletter.*|share this.*|follow us.*|click here.*|skip (past|ad|advertisement).*|continue reading.*|story continues below.*|getty images|image source.*|copyright .*)$", RegexOption.IGNORE_CASE)

    fun read(html: String, url: String): Article? {
        val doc = Jsoup.parse(html, url)
        // Pictures that are only fetched when they come into sight have their address elsewhere.
        for (img in doc.select("img")) {
            val real = listOf("data-src", "data-original", "data-lazy-src", "data-url").firstNotNullOfOrNull { img.attr(it).takeIf(String::isNotBlank) }
            val set = listOf(img.attr("srcset"), img.attr("data-srcset"), img.parent()?.takeIf { it.normalName() == "picture" }?.selectFirst("source[srcset]")?.attr("srcset").orEmpty()).firstOrNull { it.isNotBlank() }
            val now = img.attr("src")
            val best = real ?: if (set != null && (now.isBlank() || now.startsWith("data:") || "placeholder" in now)) fromSet(set) else null
            if (best != null) img.attr("src", best)
        }
        val lead = doc.selectFirst("meta[property=og:image]")?.absUrl("content")?.takeIf(Links::isWeb)
        // Finding the text takes the page apart, so this is read first.
        val headings = doc.select("h1").map { it.text().trim() }
        val found = runCatching { Readability4J(url, doc).parse() }.getOrNull() ?: return null
        val body = found.articleContent ?: return null
        body.select(JUNK).remove()
        val blocks = Blocks(url).apply { take(body) }.done()
        // The title of a page often ends with the name of the site; its first heading does not.
        val named = (found.title ?: doc.title()).trim()
        val title = headings.firstOrNull { it.length > 10 && named.startsWith(it, true) } ?: named
        val clean = tidy(blocks, title)
        if (clean.sumOf { b -> b.text.split(' ').size } < LEAST) return null
        val pictured = clean.take(4).any { it.kind == BlockKind.IMAGE }
        val all = if (!pictured && lead != null && clean.none { it.image?.let(::name) == name(lead) }) listOf(Block(BlockKind.IMAGE, image = lead)) + clean else clean
        val byline = found.byline?.replace(Regex("\\s+"), " ")?.trim()?.removePrefix("By ")?.removePrefix("by ")?.takeIf { it.isNotEmpty() && it.length < 100 }
        return Article(title, byline, all)
    }

    private fun name(url: String) = url.substringBefore('?').substringAfterLast('/')

    private fun fromSet(set: String): String? = set.split(Regex(",\\s+")).map { it.trim().split(Regex("\\s+")) }.filter { it[0].isNotBlank() }
        .sortedBy { it.getOrNull(1)?.dropLast(1)?.toFloatOrNull() ?: 0f }.let { all -> all.firstOrNull { (it.getOrNull(1)?.dropLast(1)?.toFloatOrNull() ?: 0f) >= 800 } ?: all.lastOrNull() }?.get(0)

    /** Without repeated pictures and paragraphs, the headline as the first line, and lines about nothing. */
    private fun tidy(blocks: List<Block>, title: String): List<Block> {
        val seen = HashSet<String>()
        val kept = blocks.filterIndexed { i, b ->
            when (b.kind) {
                BlockKind.IMAGE -> seen.add(name(b.image!!))
                BlockKind.RULE -> true
                else -> !NOISE.matches(b.text) && !(i < 4 && b.kind == BlockKind.HEADING && b.text.equals(title, true)) && (b.text.length < 40 || seen.add(b.text))
            }
        }
        // A rule or a heading with nothing after it has lost what it was for.
        return kept.dropLastWhile { it.kind == BlockKind.RULE || it.kind == BlockKind.HEADING }.dropWhile { it.kind == BlockKind.RULE }
    }

    private class Blocks(private val url: String) {
        private val out = ArrayList<Block>()
        private val text = StringBuilder()
        private val marks = ArrayList<Mark>()
        private var kind = BlockKind.TEXT
        private var level = 0
        private var number: Int? = null

        fun done(): List<Block> { flush(); return out }

        private fun flush() {
            val raw = text.toString()
            val start = raw.indexOfFirst { !it.isWhitespace() }
            if (start >= 0) {
                val end = raw.indexOfLast { !it.isWhitespace() } + 1
                val moved = marks.map { it.copy(start = (it.start - start).coerceIn(0, end - start), end = (it.end - start).coerceIn(0, end - start)) }.filter { it.start < it.end }
                out += Block(kind, raw.substring(start, end), moved, level, number)
                number = null
            }
            text.clear()
            marks.clear()
        }

        /** Runs [block] with paragraphs of another kind, and puts them back. */
        private inline fun within(k: BlockKind, l: Int = 0, n: Int? = null, block: () -> Unit) {
            flush()
            val before = Triple(kind, level, number)
            kind = k; level = l; number = n
            block()
            flush()
            kind = before.first; level = before.second; number = before.third
        }

        fun take(e: Element, depth: Int = 0) { for (n in e.childNodes()) node(n, depth) }

        private fun node(n: Node, depth: Int) {
            when (n) {
                is TextNode -> {
                    val t = if (kind == BlockKind.CODE) n.wholeText else n.wholeText.replace(Regex("\\s+"), " ")
                    // No two spaces where one element ends with one and the next begins with one.
                    text.append(if (kind != BlockKind.CODE && (text.isEmpty() || text.last().isWhitespace())) t.trimStart() else t)
                }
                is Element -> element(n, depth)
                else -> {}
            }
        }

        private fun element(e: Element, depth: Int) {
            if (e.attr("style").replace(" ", "").contains("display:none")) return
            when (val tag = e.normalName()) {
                "h1", "h2", "h3", "h4", "h5", "h6" -> within(BlockKind.HEADING, tag[1].digitToInt().coerceAtLeast(2)) { take(e, depth) }
                "blockquote" -> within(BlockKind.QUOTE) { take(e, depth) }
                "pre" -> within(BlockKind.CODE) { take(e, depth) }
                "ul", "ol" -> {
                    var i = e.attr("start").toIntOrNull() ?: 1
                    for (c in e.children()) if (c.normalName() == "li") within(BlockKind.ITEM, depth, if (tag == "ol") i++ else null) { take(c, depth + 1) } else element(c, depth)
                }
                "img" -> image(e)
                "figure" -> {
                    flush()
                    val caption = e.selectFirst("figcaption")
                    caption?.remove()
                    take(e, depth)
                    flush()
                    // The words under a picture stay with it.
                    val words = caption?.text()?.trim().orEmpty()
                    if (words.isNotEmpty()) { if (out.lastOrNull()?.kind == BlockKind.IMAGE) out[out.lastIndex] = out.last().copy(text = words) else out += Block(BlockKind.TEXT, words) }
                }
                "br" -> if (kind == BlockKind.CODE || text.isNotBlank()) text.append('\n')
                "hr" -> { flush(); if (out.isNotEmpty()) out += Block(BlockKind.RULE) }
                "tr" -> { flush(); for ((i, c) in e.children().withIndex()) { if (i > 0) text.append("  ·  "); take(c, depth) }; flush() }
                "b", "strong" -> marked(Style.BOLD, e, depth)
                "i", "em", "cite" -> marked(Style.ITALIC, e, depth)
                "code", "kbd", "samp" -> marked(Style.CODE, e, depth)
                "s", "del", "strike" -> marked(Style.STRIKE, e, depth)
                "sup" -> marked(Style.SUPER, e, depth)
                "sub" -> marked(Style.SUB, e, depth)
                "a" -> e.absUrl("href").takeIf(Links::isWeb).let { to -> if (to != null && to.substringBefore('#') != url.substringBefore('#')) marked(Style.LINK, e, depth, to) else take(e, depth) }
                "span", "small", "font", "time", "abbr", "mark", "u", "q", "label", "big", "bdi", "picture", "ins", "var" -> take(e, depth)
                "source", "track", "video", "audio", "canvas", "template" -> {}
                else -> { flush(); take(e, depth); flush() }
            }
        }

        private fun marked(style: Style, e: Element, depth: Int, link: String? = null) {
            val blocks = out.size
            val from = text.length
            take(e, depth)
            // Around several paragraphs it says nothing about any one of them.
            if (out.size == blocks && text.length > from) marks += Mark(from, text.length, style, link)
        }

        private fun image(e: Element) {
            val at = e.absUrl("src").takeIf(Links::isWeb) ?: return
            val wide = e.attr("width").toFloatOrNull()
            val high = e.attr("height").toFloatOrNull()
            // Signs and pictures that count readers.
            if (wide != null && wide < 80 || high != null && high < 50 || at.substringBefore('?').endsWith(".svg")) return
            flush()
            out += Block(BlockKind.IMAGE, image = at.replaceFirst(Regex("^http://"), "https://"), ratio = if (wide != null && high != null && high > 0) (wide / high).takeIf { it in 0.3f..4f } else null)
        }
    }
}
