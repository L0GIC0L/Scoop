package com.l0gic0l.materialnews.block

/** What a page asks for, as far as it can be told from the request. */
enum class Kind(val option: String?) {
    SCRIPT("script"), IMAGE("image"), STYLE("stylesheet"), FRAME("subdocument"), DATA("xmlhttprequest"), FONT("font"), MEDIA("media"),
    /** It could be any of them. */
    UNKNOWN(null),
}

/**
 * Filter lists in the syntax of Adblock Plus, such as EasyList: which requests to stop and which parts of a page to
 * hide. Rules with options this does not know are left out, as they could break pages.
 */
class Filters(lines: Sequence<String>) {
    /** Rules without any options for a whole domain; most are of this kind. */
    private val domains = HashSet<String>()
    private val stop = Index()
    private val allow = Index()

    private val hide = ArrayList<String>()
    private val hideOn = HashMap<String, MutableList<String>>()
    /** Sites on which one of the selectors for all pages would hide the wrong thing. */
    private val showOn = HashMap<String, MutableSet<String>>()
    /** Sites that break with the selectors for all pages. */
    private val noGeneric = HashSet<String>()

    var size = 0
        private set

    init { for (line in lines) add(line.trim()) }

    private fun add(line: String) {
        if (line.length < 4 || line[0] == '!' || line[0] == '[') return
        val mark = line.indexOf('#')
        if (mark >= 0) {
            when {
                line.startsWith("##", mark) -> { addHiding(line.substring(0, mark), line.substring(mark + 2)); return }
                line.startsWith("#@#", mark) -> { sites(line.substring(0, mark)).forEach { showOn.getOrPut(it, ::HashSet) += line.substring(mark + 3) }; size++; return }
                line.startsWith("#?#", mark) || line.startsWith("#$#", mark) || line.startsWith("#%#", mark) -> return
            }
        }
        val exception = line.startsWith("@@")
        val body = if (exception) line.substring(2) else line
        if (!exception && body.startsWith("||") && body.endsWith("^")) {
            val host = body.substring(2, body.length - 1)
            if (host.all { it.isLetterOrDigit() || it == '.' || it == '-' }) { domains += host; size++; return }
        }
        val cut = optionsAt(body)
        val options = if (cut < 0) emptyList() else body.substring(cut + 1).split(',')
        val pattern = if (cut < 0) body else body.substring(0, cut)
        if (exception && options.any { it == "generichide" || it == "elemhide" || it == "ghide" || it == "ehide" }) {
            Rule.hostOf(pattern)?.let { noGeneric += it; size++ }
            return
        }
        val rule = Rule.of(pattern, options) ?: return
        (if (exception) allow else stop).add(rule)
        size++
    }

    private fun optionsAt(rule: String): Int {
        val at = rule.lastIndexOf('$')
        return if (at > 0 && at < rule.lastIndex && rule[at + 1].let { it.isLetter() || it == '~' }) at else -1
    }

    private fun addHiding(on: String, selector: String) {
        // Extended selectors and snippets of script are not CSS.
        if (selector.isEmpty() || ":-abp-" in selector || ":has-text" in selector || selector.startsWith("+js") || selector.startsWith("^") || '{' in selector) return
        size++
        if (on.isEmpty()) { hide += selector; return }
        val sites = sites(on)
        if (sites.isEmpty()) hide += selector else sites.forEach { hideOn.getOrPut(it, ::ArrayList) += selector }
        on.split(',').filter { it.startsWith("~") }.forEach { showOn.getOrPut(it.drop(1), ::HashSet) += selector }
    }

    private fun sites(on: String) = on.split(',').filter { it.isNotEmpty() && !it.startsWith("~") && '*' !in it }

    /** Whether a page on [page] may not have [url]. */
    fun blocks(url: String, page: String, kind: Kind = Kind.UNKNOWN): Boolean {
        val address = url.lowercase()
        val host = hostIn(address) ?: return false
        val third = siteOf(host) != siteOf(page)
        // A site's own domain on a list means its ads elsewhere, not itself.
        val listed = third && parents(host).any { it in domains }
        return (listed || stop.finds(address, host, page, third, kind)) && !allow.finds(address, host, page, third, kind)
    }

