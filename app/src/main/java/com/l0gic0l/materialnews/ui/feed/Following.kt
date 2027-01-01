@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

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
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SwapVert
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.l0gic0l.materialnews.data.Follow
import com.l0gic0l.materialnews.ui.expressive.PopIcon
import com.l0gic0l.materialnews.ui.expressive.ReorderList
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
    var ordering by rememberSaveable { mutableStateOf(false) }
    val followed = state.follows.map { it.words }
    LaunchedEffect(followed, status.at) { state.follows.forEach { app.news.search(it.words, every = 30 * 60) } }
    var known by remember { mutableStateOf(emptyMap<String, List<Cluster>>()) }
    LaunchedEffect(followed, found, edition) { for (w in followed) known += w to app.news.about(w, found, edition) }
    val favorites = remember(state) { app.news.sources(state).filter { it.id in state.favorites } }
    PageScaffold(
        "Following", onBack = null,
        actions = { if (followed.size > 1) IconButton({ ordering = true }) { Icon(Icons.Rounded.SwapVert, "Put in order") }; IconButton(go.sources) { Icon(Icons.Rounded.Newspaper, "Publishers") } },
        floating = { ExtendedFloatingActionButton({ adding = true }) { Icon(Icons.Rounded.Add, null); Text("Follow", Modifier.padding(start = 8.dp)) } },
    ) { m ->
        if (state.follows.isEmpty() && favorites.isEmpty()) {
            Empty("Follow what matters to you", "A topic, a team, a person or a town. Publishers you mark with a star are here too.", Icons.Rounded.Star, m, "Choose publishers", go.sources)
        } else Refreshing(status.loading, { app.refresh() }, m) {
            CardGrid {
                state.follows.forEachIndexed { i, f -> item("f:${f.words}") {
                    val clusters = known[f.words].orEmpty()
                    Followed(f.words, { Icon(if (f.place) Icons.Rounded.Place else Icons.Rounded.Tag, null, tint = MaterialTheme.colorScheme.primary) }, clusters, "Looking for stories…", Modifier.arriving(i), clusters.since(f.seen), {
                        val on = state.prefs.followAlerts && !f.quiet
                        IconButton({
                            if (on) { app.news.ring(f.words, false); app.say("No notifications about ${f.words}") }
                            else go.notify { app.news.ring(f.words, true); app.say("You will be told about ${f.words}") }
                        }) { PopIcon(if (on) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone, if (on) "Stop notifications about ${f.words}" else "Notify me about ${f.words}", tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                    }) { go.topic(f.words) }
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
    if (ordering) ModalBottomSheet({ ordering = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { InOrder(state.follows) { app.news.arrangeFollows(it) } }
}

/** How many of these have something new since [seen]; none when nobody has looked before. */
internal fun List<Cluster>.since(seen: Long): Int = if (seen == 0L) 0 else count { it.newest > seen }

/** What is followed, to be put in order by hand. */
@Composable
internal fun InOrder(follows: List<Follow>, onOrder: (List<String>) -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
    Text("Put in order", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp, bottom = 14.dp).semantics { heading() })
    ReorderList(follows, { it.words }, { it.words }, { l -> onOrder(l.map { it.words }) }) { f ->
        Icon(if (f.place) Icons.Rounded.Place else Icons.Rounded.Tag, null, Modifier.padding(start = 18.dp), tint = MaterialTheme.colorScheme.primary)
        Text(f.words, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
    }
}

@Composable
private fun Followed(name: String, icon: @Composable () -> Unit, clusters: List<Cluster>, none: String, modifier: Modifier, new: Int = 0, bell: @Composable () -> Unit = {}, onMore: () -> Unit) {
    Surface(shape = corner(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.padding(start = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                icon()
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (new > 0) Text("$new new", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, corner(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
                bell()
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
