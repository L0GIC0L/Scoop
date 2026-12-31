package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.Follow
import kotlin.math.abs
import kotlin.math.exp

/** What someone likes to read, learned on the phone from what they open, and never told to anyone. */
object Taste {
    private const val MOST = 5f
    private const val KEPT = 400

    /** What is left of everything learned before each time something new is: old habits fade over some hundred stories. */
    private const val FADES = 0.997f
    const val OPENED = 0.15f
    const val FINISHED = 0.3f

    private fun keys(story: Story): List<Pair<String, Float>> =
        listOfNotNull(story.topic?.takeIf { it != Topic.TOP }?.let { "t:$it" to 1f }, "s:${story.source}" to 1f) + Grouping.words(story.title).distinct().map { "w:$it" to 0.8f }

    /** [taste] after a story was opened (a little), read to its end (more), or liked or not (a lot, [by] above or below 0). */
    fun learned(taste: Map<String, Float>, story: Story, by: Float): Map<String, Float> {
        val next = HashMap(taste.mapValues { it.value * FADES })
        for ((key, share) in keys(story)) next[key] = ((next[key] ?: 0f) + by * share).coerceIn(-MOST, MOST)
        // The weakest go when there are too many, and what is back at nothing.
        return next.filterValues { abs(it) > 0.05f }.entries.sortedByDescending { abs(it.value) }.take(KEPT).associate { it.key to it.value }
    }

    /** How often a story like this is wanted: 1 for no opinion, more for liked, less for not. */
    fun factor(story: Story, state: AppState): Double {
        var sum = 0.0
        for ((key, share) in keys(story)) sum += (state.taste[key] ?: 0f) * share * if (key.startsWith("w:")) 0.12 else 0.1
        if (story.sourceId in state.favorites) sum += 0.5
        if (state.follows.any { matches(story, it) }) sum += 0.7
        return exp(sum.coerceIn(-2.5, 1.6))
    }

    /** How much room a section gets among the picks: 1 for no opinion. */
    fun share(topic: Topic, state: AppState): Double = exp(0.35 * (state.taste["t:$topic"] ?: 0f)).coerceIn(0.15, 4.0)

    /** What is liked best so far, in words: sections first, then publishers. */
    fun liked(taste: Map<String, Float>, most: Int = 5): List<String> {
        fun best(kind: String) = taste.filter { it.key.startsWith(kind) && it.value >= 0.25f }.entries.sortedByDescending { it.value }.map { it.key.removePrefix(kind) }
        return (best("t:").mapNotNull { name -> Topic.entries.firstOrNull { it.name == name }?.label } + best("s:")).take(most)
    }

    /**
     * Tells which stories the person never wants to see: those of publishers that are hidden, and those about hidden words.
     * Who asks for some [words] gets them, also when they are hidden otherwise.
     */
    fun unwanted(state: AppState, words: String = ""): (Story) -> Boolean {
        val asked = Grouping.words(words).toSet()
        val hidden = state.hidden.map { Grouping.words(it) }.filter { it.isNotEmpty() && !asked.containsAll(it) }
        return { story ->
            story.source in state.muted || hidden.isNotEmpty() && (Grouping.words(story.title).toSet() + Grouping.words(story.summary)).let { all -> hidden.any { all.containsAll(it) } }
        }
    }

    /** Whether [story] is about what is followed. */
    fun matches(story: Story, follow: Follow): Boolean = matcher(follow)(story)

    /** The same for many stories. */
    fun matcher(follow: Follow): (Story) -> Boolean {
        val wanted = Grouping.words(follow.words)
        return { story -> wanted.isNotEmpty() && (Grouping.words(story.title).toSet() + Grouping.words(story.summary)).containsAll(wanted) }
    }
}
