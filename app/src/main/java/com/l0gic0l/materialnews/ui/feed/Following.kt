@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.feed

import com.l0gic0l.materialnews.ui.expressive.arriving
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.expressive.ConnectedChoice
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.story.SourceMark
import com.l0gic0l.materialnews.ui.story.StoryRow
import com.l0gic0l.materialnews.ui.theme.corner

/** The newest about each topic, place and publisher that is followed. */
@Composable
fun FollowingScreen(app: Model, go: Ways) {
    val state by app.news.state.collectAsStateWithLifecycle()
    val edition by app.news.edition.collectAsStateWithLifecycle()
    val found by app.news.found.collectAsStateWithLifecycle()
    val status by app.news.status.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.follows, status.at) { state.follows.forEach { app.news.search(it.words, every = 30 * 60) } }
    var known by remember { mutableStateOf(emptyMap<String, List<Cluster>>()) }
    LaunchedEffect(state.follows, found, edition) { for (f in state.follows) known += f.words to app.news.about(f.words, found, edition) }
    val favorites = remember(state) { app.news.sources(state).filter { it.id in state.favorites } }
    PageScaffold(
        "Following", onBack = null,
        actions = { IconButton(go.sources) { Icon(Icons.Rounded.Newspaper, "Publishers") } },
        floating = { ExtendedFloatingActionButton({ adding = true }) { Icon(Icons.Rounded.Add, null); Text("Follow", Modifier.padding(start = 8.dp)) } },
    ) { m ->
        if (state.follows.isEmpty() && favorites.isEmpty()) {
            Empty("Follow what matters to you", "A topic, a team, a person or a town. Publishers you mark with a star are here too.", Icons.Rounded.Star, m, "Choose publishers", go.sources)
        } else Refreshing(status.loading, { app.refresh() }, m) {
            CardGrid {
                state.follows.forEachIndexed { i, f -> item("f:${f.words}") {
                    val clusters = known[f.words].orEmpty()
                    Followed(f.words, { Icon(if (f.place) Icons.Rounded.Place else Icons.Rounded.Tag, null, tint = MaterialTheme.colorScheme.primary) }, clusters, "Looking for stories…", Modifier.arriving(i)) { go.topic(f.words) }
                } }
                favorites.forEachIndexed { i, s -> item("s:${s.id}") {
                    val clusters = remember(s, edition) { app.news.from(s, edition) }
                    Followed(s.name, { SourceMark(s.name) }, clusters, "No new stories", Modifier.arriving(state.follows.size + i)) { go.source(s.id) }
                } }
            }
        }
    }
    if (adding) FollowDialog({ adding = false }) { words, place ->
        app.news.follow(words, place)
        app.sort()
        adding = false
    }
}

@Composable
private fun Followed(name: String, icon: @Composable () -> Unit, clusters: List<Cluster>, none: String, modifier: Modifier, onMore: () -> Unit) {
    Surface(shape = corner(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.padding(start = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                icon()
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onMore, shapes = ButtonDefaults.shapes()) { Text("More") }
            }
            if (clusters.isEmpty()) Text(none, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp, bottom = 12.dp))
            else Stack(clusters.take(3)) { c, shape -> StoryRow(c.lead, shape, c) }
        }
    }
}

@Composable
private fun FollowDialog(onClose: () -> Unit, onDone: (String, Boolean) -> Unit) {
    var words by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(0) }
    AlertDialog(
        onClose, icon = { Icon(Icons.Rounded.NotificationsActive, null) }, title = { Text("Follow") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ConnectedChoice(listOf("Topic", "Place"), kind, icons = listOf(Icons.Rounded.Tag, Icons.Rounded.Place)) { kind = it }
                OutlinedTextField(
                    words, { words = it }, label = { Text(if (kind == 0) "Topic, team or person" else "Town or region") }, singleLine = true, shape = corner(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (words.isNotBlank()) onDone(words, kind == 1) }),
                )
            }
        },
        confirmButton = { TextButton({ onDone(words, kind == 1) }, enabled = words.isNotBlank(), shapes = ButtonDefaults.shapes()) { Text("Follow") } },
        dismissButton = { TextButton(onClose, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}
