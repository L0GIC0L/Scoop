@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Edition
import com.l0gic0l.materialnews.news.Fetched
import com.l0gic0l.materialnews.news.Taste
import com.l0gic0l.materialnews.ui.story.LocalNow
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.components.SearchBar
import com.l0gic0l.materialnews.ui.components.UnderBars
import com.l0gic0l.materialnews.ui.expressive.PopIcon
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.story.SourceMark
import com.l0gic0l.materialnews.ui.story.StoryRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Looks through what is here at every letter, and through all the news once the typing stops. */
@Composable
fun SearchScreen(app: Model, go: Ways, onBack: () -> Unit) {
    val state by app.news.state.collectAsStateWithLifecycle()
    val edition by app.news.edition.collectAsStateWithLifecycle()
    val found by app.news.found.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query) {
        problem = null
        busy = query.trim().length >= 2
        if (!busy) return@LaunchedEffect
        delay(600)
        problem = app.news.search(query)
        busy = false
    }
    fun open(words: String) {
        app.news.update { copy(searches = (listOf(words) + searches.filter { !it.equals(words, true) }).take(8)) }
        go.topic(words)
    }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing, topBar = { SearchBar(query, "Topics, publishers, towns", { query = it }, onBack) }) { padding -> UnderBars(padding) { m ->
        val words = query.trim()
        if (words.isEmpty()) CardGrid(m) {
            if (state.searches.isNotEmpty()) across("last") {
                Column {
                    SectionTitle("Last searches", Modifier.padding(bottom = 8.dp))
                    Stack(state.searches) { s, shape ->
                        Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.clickable(role = Role.Button) { open(s) }.heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(s, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                IconButton({ app.news.update { copy(searches = searches - s) } }) { Icon(Icons.Rounded.Close, "Forget $s") }
                            }
                        }
                    }
                }
            }
            across("publishers") { SectionTitle("Publishers") }
            for (s in app.news.sources(state).filter { app.news.isOn(it, state) }) item("s:${s.id}") { SourceRow(app, s, state, onOpen = { go.source(s.id) }) }
        } else {
            val known = rememberAbout(app, words, found, edition)
            val clusters = known.orEmpty()
            val sources = remember(words, state) { app.news.sources(state).filter { it.name.contains(words, true) }.take(4) }
            CardGrid(m) {
                across("follow") { FollowButton(app, words) }
                for (s in sources) item("s:${s.id}") { SourceRow(app, s, state, onOpen = { go.source(s.id) }) }
                if (clusters.isNotEmpty()) across("all") {
                    Stack(clusters.take(30)) { c, shape -> StoryRow(c.lead, shape, c) }
                } else if (busy || known == null) across("busy") { Loading(Modifier.padding(48.dp)) }
                else if (sources.isEmpty()) across("none") { Empty("Nothing found", problem?.takeIf { it != "Nothing found" } ?: "Try fewer or other words.", Icons.Rounded.SearchOff) }
            }
        }
    } }
}

@Composable
private fun FollowButton(app: Model, words: String) {
    val state by app.news.state.collectAsStateWithLifecycle()
    val on = app.news.follows(words, state)
    FilledTonalButton({ if (on) app.news.unfollow(words) else app.news.follow(words); app.sort() }, shapes = ButtonDefaults.shapes()) {
        Icon(if (on) Icons.Rounded.Check else Icons.Rounded.Add, null)
        Text(if (on) "Following $words" else "Follow $words", Modifier.padding(start = 8.dp))
    }
}

/** What is known about [words], or null until that has been found out. What was known stays until there is more. */
@Composable
fun rememberAbout(app: Model, words: String, found: Map<String, Fetched>, edition: Edition): List<Cluster>? {
    var known by remember(words) { mutableStateOf<List<Cluster>?>(null) }
    LaunchedEffect(words, found, edition) { known = app.news.about(words, found, edition) }
    return known
}

