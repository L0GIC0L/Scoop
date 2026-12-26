package com.l0gic0l.materialnews.news

import kotlinx.serialization.Serializable

/** One article as a feed tells of it. */
@Serializable
data class Story(
    /** The address without what is only there to follow readers; it tells stories apart too. */
    val url: String,
    val title: String,
    /** Who published it. */
    val source: String,
    /** The feed's place in the catalog, or null for one that a search found. */
    val sourceId: String? = null,
    val summary: String = "",
    val image: String? = null,
    val author: String? = null,
    /** Seconds since 1970. */
    val at: Long,
    val topic: Topic? = null,
) {
    val host: String get() = Links.host(url)
}

/** The sections, in the order they are shown in. */
enum class Topic(val label: String) {
    TOP("Top stories"), US("U.S."), WORLD("World"), BUSINESS("Business"), TECHNOLOGY("Technology"), LINUX("Linux"), SCIENCE("Science"), HEALTH("Health"), SPORTS("Sports"), ENTERTAINMENT("Entertainment"),
}

/** Stories of several publishers about the same thing, the best one first. */
@Serializable
data class Cluster(val stories: List<Story>) {
    val lead: Story get() = stories.first()
    val others: List<Story> get() = stories.drop(1)
    val sources: Int get() = stories.distinctBy { it.source }.size
    val newest: Long get() = stories.maxOf { it.at }
    /** Stays the same while stories come and go, as long as the first one is there. */
    val id: String get() = lead.url
}