    /** The selectors of what to hide on every page. */
    val everywhere: List<String> get() = hide

    /** False on sites where [everywhere] does harm. */
    fun hidesEverywhereOn(page: String): Boolean = parents(page).none { it in noGeneric }

    /** The selectors of what to hide on [page] in addition. */
    fun hiddenOn(page: String): List<String> {
        val shown = shownOn(page)
        return parents(page).flatMap { hideOn[it].orEmpty() }.filter { it !in shown }.toList()
    }

    /** The selectors that must not hide anything on [page]. */
    fun shownOn(page: String): Set<String> = parents(page).flatMap { showOn[it].orEmpty() }.toSet()

    private class Index {
        private val byHost = HashMap<String, MutableList<Rule>>()
        private val byWord = HashMap<String, MutableList<Rule>>()
        private val loose = ArrayList<Rule>()

        fun add(rule: Rule) {
            val word = rule.word()
            when {
                rule.host != null -> byHost.getOrPut(rule.host, ::ArrayList) += rule
                word != null -> byWord.getOrPut(word, ::ArrayList) += rule
                else -> loose += rule
            }
        }

        fun finds(url: String, host: String, page: String, third: Boolean, kind: Kind): Boolean {
            fun List<Rule>?.hit() = this != null && any { it.matches(url, host, page, third, kind) }
            return parents(host).any { byHost[it].hit() } || words(url).any { byWord[it].hit() } || loose.hit()
        }
    }

    internal companion object {
        /** The host of an address, in small letters. */
        fun hostIn(url: String): String? {
            val start = url.indexOf("://").takeIf { it > 0 } ?: return null
            var end = start + 3
            while (end < url.length && url[end] !in "/?#") end++
            return url.substring(start + 3, end).substringAfterLast('@').substringBefore(':').lowercase().takeIf { it.isNotEmpty() }
        }

        /** a.b.com, b.com, com. */
        fun parents(host: String): Sequence<String> = generateSequence(host) { h -> h.indexOf('.').takeIf { it >= 0 }?.let { h.substring(it + 1) } }

        private val SECOND = setOf("co", "com", "org", "net", "gov", "ac", "edu", "or", "ne", "go")

        /** What belongs to one owner: bbc.co.uk for news.bbc.co.uk. The public suffix list would be right more often, and much larger. */
        fun siteOf(host: String): String {
            val parts = host.removeSuffix(".").split('.')
            val take = if (parts.size > 2 && parts.last().length == 2 && parts[parts.size - 2] in SECOND) 3 else 2
            return parts.takeLast(take).joinToString(".")
        }

        /** The runs of letters and digits in [text]. */
        fun words(text: String): Sequence<String> = sequence {
            var from = -1
            for (i in 0..text.length) {
                val part = i < text.length && isWord(text[i])
                if (part && from < 0) from = i
                if (!part && from >= 0) { if (i - from >= 3) yield(text.substring(from, i)); from = -1 }
            }
        }

        fun isWord(c: Char) = c in 'a'..'z' || c in '0'..'9' || c == '%'
    }
}

