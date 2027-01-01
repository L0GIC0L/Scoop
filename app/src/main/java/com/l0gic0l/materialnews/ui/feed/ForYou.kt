@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.l0gic0l.materialnews.ui.feed

import androidx.compose.foundation.layout.Box
import com.l0gic0l.materialnews.ui.expressive.arriving
import com.l0gic0l.materialnews.ui.story.LeadRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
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
import com.l0gic0l.materialnews.brief.There
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.components.SearchPill
import com.l0gic0l.materialnews.ui.day
import com.l0gic0l.materialnews.ui.expressive.Badge
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.expressive.ShapeBadge
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.greeting
import com.l0gic0l.materialnews.ui.story.LocalNow
import com.l0gic0l.materialnews.ui.story.StoryRow
import com.l0gic0l.materialnews.ui.story.icon
import com.l0gic0l.materialnews.ui.theme.corner
import java.time.Instant
import java.time.ZoneId

/** Where the first page leads. */
class Ways(val search: () -> Unit = {}, val settings: () -> Unit = {}, val topic: (String) -> Unit = {}, val source: (String) -> Unit = {}, val sources: () -> Unit = {}, val hidden: () -> Unit = {}, val earlier: () -> Unit = {}, /** Does something once the app may send notifications. */ val notify: (() -> Unit) -> Unit = { it() })

/** What suits the person best, after a briefing of the five biggest stories. */
@Composable
fun ForYouScreen(app: Model, go: Ways) {
    val state by app.news.state.collectAsStateWithLifecycle()
    val edition by app.news.edition.collectAsStateWithLifecycle()
    val status by app.news.status.collectAsStateWithLifecycle()
    val found by app.news.found.collectAsStateWithLifecycle()
    val digest by app.briefer.digest.collectAsStateWithLifecycle()
    val writing by app.briefer.writing.collectAsStateWithLifecycle()
    val there by app.briefer.pen.there.collectAsStateWithLifecycle()
    val now = LocalNow.current
    val before = rememberEarlier(app).isNotEmpty()
    val place = state.follows.firstOrNull { it.place }
    LaunchedEffect(place, status.at) { if (place != null) app.news.search(place.words, every = 30 * 60) }
    val near = if (place == null) emptyList() else rememberAbout(app, place.words, found, edition).orEmpty().take(3)

    val grid = rememberLazyStaggeredGridState()
    // The questions of the first start take most of the page. Once they are gone, it begins at its top.
    var asks by remember { mutableStateOf(!state.welcomed) }
    LaunchedEffect(state.welcomed) { if (asks && state.welcomed) { asks = false; grid.scrollToItem(0) } }

    PageScaffold(
        greeting(Instant.ofEpochSecond(now).atZone(ZoneId.systemDefault()).hour), onBack = null, subtitle = day(now),
        actions = { IconButton(go.settings) { Icon(Icons.Rounded.Settings, "Settings") } },
    ) { m ->
        Refreshing(status.loading, { app.refresh() }, m) {
            val biggest = edition.briefing
            val big = biggest.map { it.id }.toSet()
            val knowledge = edition.knowledge.filter { it.id !in big }.take(4)
            val shown = big + knowledge.map { it.id }
            val rest = edition.forYou.filter { it.id !in shown }
            if (biggest.isEmpty() && rest.isEmpty()) {
                val problem = status.problem
                if (problem != null) Empty("No news yet", problem, Icons.Rounded.CloudOff, action = "Try again") { app.refresh() }
                else if (status.at > 0 && !status.loading) Empty("No news here", "Every publisher is switched off.", Icons.Rounded.Newspaper, action = "Choose publishers", onAction = go.sources)
                else Loading()
                return@Refreshing
            }
            CardGrid(state = grid) {
                across("search") { SearchPill("Search topics and publishers", go.search, Modifier.fillMaxWidth()) }
                status.problem?.let { p -> across("problem") { Notice(p) { app.refresh() } } }
                if (!state.welcomed) across("welcome") { Welcome(app) }
                // Two lists lie side by side where there is room. One alone has the whole width.
                val lists = listOf(biggest.size > 1, near.isNotEmpty() && place != null, knowledge.isNotEmpty()).count { it }
                var order = 0
                fun list(key: String, content: @Composable () -> Unit) {
                    val index = order++
                    val arrives: @Composable () -> Unit = { Box(Modifier.arriving(index)) { content() } }
                    if (lists > 1) part(key, arrives) else across(key, arrives)
                }
                if (biggest.size > 1) list("briefing") {
                    Column {
                        val told = if (state.prefs.written) biggest.map { digest.about(it)?.text } else biggest.map { null }
                        val writes = state.prefs.written && there == There.READY
                        BriefingTitle(writing, writes && biggest.any { digest.wants(it, now) }, app::listenToBriefing) { app.brief() }
                        Stack(biggest.withIndex().toList()) { (i, c), shape -> if (i == 0) LeadRow(c.lead, shape, c, told[i]) else StoryRow(c.lead, shape, c, number = i + 1, told = told[i]) }
                        if (told.any { it != null }) ToldBy(digest.by)
                        if (before) TextButton(go.earlier, shapes = ButtonDefaults.shapes(), modifier = Modifier.align(Alignment.End)) {
                            Icon(Icons.Rounded.History, null, Modifier.size(18.dp))
                            Text("Yesterday and before", Modifier.padding(start = 8.dp))
                        }
                    }
                }
                if (near.isNotEmpty() && place != null) list("near") {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle("In ${place.words}", Modifier.weight(1f))
                            TextButton({ go.topic(place.words) }, shapes = ButtonDefaults.shapes()) { Text("More") }
                        }
                        Stack(near) { c, shape -> StoryRow(c.lead, shape, c) }
                    }
                }
                if (knowledge.isNotEmpty()) list("knowledge") {
                    Column {
                        SectionTitle("Science and technology", Modifier.padding(bottom = 8.dp))
                        Stack(knowledge) { c, shape -> StoryRow(c.lead, shape, c) }
                    }
                }
                across("picks") { SectionTitle("Picks for you") }
                cards(rest, firstLarge = true)
            }
        }
    }
}

