@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)

package com.l0gic0l.materialnews.ui.story

import com.l0gic0l.materialnews.ui.expressive.PopIcon
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.data.Density
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.ui.expressive.stackShape
import com.l0gic0l.materialnews.ui.motion.pressScale
import com.l0gic0l.materialnews.ui.motion.rememberTick
import com.l0gic0l.materialnews.ui.theme.LocalPrefs
import com.l0gic0l.materialnews.ui.theme.corner

/** What can be done with a story, wherever it is shown. */
class StoryActions(
    val open: (Story) -> Unit = {},
    val menu: (Story, Cluster?) -> Unit = { _, _ -> },
    val save: (Story, Boolean) -> Unit = { _, _ -> },
    val cover: (Cluster) -> Unit = {},
)

val LocalStories = compositionLocalOf { StoryActions() }

/** The addresses of what was read and what is saved. */
class Marks(val read: Set<String> = emptySet(), val saved: Set<String> = emptySet(), val open: String? = null)

val LocalMarks = compositionLocalOf { Marks() }

@Composable
private fun headline(style: TextStyle) = style.copy(fontWeight = FontWeight(LocalPrefs.current.headlines.weight))

/** Read headlines step back. */
@Composable
private fun ink(story: Story) = LocalMarks.current.let { m -> if (story.url in m.read && story.url != m.open) LocalContentColor.current.copy(alpha = 0.62f) else LocalContentColor.current }

@Composable
private fun Modifier.opens(story: Story, cluster: Cluster?, interaction: MutableInteractionSource = remember { MutableInteractionSource() }): Modifier {
    val actions = LocalStories.current
    val tick = rememberTick()
    return combinedClickable(interaction, ripple(), onLongClickLabel = "More", onLongClick = { tick(); actions.menu(story, cluster) }) { actions.open(story) }
}

@Composable
private fun cardColor(story: Story) = if (LocalMarks.current.open == story.url) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer

