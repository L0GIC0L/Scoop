package com.l0gic0l.materialnews.brief

/** Goes over what a language model wrote. Small models make things up now and then, and names and numbers do the most harm. */
object Checked {
    private const val LONGEST = 420
    private val THOUGHT = Regex("(?s)<think>.*?</think>|</?think>")
    private val END = Regex("(?<=[.!?。！？][\"”’)]?)\\s+(?=[\\p{Lu}\\p{Lo}\"“‘(\\d])")
    private val NUMBER = Regex("\\d+(?:[.,:]\\d+)*")
    private val WORD = Regex("[\\p{L}\\p{N}][\\p{L}\\p{N}'’.&-]*")

    /** Ends that are none: after these a sentence goes on. */
    private val SHORT = setOf("mr", "mrs", "ms", "dr", "st", "gen", "sen", "rep", "gov", "lt", "col", "sgt", "prof", "jr", "sr", "no", "vs", "u.s", "u.k", "u.n", "e.u", "jan", "feb", "aug", "sept", "oct", "nov", "dec")

    fun sentences(text: String): List<String> {
        val out = ArrayList<String>()
        for (part in text.trim().split(END)) {
            val before = out.lastOrNull()
            val last = before?.substringAfterLast(' ')?.trimEnd('.')?.trimStart('(', '"', '“')?.lowercase()
            if (before != null && before.endsWith(".") && (last in SHORT || last?.length == 1 && last[0].isLetter())) out[out.lastIndex] = "$before $part" else if (part.isNotBlank()) out += part
        }
        return out
    }

    /** The sentences of [answer] whose names and numbers are all in [source]. Null if that leaves nothing. */
    fun text(answer: String, source: String): String? {
        val plain = answer.replace(THOUGHT, "").replace(Regex("[*_#`]+"), "").replace(Regex("(?m)^\\s*[-•]\\s+"), "").replace(Regex("\\s+"), " ").trim().trim('"', '“', '”').trim()
        val known = source.lowercase().replace('’', '\'')
        val words = WORD.findAll(known).map { bare(it.value) }.toHashSet()
        val numbers = NUMBER.findAll(known).map { digits(it.value) }.toHashSet()
        val kept = ArrayList<String>()
        for (s in sentences(plain)) {
            // Cut off in the middle, for the model may only write so much.
            if (s.last().let { it.isLetterOrDigit() || it == ',' }) continue
            if ("http" in s || NUMBER.findAll(s).any { digits(it.value) !in numbers }) continue
            val names = WORD.findAll(s).drop(1).map { it.value.replace('’', '\'') }.filter { it[0].isUpperCase() }
            if (names.any { n -> bare(n.lowercase()) !in words && n.split('-').any { bare(it.lowercase()) !in words } }) continue
            if (kept.sumOf { it.length + 1 } + s.length > LONGEST) break
            kept += s
        }
        return kept.joinToString(" ").takeIf { it.isNotEmpty() }
    }

    private fun digits(number: String) = number.filter { it != ',' }.trimEnd('.', ':')
    private fun bare(word: String) = word.removeSuffix("'s").replace(".", "").trimEnd('\'', '-', '&')
}
