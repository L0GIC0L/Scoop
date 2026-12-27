package com.l0gic0l.materialnews.reader

import kotlinx.serialization.Serializable

/** Part of a text that looks different or leads somewhere: from [start] up to [end]. */
@Serializable
data class Mark(val start: Int, val end: Int, val style: Style, val link: String? = null)

enum class Style { BOLD, ITALIC, CODE, LINK, STRIKE, SUPER, SUB }

enum class BlockKind { TEXT, HEADING, QUOTE, ITEM, CODE, IMAGE, RULE }

/** A paragraph, a heading, a picture. */
@Serializable
data class Block(
    val kind: BlockKind,
    val text: String = "",
    val marks: List<Mark> = emptyList(),
    /** The size of a heading, 2 to 6, or how deep a list item lies, from 0. */
    val level: Int = 0,
    /** The number of an item in a list that has them. */
    val number: Int? = null,
    val image: String? = null,
    /** Width by height of the picture, where the page says it. */
    val ratio: Float? = null,
)

/** The text of a page and its pictures, and nothing else that was on it. */
@Serializable
data class Article(val title: String, val byline: String? = null, val blocks: List<Block>) {
    val words: Int get() = blocks.sumOf { b -> b.text.split(' ').count { it.isNotEmpty() } }
    val minutes: Int get() = ((words + 119) / 238).coerceAtLeast(1)
}