/** Everything about some words. */
@Composable
fun TopicScreen(app: Model, words: String, onBack: () -> Unit) {
    val edition by app.news.edition.collectAsStateWithLifecycle()
    val found by app.news.found.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    fun look(every: Int) = scope.launch { busy = true; problem = app.news.search(words, every); busy = false }
    LaunchedEffect(words) { look(10 * 60) }
    val known = rememberAbout(app, words, found, edition)
    val clusters = known.orEmpty()
    // Since the last time, not since this one.
    val since = rememberSaveable(words) { app.news.state.value.follows.firstOrNull { it.words.equals(words, true) }?.seen ?: 0 }
    LaunchedEffect(words) { app.news.visit(words) }
    val new = clusters.since(since)
    val state by app.news.state.collectAsStateWithLifecycle()
    val digest by app.briefer.digest.collectAsStateWithLifecycle()
    // A note that is older than its week says nothing about this one.
    val week = digest.week(words)?.takeIf { state.prefs.written && it.notes.isNotEmpty() && LocalNow.current - it.at < 9 * 24 * 3600 }
    PageScaffold(words, onBack, subtitle = if (new > 0) "$new new since your last visit" else null) { m ->
        Refreshing(busy, { look(0) }, m) {
            if (known != null && clusters.isEmpty() && !busy) Empty("Nothing found", problem ?: "There is nothing new about this.", Icons.Rounded.SearchOff, action = "Try again") { look(0) }
            else CardGrid {
                across("follow") { FollowButton(app, words) }
                if (week != null) across("week") {
                    Column {
                        SectionTitle("What the week brought", Modifier.padding(bottom = 8.dp))
                        Stack(week.notes) { n, shape -> StoryRow(n.story, shape, clusters.firstOrNull { c -> c.stories.any { it.url == n.story.url } }, told = n.text) }
                        ToldBy(digest.by)
                    }
                }
                cards(clusters, firstLarge = true)
            }
        }
    }
}

/** All that one publisher has. */
@Composable
fun SourceScreen(app: Model, id: String, onBack: () -> Unit) {
    val state by app.news.state.collectAsStateWithLifecycle()
    val edition by app.news.edition.collectAsStateWithLifecycle()
    val status by app.news.status.collectAsStateWithLifecycle()
    val source = remember(id, state.own) { app.news.source(id) } ?: return
    // One that is switched off has nothing here yet.
    LaunchedEffect(id) { if (!app.news.isOn(source)) app.say("${source.name} is switched off", "Switch on") { app.news.switch(source, true); app.refresh(false) } }
    val clusters = remember(source, edition) { app.news.from(source, edition) }
    val starred = id in state.favorites
    PageScaffold(source.name, onBack, subtitle = source.about.ifEmpty { source.site }, actions = {
        IconButton({ app.news.favorite(source, !starred); app.refresh(false) }) { PopIcon(if (starred) Icons.Rounded.Star else Icons.Rounded.StarBorder, if (starred) "Stop following" else "Follow", tint = if (starred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
    }) { m ->
        Refreshing(status.loading, { app.refresh() }, m) {
            if (clusters.isEmpty()) { if (status.loading) Loading() else Empty("No stories", "${source.name} has nothing new, or is switched off.", Icons.Rounded.Newspaper) }
            else CardGrid { cards(clusters, firstLarge = true) }
        }
    }
}

/** What everyone writes about the same thing, by time. */
@Composable
fun CoverageScreen(app: Model, onBack: () -> Unit) {
    val asked by app.coverage.collectAsStateWithLifecycle()
    val found by app.news.found.collectAsStateWithLifecycle()
    val cluster = asked ?: return
    // The words that say the most find more of it elsewhere.
    val words = remember(cluster) { cluster.lead.title.split(Regex("[^\\p{L}\\p{N}'’-]+")).filter { w -> w.length > 3 }.sortedByDescending { w -> (if (w.first().isUpperCase()) 10 else 0) + w.length }.distinct().take(4).joinToString(" ") }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(words) { busy = true; app.news.search(words); busy = false }
    val more = remember(cluster, found) {
        val here = cluster.stories.map { it.url }.toSet()
        val unwanted = Taste.unwanted(app.news.state.value, cluster.lead.title)
        found[words.lowercase()]?.stories.orEmpty().filter { it.url !in here && !unwanted(it) }.distinctBy { it.source }.take(20)
    }
    PageScaffold("Full coverage", onBack, subtitle = "${cluster.sources + more.size} publishers") { m ->
        CardGrid(m) {
            cards(listOf(Cluster(listOf(cluster.lead))), firstLarge = true)
            if (cluster.others.isNotEmpty()) item("others") {
                Column {
                    SectionTitle("All perspectives", Modifier.padding(bottom = 8.dp))
                    Stack(cluster.others.sortedByDescending { it.at }) { s, shape -> StoryRow(s, shape) }
                }
            }
            if (more.isNotEmpty()) item("more") {
                Column {
                    SectionTitle("From all over the web", Modifier.padding(bottom = 8.dp))
                    Stack(more) { s, shape -> StoryRow(s, shape) }
                }
            }
            if (busy) across("busy") { Loading(Modifier.padding(32.dp)) }
        }
    }
}