@Composable
fun SaveButton(story: Story) {
    val saved = story.url in LocalMarks.current.saved
    val actions = LocalStories.current
    IconButton({ actions.save(story, !saved) }) {
        PopIcon(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (saved) "Remove from saved" else "Save", tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MenuButton(story: Story, cluster: Cluster?) {
    val actions = LocalStories.current
    IconButton({ actions.menu(story, cluster) }) { Icon(Icons.Rounded.MoreVert, "More about this story", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
}

/** A group of stories, as the lists are set to show them. [large] gives the first of a page more room. */
@Composable
fun ClusterCard(cluster: Cluster, modifier: Modifier = Modifier, large: Boolean = false) {
    when {
        LocalPrefs.current.density == Density.COMPACT -> CompactCard(cluster, modifier)
        large || LocalPrefs.current.density == Density.CARDS && cluster.sources >= 3 && hasPicture() -> LargeCard(cluster, modifier)
        else -> StoryCard(cluster, modifier)
    }
}

/** A wide picture, the headline, and what others write about it. */
@Composable
private fun LargeCard(cluster: Cluster, modifier: Modifier) {
    val story = cluster.lead
    val prefs = LocalPrefs.current
    val press = remember { MutableInteractionSource() }
    Surface(modifier.fillMaxWidth().pressScale(press, 0.985f), shape = corner(28.dp), color = cardColor(story)) {
        Column {
            Column(Modifier.opens(story, cluster, press)) {
                if (hasPicture()) StoryPicture(story, Modifier.padding(8.dp).fillMaxWidth().aspectRatio(16f / 9), corner(22.dp))
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = if (hasPicture()) 6.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceLine(story)
                    Text(story.title, style = headline(MaterialTheme.typography.headlineSmall), color = ink(story), maxLines = 5, overflow = TextOverflow.Ellipsis)
                    if (prefs.summaries && story.summary.isNotEmpty()) Text(story.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            val others = cluster.others.take(2)
            if (others.isNotEmpty()) Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                others.forEachIndexed { i, other -> OtherRow(other, stackShape(i, others.size)) }
            }
            Foot(story, cluster)
        }
    }
}

/** Another publisher's story in a group. */
@Composable
private fun OtherRow(story: Story, shape: Shape) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.opens(story, null).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SourceLine(story)
            Text(story.title, style = headline(MaterialTheme.typography.titleSmall), color = ink(story), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Leads to all that was written about the same thing. */
@Composable
private fun CoverageButton(cluster: Cluster) {
    val actions = LocalStories.current
    Surface({ actions.cover(cluster) }, shape = corner(20.dp), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Row(Modifier.heightIn(min = 36.dp).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Layers, null, Modifier.size(18.dp))
            Text("Full coverage · ${cluster.sources}", style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** What a language model wrote about a story of the briefing. It unfolds when it comes while someone looks. */
@Composable
private fun ToldText(text: String?, start: Dp) {
    // It is still to be seen while it folds away.
    var last by remember { mutableStateOf(text) }
    SideEffect { if (text != null) last = text }
    AnimatedVisibility(text != null, enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()), exit = shrinkVertically() + fadeOut()) {
        Text((text ?: last).orEmpty(), Modifier.fillMaxWidth().padding(start = start, end = 14.dp, bottom = 12.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Foot(story: Story, cluster: Cluster) {
    val actions = LocalStories.current
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (cluster.sources > 1) CoverageButton(cluster)
        Spacer(Modifier.weight(1f))
        SaveButton(story)
        MenuButton(story, cluster)
    }
}

/** The headline beside a small picture. */
@Composable
private fun StoryCard(cluster: Cluster, modifier: Modifier) {
    val story = cluster.lead
    val press = remember { MutableInteractionSource() }
    Surface(modifier.fillMaxWidth().pressScale(press, 0.985f), shape = corner(24.dp), color = cardColor(story)) {
        Column {
            Row(Modifier.opens(story, cluster, press).padding(start = 16.dp, end = 12.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceLine(story)
                    Text(story.title, style = headline(MaterialTheme.typography.titleMedium), color = ink(story), maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
                if (hasPicture()) StoryPicture(story, Modifier.size(96.dp), corner(18.dp))
            }
            Foot(story, cluster)
        }
    }
}

@Composable
private fun CompactCard(cluster: Cluster, modifier: Modifier) {
    val story = cluster.lead
    Surface(modifier.fillMaxWidth(), shape = corner(16.dp), color = cardColor(story)) {
        Row(Modifier.opens(story, cluster).padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SourceLine(story)
                Text(story.title, style = headline(MaterialTheme.typography.titleSmall), color = ink(story), maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            MenuButton(story, cluster)
        }
    }
}

@Composable
private fun Number(number: Int) = Box(Modifier.size(32.dp).clip(corner(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
    Text("$number", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
}

/** The first line of the briefing: its picture is as wide as the stack, and its headline is larger. Without pictures, or in tighter lists, it is a line like the others. */
@Composable
fun LeadRow(story: Story, shape: Shape, cluster: Cluster, told: String? = null) {
    if (!hasPicture() || LocalPrefs.current.density != Density.CARDS) return StoryRow(story, shape, cluster, number = 1, told = told)
    val press = remember { MutableInteractionSource() }
    Surface(Modifier.fillMaxWidth().pressScale(press, 0.985f), shape = shape, color = cardColor(story)) {
        Column {
            Column(Modifier.opens(story, cluster, press)) {
                StoryPicture(story, Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp).fillMaxWidth().aspectRatio(2f), corner(18.dp))
                Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Number(1)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(story.title, style = headline(MaterialTheme.typography.titleLarge), color = ink(story), maxLines = 4, overflow = TextOverflow.Ellipsis)
                        SourceLine(story, mark = false)
                    }
                }
                ToldText(told, start = 58.dp)
            }
            if (told != null && cluster.sources > 1) Box(Modifier.padding(start = 58.dp, bottom = 12.dp)) { CoverageButton(cluster) }
        }
    }
}

/** A line in a stack of headlines. In the briefing it has its number, and what was [told] about it. */
@Composable
fun StoryRow(story: Story, shape: Shape, cluster: Cluster? = null, modifier: Modifier = Modifier, number: Int? = null, told: String? = null) {
    val press = remember { MutableInteractionSource() }
    Surface(modifier.fillMaxWidth().pressScale(press, 0.985f), shape = shape, color = cardColor(story)) {
        Column {
            // The text stands below the headline.
            val start = if (number != null) 58.dp else 14.dp
            Column(Modifier.opens(story, cluster, press)) {
                Row(Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (number != null) Number(number)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(story.title, style = headline(MaterialTheme.typography.titleSmall), color = ink(story), maxLines = 4, overflow = TextOverflow.Ellipsis)
                        SourceLine(story, mark = false)
                    }
                    if (hasPicture()) StoryPicture(story, Modifier.size(64.dp), corner(14.dp))
                }
                ToldText(told, start)
            }
            if (told != null && cluster != null && cluster.sources > 1) Box(Modifier.padding(start = start, bottom = 12.dp)) { CoverageButton(cluster) }
        }
    }
}
