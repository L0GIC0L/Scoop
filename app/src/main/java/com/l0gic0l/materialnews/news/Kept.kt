package com.l0gic0l.materialnews.news

import java.text.Normalizer

/** A story that was saved or read, with its [text] as far as the phone has it. */
class Kept(val story: Story, val saved: Boolean, val text: String) {
    val title = plain("${story.title} ${story.source}")
    val body = plain("${story.summary}\n$text")
}

/** A story that was found, and the words around what was looked for where that is in its text. */
data class Hit(val story: Story, val saved: Boolean, val around: String?)

/** Letters without their accents and in lower case, each in the place where it was. */
internal fun plain(text: String): String = buildString(text.length) {
    for (c in text) append(if (c.code < 128) c.lowercaseChar() else Normalizer.normalize(c.toString(), Normalizer.Form.NFD)[0].lowercaseChar())
}

/** The stories that have every one of the [words]. Those that have them in the title come first, and otherwise all stay in their order. */
internal fun List<Kept>.find(words: String): List<Hit> {
    val wanted = plain(words).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (wanted.isEmpty()) return emptyList()
    return filter { k -> wanted.all { it in k.title || it in k.body } }.sortedByDescending { k -> wanted.all { it in k.title } }.map { k ->
        val at = wanted.map { k.body.indexOf(it) }.filter { it >= 0 }.minOrNull()
        Hit(k.story, k.saved, at?.let { around("${k.story.summary}\n${k.text}", it) })
    }
}

/** About two lines of [text] with the place [at] in them, cut between words. */
private fun around(text: String, at: Int): String {
    var from = (at - 60).coerceAtLeast(text.lastIndexOf('\n', at) + 1)
    if (from > 0 && text[from - 1] != '\n') from = text.indexOf(' ', from).takeIf { it in from..at }?.plus(1) ?: at
    val end = text.indexOf('\n', at).takeIf { it >= 0 } ?: text.length
    var to = (at + 110).coerceAtMost(end)
    if (to < end) to = text.lastIndexOf(' ', to).takeIf { it > at } ?: to
    return (if (from > 0 && text[from - 1] != '\n') "… " else "") + text.substring(from, to).trim() + if (to < end) " …" else ""
}
