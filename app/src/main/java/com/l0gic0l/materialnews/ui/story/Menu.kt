@file:OptIn(ExperimentalMaterial3Api::class)

package com.l0gic0l.materialnews.ui.story

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.expressive.Stack

private class Choice(val label: String, val icon: ImageVector, val act: () -> Unit)

/** Everything that can be done with a story. */
@Composable
fun StoryMenu(app: Model, story: Story, cluster: Cluster?, onSource: (String) -> Unit, onCover: (Cluster) -> Unit, onHide: (Story) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val saved = story.url in LocalMarks.current.saved
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SourceLine(story)
            Text(story.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            val choices = listOfNotNull(
                Choice(if (saved) "Remove from saved" else "Save for later", if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder) { app.save(story, !saved) },
                Choice("Share", Icons.Rounded.Share) { share(context, story) },
                cluster?.takeIf { it.sources > 1 }?.let { c -> Choice("Full coverage", Icons.Rounded.Layers) { onCover(c) } },
                Choice("More stories like this", Icons.Rounded.ThumbUp) { app.like(story, true) },
                Choice("Fewer stories like this", Icons.Rounded.ThumbDown) { app.like(story, false) },
                story.sourceId?.let { id -> Choice("Go to ${story.source}", Icons.Rounded.Newspaper) { onSource(id) } },
                Choice("Hide stories about…", Icons.Rounded.Block) { onHide(story) },
                Choice("Hide all stories from ${story.source}", Icons.Rounded.VisibilityOff) { app.mute(story.source) },
                Choice("Open in browser", Icons.Rounded.OpenInBrowser) { runCatching { browser.openUri(story.url) }.onFailure { app.say("No app can open this") } },
            )
            Stack(choices) { c, shape ->
                Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.clickable(role = Role.Button) { onClose(); c.act() }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(c.icon, null, tint = MaterialTheme.colorScheme.primary)
                        Text(c.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
