@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.feed

import com.l0gic0l.materialnews.ui.expressive.PopIcon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.news.News
import com.l0gic0l.materialnews.news.Source
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.expressive.ChoiceMenu
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.story.SourceMark
import com.l0gic0l.materialnews.ui.theme.corner
import kotlinx.coroutines.launch

/** A publisher with its star, and its switch where [switches] is set. */
@Composable
fun SourceRow(app: Model, source: Source, state: AppState, shape: Shape = corner(24.dp), switches: Boolean = false, onOpen: () -> Unit) {
    val starred = source.id in state.favorites
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.clickable(role = Role.Button, onClick = onOpen).heightIn(min = 68.dp).padding(start = 14.dp, end = if (switches) 14.dp else 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SourceMark(source.name, 38.dp)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(source.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(source.about.ifEmpty { source.site }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (source.own && switches) IconButton({ app.news.remove(source); app.sort() }) { Icon(Icons.Rounded.Delete, "Remove ${source.name}") }
            IconButton({ app.news.favorite(source, !starred); app.refresh(false) }) {
                PopIcon(if (starred) Icons.Rounded.Star else Icons.Rounded.StarBorder, if (starred) "Stop following ${source.name}" else "Follow ${source.name}", tint = if (starred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (switches) Switch(app.news.isOn(source, state) && source.name !in state.muted, { app.news.switch(source, it); app.refresh(false) }, Modifier.padding(start = 4.dp).semantics { contentDescription = "Stories from ${source.name}" })
        }
    }
}

/** Every publisher there is, to be switched on and off, and feeds of one's own. */
@Composable
fun SourcesScreen(app: Model, go: Ways, onBack: () -> Unit) {
    val state by app.news.state.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    // A publisher is listed under the section it is best at; the ones with news of all kinds come first.
    val groups = remember(state.own) { listOf("Added by you" to state.own) + app.news.sources(state).filter { !it.own }.groupBy { if (it.feeds.size >= 3 || Topic.TOP in it.feeds) "News of all kinds" else it.feeds.keys.first().label }.toList() }
    PageScaffold("Publishers", onBack, subtitle = "What they publish is where all stories come from", floating = { ExtendedFloatingActionButton({ adding = true }) { Icon(Icons.Rounded.Add, null); Text("Add feed", Modifier.padding(start = 8.dp)) } }) { m ->
        CardGrid(m) {
            for ((name, sources) in groups) if (sources.isNotEmpty()) item(name) {
                Column {
                    SectionTitle(name, Modifier.padding(bottom = 8.dp))
                    Stack(sources) { s, shape -> SourceRow(app, s, state, shape, switches = true) { go.source(s.id) } }
                }
            }
            val hidden = state.muted.sorted()
            if (hidden.isNotEmpty()) item("hidden") {
                Column {
                    SectionTitle("Hidden", Modifier.padding(bottom = 8.dp))
                    Stack(hidden) { n, shape ->
                        Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VisibilityOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(n, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                TextButton({ app.news.mute(n, false); app.refresh(false) }, shapes = ButtonDefaults.shapes()) { Text("Show") }
                            }
                        }
                    }
                }
            }
            across("room") { Column(Modifier.padding(36.dp)) {} }
        }
    }
    if (adding) FeedDialog(app) { adding = false }
}

@Composable
private fun FeedDialog(app: Model, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var address by rememberSaveable { mutableStateOf("") }
    var topic by rememberSaveable { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun add() {
        if (busy || address.isBlank()) return
        scope.launch {
            busy = true
            app.news.addFeed(address, topic = Topic.entries[topic]).onSuccess { app.say("${it.name} added"); app.refresh(false); onClose() }.onFailure { problem = News.words(it) }
            busy = false
        }
    }
    AlertDialog(
        onClose, icon = { Icon(Icons.Rounded.RssFeed, null) }, title = { Text("Add a feed") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    address, { address = it; problem = null }, label = { Text("Address of a site or feed") }, singleLine = true, shape = corner(16.dp), isError = problem != null,
                    supportingText = { Text(problem ?: "RSS and Atom, or a site that has one") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
                )
                ChoiceMenu("Section", Topic.entries.map { it.label }, topic, corner(16.dp)) { topic = it }
            }
        },
        confirmButton = { TextButton(::add, enabled = !busy && address.isNotBlank(), shapes = ButtonDefaults.shapes()) { Text(if (busy) "Looking…" else "Add") } },
        dismissButton = { TextButton(onClose, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}
