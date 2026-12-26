package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.Follow
import kotlin.math.abs
import kotlin.math.exp

/** What someone likes to read, learned on the phone from what they open, and never told to anyone. */
object Taste {
    private const val MOST = 5f
    private const val KEPT = 400

    private fun keys(story: Story): List<Pair<String, Float>> =
        listOfNotNull(story.topic?.takeIf { it != Topic.TOP }?.let { "t:$it" to 1f }, "s:${story.source}" to 1f) + Grouping.words(story.title).distinct().map { "w:$it" to 0.8f }

    /** [taste] after a story was opened (a little), or liked or not (a lot, [by] above or below 0). */
    fun learned(taste: Map<String, Float>, story: Story, by: Float): Map<String, Float> {
        val next = HashMap(taste)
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

    /** Whether [story] is about what is followed. */
    fun matches(story: Story, follow: Follow): Boolean {
        val wanted = Grouping.words(follow.words)
        if (wanted.isEmpty()) return false
        val there = Grouping.words(story.title).toSet() + Grouping.words(story.summary)
        return wanted.all { it in there }
    }
}
