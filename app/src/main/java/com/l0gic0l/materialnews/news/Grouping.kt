package com.l0gic0l.materialnews.news

import java.text.Normalizer
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Finds the stories that are about the same thing. The words of a headline count for more the fewer other stories have
 * them, so two that share "Reykjanes" belong together and two that share "president" do not.
 */
object Grouping {
    private const val HOURS = 48
    private const val ALIKE = 0.36
    private const val DOUBTFUL = 0.12

    private val STOP = """a about after again against all also am an and any are as at be been before being but by can could day did do does during each first for from get give go had has have he her here him his how i if in into is it
        its just last like live look make man may me more most my new news no not now of off on one only or other our out over people said say says see she should so some still take than that the their them then there these they this those
        three time to told top two up update updates us very video was way we were what when where which while who why will with woman would year years you your watch here's it's what's""".split(Regex("\\s+")).toSet()

    private val MARKS = Regex("\\p{M}+")
    private val BETWEEN = Regex("[^\\p{L}\\p{N}']+")

    /** The words of [text] that say something, without their endings. */
    fun words(text: String): List<String> =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(MARKS, "").replace('’', '\'').split(BETWEEN)
            .map { it.trim('\'').removeSuffix("'s") }.filter { it.length > 1 && it !in STOP }.map(::stem)

    private fun stem(word: String): String = when {
        word.length > 5 && word.endsWith("ies") -> word.dropLast(3) + "y"
        word.length > 6 && word.endsWith("ing") -> word.dropLast(3)
        word.length > 5 && word.endsWith("ed") -> word.dropLast(2)
        word.length > 4 && word.endsWith("es") -> word.dropLast(2)
        word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
        else -> word
    }

    /** The words of each story with their weights; the likeness of two stories is what they have in common, from 0 to 1. */
    private fun vectors(distinct: List<Story>): List<Map<String, Double>> {
        val bags = distinct.map { s -> HashMap<String, Double>().apply { words(s.title).forEach { merge(it, 1.0, Double::plus) }; words(s.summary).forEach { merge(it, 0.25, Double::plus) } } }
        val spread = HashMap<String, Int>()
        bags.forEach { b -> b.keys.forEach { spread.merge(it, 1, Int::plus) } }
        return bags.map { b ->
            val v = b.mapValues { (w, n) -> n.coerceAtMost(1.5) * ln(1.0 + distinct.size / spread.getValue(w).toDouble()) }
            val length = sqrt(v.values.sumOf { it * it }).takeIf { it > 0 } ?: 1.0
            v.mapValues { it.value / length }
        }
    }

    fun group(stories: List<Story>, now: Long): List<Cluster> {
        val distinct = stories.sortedBy { it.sourceId == null }.distinctBy { it.url }
        val vectors = vectors(distinct)
        // Each story joins the group of the story it is most like, going from the oldest to the newest.
        val order = distinct.indices.sortedBy { distinct[it].at }
        val groupOf = IntArray(distinct.size) { it }
        val byWord = HashMap<String, MutableList<Int>>()
        for (i in order) {
            val scores = HashMap<Int, Double>()
            for ((w, x) in vectors[i]) byWord[w]?.forEach { j -> scores.merge(j, x * vectors[j].getValue(w), Double::plus) }
            val best = scores.entries.filter { (j, _) -> distinct[i].at - distinct[j].at < HOURS * 3600 }.maxByOrNull { it.value }
            if (best != null && best.value >= ALIKE) groupOf[i] = groupOf[best.key]
            vectors[i].keys.forEach { byWord.getOrPut(it, ::ArrayList) += i }
        }
        return distinct.indices.groupBy { groupOf[it] }.values.map { members -> cluster(members.map { distinct[it] }, now) }
    }

    /** One story for each publisher, its newest; the lead is recent and has a picture. */
    private fun cluster(stories: List<Story>, now: Long): Cluster {
        val best = stories.sortedByDescending { it.at }.distinctBy { it.source }
        val lead = best.maxBy { s -> (if (s.image != null) 1.0 else 0.0) + (if (s.summary.isNotEmpty()) 0.4 else 0.0) + exp(-(now - s.at) / (12 * 3600.0)) }
        return Cluster(listOf(lead) + (best - lead))
    }

    /** Puts groups together that have the two stories of one of the pairs [same], by their addresses. */
    fun join(clusters: List<Cluster>, same: List<Pair<String, String>>, now: Long): List<Cluster> {
        if (same.isEmpty()) return clusters
        val at = HashMap<String, Int>()
        clusters.forEachIndexed { i, c -> c.stories.forEach { at[it.url] = i } }
        val into = IntArray(clusters.size) { it }
        for ((a, b) in same) {
            val x = into[at[a] ?: continue]
            val y = into[at[b] ?: continue]
            if (x != y) for (i in into.indices) if (into[i] == y) into[i] = x
        }
        return clusters.indices.groupBy { into[it] }.values.map { all -> if (all.size == 1) clusters[all[0]] else cluster(all.flatMap { clusters[it].stories }, now) }
    }

    /** The pairs among [some] of [all] groups that are a little alike, but not enough to be put together by their words alone. The most alike come first. */
    fun doubtful(some: List<Cluster>, all: List<Cluster>): List<Pair<Cluster, Cluster>> {
        val stories = all.flatMap { it.stories }.distinctBy { it.url }
        val of = stories.map { it.url }.zip(vectors(stories)).toMap()
        fun alike(a: Cluster, b: Cluster) = a.stories.maxOf { s -> val v = of[s.url].orEmpty(); b.stories.maxOf { t -> of[t.url].orEmpty().let { w -> v.entries.sumOf { (word, x) -> x * (w[word] ?: 0.0) } } } }
        return some.indices.flatMap { i -> (i + 1 until some.size).map { j -> Triple(some[i], some[j], alike(some[i], some[j])) } }
            .filter { it.third >= DOUBTFUL }.sortedByDescending { it.third }.map { it.first to it.second }
    }

    /** How much belongs on top: what many publishers write about, and what is new. */
    fun weight(cluster: Cluster, now: Long): Double {
        val hours = (now - cluster.newest).coerceAtLeast(0) / 3600.0
        return (1 + 1.6 * ln(cluster.sources.toDouble())) * exp(-hours / 14) * if (cluster.lead.image != null) 1.15 else 1.0
    }
}