/** Says who wrote. */
@Composable
internal fun ToldBy(name: String?) = Text(
    "Summed up on this phone by ${name ?: "a language model"}. It makes mistakes, so open a story for the facts.",
    Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** The heading of the briefing, with a button to hear it. Where a language model writes about it there is another one while there is [more] to write about. */
@Composable
private fun BriefingTitle(writing: Boolean, more: Boolean, onListen: () -> Unit, onWrite: () -> Unit) {
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Your briefing", Modifier.weight(1f))
        if (writing) Row(Modifier.padding(end = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            LoadingIndicator(Modifier.size(28.dp))
            Text("Summing up", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        } else if (more) TextButton(onWrite, shapes = ButtonDefaults.shapes()) {
            Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
            Text("Sum up", Modifier.padding(start = 8.dp))
        }
        IconButton(onListen) { Icon(Icons.Rounded.Headphones, "Listen to the briefing", tint = MaterialTheme.colorScheme.primary) }
    }
}

/** That what is shown is not the newest there is. */
@Composable
private fun Notice(text: String, onRetry: () -> Unit) {
    Surface(shape = corner(20.dp), color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudOff, null)
            Text("$text. These are the last stories.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onRetry, shapes = ButtonDefaults.shapes()) { Text("Try again", color = MaterialTheme.colorScheme.onErrorContainer) }
        }
    }
}

/** Asks once what to begin with. */
@Composable
private fun Welcome(app: Model) {
    var liked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var town by rememberSaveable { mutableStateOf("") }
    fun done() {
        app.news.follow(town, place = true)
        app.news.update { copy(welcomed = true, taste = taste + liked.associate { "t:$it" to 3f }) }
        app.sort()
    }
    Surface(shape = corner(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                ShapeBadge(Icons.Rounded.Interests, Badge.FLOWER, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                Column {
                    Text("What do you like to read?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("It stays on this phone, and so does what the app learns.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in Topic.entries - Topic.TOP) {
                    val on = t.name in liked
                    FilterChip(on, { liked = if (on) liked - t.name else liked + t.name }, { Text(t.label) }, leadingIcon = { Icon(if (on) Icons.Rounded.Check else t.icon, null, Modifier.size(18.dp)) })
                }
            }
            OutlinedTextField(
                town, { town = it }, Modifier.fillMaxWidth(), label = { Text("Your town, for local news") }, leadingIcon = { Icon(Icons.Rounded.Place, null) }, singleLine = true, shape = corner(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { done() }),
            )
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton({ app.news.update { copy(welcomed = true) } }, shapes = ButtonDefaults.shapes()) { Text("Not now") }
                Button(::done, shapes = ButtonDefaults.shapes()) { Text("Done") }
            }
        }
    }
}