/** One rule for requests. */
internal class Rule private constructor(
    /** The domain it is for when it starts with ||. */
    val host: String?,
    /** What has to follow the host, or be anywhere in the address; * stands for anything and ^ for a separator. */
    private val pattern: String,
    private val atStart: Boolean,
    private val atEnd: Boolean,
    private val third: Boolean?,
    private val kinds: Set<Kind>?,
    private val on: List<String>,
    private val notOn: List<String>,
) {
    fun matches(url: String, urlHost: String, page: String, isThird: Boolean, kind: Kind): Boolean {
        if (third != null && third != isThird) return false
        if (kinds != null && kind != Kind.UNKNOWN && kind !in kinds) return false
        if (on.isNotEmpty() && on.none { within(page, it) }) return false
        if (notOn.any { within(page, it) }) return false
        if (host == null) {
            if (atStart) return fits(url, 0, 0)
            return (0..url.length).any { fits(url, it, 0) }
        }
        val from = url.indexOf("://") + 3
        val end = url.indexOf(urlHost, from).coerceAtLeast(from) + urlHost.length
        return fits(url, end, 0)
    }

    private fun within(page: String, site: String) = page == site || page.endsWith(site) && page[page.length - site.length - 1] == '.'

    /** Whether the pattern from [p] on fits the address from [u] on. */
    private fun fits(url: String, u: Int, p: Int): Boolean {
        var i = u
        var j = p
        while (j < pattern.length) {
            when (val c = pattern[j]) {
                '*' -> {
                    if (j == pattern.lastIndex) return true
                    return (i..url.length).any { fits(url, it, j + 1) }
                }
                '^' -> {
                    // The end of the address counts as a separator too.
                    if (i == url.length) return j == pattern.lastIndex
                    if (!isSeparator(url[i])) return false
                }
                else -> if (i >= url.length || url[i] != c) return false
            }
            i++
            j++
        }
        return !atEnd || i == url.length
    }

    private fun isSeparator(c: Char) = !(c.isLetterOrDigit() || c == '_' || c == '-' || c == '.' || c == '%')

    /** A word that is whole in every address this fits, so that only few rules have to be tried. */
    fun word(): String? {
        var best: String? = null
        var from = -1
        for (i in 0..pattern.length) {
            val part = i < pattern.length && Filters.isWord(pattern[i])
            if (part && from < 0) from = i
            if (!part && from >= 0) {
                val openLeft = from == 0 && !atStart || from > 0 && pattern[from - 1] == '*'
                val openRight = i == pattern.length && !atEnd || i < pattern.length && pattern[i] == '*'
                if (!openLeft && !openRight && i - from >= 3 && i - from > (best?.length ?: 0)) best = pattern.substring(from, i)
                from = -1
            }
        }
        return best
    }

    companion object {
        private val TYPES = Kind.entries.filter { it.option != null }.associateBy { it.option!! }
        /** Kinds that never reach the blocker, or not in a way it could tell. */
        private val OTHERS = setOf("object", "ping", "websocket", "other", "object-subrequest", "document", "popup")
        private val HARMLESS = setOf("important", "match-case", "all")

        /** The domain of a pattern that starts with ||. */
        fun hostOf(pattern: String): String? {
            if (!pattern.startsWith("||")) return null
            val end = pattern.indexOfFirst(2) { !(it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') }
            if (end < pattern.length && pattern[end] == '*') return null
            return pattern.substring(2, end).lowercase().takeIf { '.' in it && !it.endsWith('.') }
        }

        private inline fun String.indexOfFirst(from: Int, test: (Char) -> Boolean): Int { for (i in from until length) if (test(this[i])) return i; return length }

        /** Null for what this cannot do. */
        fun of(text: String, options: List<String>): Rule? {
            // Regular expressions are few and slow.
            if (text.length > 1 && text.startsWith("/") && text.endsWith("/")) return null
            var third: Boolean? = null
            val only = HashSet<Kind>()
            val never = HashSet<Kind>()
            var otherOnly = false
            var on = emptyList<String>()
            var notOn = emptyList<String>()
            for (option in options) {
                val name = option.removePrefix("~").lowercase()
                val not = option.startsWith("~")
                when {
                    name == "third-party" || name == "3p" -> third = !not
                    name.startsWith("domain=") -> name.removePrefix("domain=").split('|').let { d -> on = d.filter { !it.startsWith("~") }; notOn = d.filter { it.startsWith("~") }.map { it.drop(1) } }
                    name in TYPES -> (if (not) never else only) += TYPES.getValue(name)
                    name in OTHERS -> if (!not) otherOnly = true
                    name in HARMLESS -> {}
                    else -> return null
                }
            }
            if (otherOnly && only.isEmpty()) return null
            val kinds = when { only.isNotEmpty() -> only - never; never.isNotEmpty() -> Kind.entries.toSet() - never; else -> null }
            val host = hostOf(text)
            var rest = text.lowercase()
            if (rest.startsWith("||")) {
                // A host with a gap in it is looked for anywhere.
                rest = if (host != null) rest.substring(2 + host.length) else rest.substring(2)
            }
            val start = host == null && rest.startsWith("|")
            if (start) rest = rest.substring(1)
            val end = rest.endsWith("|")
            if (end) rest = rest.dropLast(1)
            if (host == null) rest = rest.trim('*')
            if (host == null && rest.length < 3) return null
            return Rule(host, rest, start, end, third, kinds, on, notOn)
        }
    }
}
