@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Opml
import com.l0gic0l.materialnews.news.Taste
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.adaptive.HingeSplit
import com.l0gic0l.materialnews.ui.adaptive.LocalRoom
import com.l0gic0l.materialnews.ui.adaptive.Room
import com.l0gic0l.materialnews.ui.adaptive.currentFold
import com.l0gic0l.materialnews.ui.ago
import com.l0gic0l.materialnews.ui.components.BelowBar
import com.l0gic0l.materialnews.ui.components.ListRoom
import com.l0gic0l.materialnews.ui.components.LocalBarAbove
import com.l0gic0l.materialnews.ui.components.PageColumn
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.components.SearchBar
import com.l0gic0l.materialnews.ui.components.SearchPill
import com.l0gic0l.materialnews.ui.components.UnderBars
import com.l0gic0l.materialnews.ui.components.barRoom
import com.l0gic0l.materialnews.ui.components.roomForLargeTitle
import com.l0gic0l.materialnews.ui.expressive.Badge
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.expressive.ShapeBadge
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.expressive.arriving
import com.l0gic0l.materialnews.ui.expressive.pressedStackShape
import com.l0gic0l.materialnews.ui.feed.Ways
import com.l0gic0l.materialnews.ui.rememberNotify
import com.l0gic0l.materialnews.ui.story.LocalNow
import com.l0gic0l.materialnews.ui.tell
import com.l0gic0l.materialnews.ui.theme.tint
import com.l0gic0l.materialnews.widget.BiggestReceiver
import com.l0gic0l.materialnews.widget.Widgets
import com.l0gic0l.materialnews.work.Notices
import com.l0gic0l.materialnews.work.Notifier
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The pages of Settings and a search through every setting. [onOpen] opens a page by its id. */
@Composable
fun SettingsScreen(app: Model, visible: Boolean, messages: SnackbarHostState, onBack: () -> Unit, go: Ways, onOpen: (String) -> Unit) {
    // Null while the search is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(visible && query != null) { query = null }
    SettingsFrame(app, messages, go) { pages ->
        AnimatedContent(query != null, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "settings") { searching ->
            if (searching) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = { SearchBar(query.orEmpty(), "Search settings", onChange = { query = it }, onClose = { query = null }) },
                ) { padding -> UnderBars(padding) { m -> FoundSettings(pages, query.orEmpty(), m) } }
            } else {
                PageScaffold("Settings", onBack) { m ->
                    PageColumn(m) {
                        SearchPill("Search settings", { query = "" }, Modifier.fillMaxWidth())
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            pages.forEachIndexed { i, page -> PageRow(page, i, pages.size, Modifier.arriving(i)) { onOpen(page.id) } }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One page of Settings. On a phone its preview stays put while the settings scroll below it, on a wide screen it
 * stands beside them, and on a phone half folded like a laptop above the hinge.
 */
@Composable
fun SettingsPageScreen(app: Model, id: String, messages: SnackbarHostState, go: Ways, onBack: () -> Unit) {
    SettingsFrame(app, messages, go) { pages ->
        val page = pages.firstOrNull { it.id == id } ?: return@SettingsFrame
        val tall = roomForLargeTitle()
        // What stays put while the rest scrolls has to start below the bar.
        PageScaffold(page.title, onBack) { all -> if (page.preview == null) PageRows(page, all) else BelowBar(all) { m ->
            BoxWithConstraints(m.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val preview = page.preview
                when {
                    preview != null && LocalRoom.current == Room.TABLETOP -> HingeSplit(
                        false, currentFold().hinge,
                        first = { n -> Box(n.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 12.dp), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 720.dp)) { preview() } } },
                        second = { n -> PageRows(page, n) },
                    )
                    preview != null && maxWidth >= 700.dp -> Row(Modifier.widthIn(max = 1100.dp)) {
                        Box(Modifier.weight(0.42f).verticalScroll(rememberScrollState()).padding(start = 16.dp, bottom = 16.dp + barRoom)) { preview() }
                        PageRows(page, Modifier.weight(0.58f))
                    }
                    preview != null && tall -> Column {
                        Box(Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp).padding(bottom = 4.dp).align(Alignment.CenterHorizontally)) { preview() }
                        PageRows(page, Modifier.weight(1f))
                    }
                    else -> PageRows(page, Modifier, preview)
                }
            }
        } }
    }
}

@Composable
private fun PageRows(page: SettingPage, modifier: Modifier, first: (@Composable () -> Unit)? = null) {
    CompositionLocalProvider(LocalPageTint provides tint(page.turn)) {
        PageColumn(modifier) {
            first?.invoke()
            page.groups.forEachIndexed { i, group ->
                Column(Modifier.arriving(i)) {
                    if (group.title != null) SectionTitle(group.title, Modifier.padding(bottom = 8.dp))
                    SettingStack(group.rows)
                }
            }
        }
    }
}

@Composable
private fun SettingStack(rows: List<SettingRow>) = Stack(rows) { row, shape ->
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) { row.content() }
}

/** A page in the list: its badge changes shape while it is pressed. */
@Composable
private fun PageRow(page: SettingPage, index: Int, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = tint(page.turn)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = pressedStackShape(index, count, pressed),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 84.dp).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(page.icon, pageBadges[index % pageBadges.size], colors.strong, colors.onStrong, size = 54.dp, active = pressed)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(page.title, style = MaterialTheme.typography.titleLarge)
                Text(page.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val pageBadges = listOf(Badge.COOKIE, Badge.FLOWER, Badge.PUFFY, Badge.CLOVER, Badge.SUNNY, Badge.GEM)

/** Every setting whose name or description has all the words of [query], ready to change on the spot. */
@Composable
private fun FoundSettings(pages: List<SettingPage>, query: String, modifier: Modifier) {
    val found = findSettings(pages, query)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (query.isNotBlank() && found.isEmpty()) {
            Text("Nothing matches “${query.trim()}”", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(LocalBarAbove.current).padding(top = 56.dp, start = 24.dp, end = 24.dp))
        }
        LazyColumn(Modifier.widthIn(max = 720.dp).fillMaxSize(), contentPadding = ListRoom(LocalBarAbove.current, side = 16.dp, top = 8.dp, bottom = 24.dp + barRoom), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(found, key = { it.first.id }) { (page, rows) ->
                CompositionLocalProvider(LocalPageTint provides tint(page.turn)) {
                    Column(Modifier.animateItem()) {
                        SectionTitle(page.title, Modifier.padding(bottom = 8.dp))
                        SettingStack(rows)
                    }
                }
            }
        }
    }
}

internal fun findSettings(pages: List<SettingPage>, query: String): List<Pair<SettingPage, List<SettingRow>>> {
    val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    return pages.map { page ->
        page to page.groups.flatMap { it.rows }.filter { row ->
            // American and British spellings of color both find it.
            val text = "${row.title} ${row.words} ${page.title}".lowercase().let { "$it ${it.replace("color", "colour")}" }
            words.all { it in text }
        }
    }.filter { it.second.isNotEmpty() }
}

/** The dialogs, file pickers, permissions and messages that rows on any page can ask for, round [content]. */
@Composable
private fun SettingsFrame(app: Model, messages: SnackbarHostState, go: Ways, content: @Composable (List<SettingPage>) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by app.news.state.collectAsStateWithLifecycle()
    val status by app.news.status.collectAsStateWithLifecycle()
    val lists by app.blocker.fetchedAt.collectAsStateWithLifecycle()
    val h24 = remember { DateFormat.is24HourFormat(context) }
    val browser = LocalUriHandler.current
    val now = LocalNow.current
    var asking by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf<TimeOf?>(null) }

    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { messages.tell(if (write(context, uri, app.news.backup())) "Backup saved" else "Could not save the backup") }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = read(context, uri)
            val before = app.news.backup()
            when {
                text == null -> messages.tell("Could not read that file")
                !app.news.restore(text) -> messages.tell("That is not a Scoop backup")
                else -> {
                    app.refresh(false)
                    if (messages.tell("Backup restored", "Undo")) { app.news.restore(before); app.refresh(false) }
                }
            }
        }
    }
    val saveFeeds = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-opml")) { uri ->
        if (uri != null) scope.launch { messages.tell(if (write(context, uri, Opml.write(app.news.sources().filter { app.news.isOn(it) }))) "Feeds saved" else "Could not save the feeds") }
    }
    val openFeeds = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val feeds = read(context, uri)?.let(Opml::read).orEmpty()
            if (feeds.isEmpty()) { messages.tell("There are no feeds in that file"); return@launch }
            messages.tell("${feeds.size} feeds found, one moment")
            val added = feeds.count { (name, url) -> app.news.addFeed(url, name).isSuccess }
            app.refresh(false)
            messages.tell("$added of ${feeds.size} feeds added")
        }
    }
    val version = remember {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    val notify = rememberNotify(messages)
    val there by app.briefer.pen.there.collectAsStateWithLifecycle()
    // Someone may come back from Tritomite with a model.
    LifecycleResumeEffect(app) { val look = scope.launch { app.briefer.pen.look() }; onPauseOrDispose { look.cancel() } }
    val actions = SettingsActions(
        change = app::prefs,
        reset = { asking = true },
        backUp = { saveFile.launch("scoop-${LocalDate.now()}.json") },
        // Some file managers do not know a backup is JSON, so it asks for any file.
        restore = { openFile.launch(arrayOf("*/*")) },
        exportFeeds = { saveFeeds.launch("scoop.opml") },
        importFeeds = { openFeeds.launch(arrayOf("*/*")) },
        pick = { picking = it }, notify = notify,
        browse = { url -> runCatching { browser.openUri(url) }.onFailure { app.say("No app can open $url") } },
        sounds = { runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
        sample = {
            val notice = Notices.briefing(app.news.edition.value, app.briefer.digest.value)
            if (notice == null) app.say("There is no news to tell yet") else Notifier(context).show(notice)
        },
        widget = { if (!Widgets.offer(context)) app.say(BY_HAND) },
        biggest = { if (!Widgets.offer(context, BiggestReceiver::class.java)) app.say(BY_HAND) },
        sources = go.sources,
        hidden = go.hidden,
        tritomite = { runCatching { context.startActivity(app.briefer.pen.opening()) }.onFailure { app.say("No app can open that page") } },
        lists = { scope.launch { messages.tell(if (app.blocker.update(app.clock(), force = true)) "The filter lists are up to date" else "Could not fetch the filter lists") } },
        forget = {
            val before = app.news.state.value.taste
            app.news.update { copy(taste = emptyMap()) }
            app.sort()
            app.say("What the app had learned is gone", "Undo") { app.news.update { copy(taste = before) }; app.sort() }
        },
    )
    content(settingsPages(state.prefs, actions, h24, version, if (status.at == 0L) "Not yet" else ago(status.at, now), if (lists == 0L) "The ones that came with the app" else "Fetched: ${ago(lists, now)}", Taste.liked(state.taste), there, app.briefer.pen.name))

    picking?.let { t -> TimeDialog(t.title, t.of(state.prefs), h24, onClose = { picking = null }) { m -> app.prefs { t.set(this, m) }; picking = null } }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
        title = { Text("Reset settings?") },
        text = { Text("Puts every setting back to its default. What you follow and saved stays.") },
        confirmButton = { TextButton({ app.prefs { UiPrefs() }; asking = false }, shapes = ButtonDefaults.shapes()) { Text("Reset") } },
        dismissButton = { TextButton({ asking = false }, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, minutes: Int, h24: Boolean, onClose: () -> Unit, onDone: (Int) -> Unit) {
    val time = rememberTimePickerState(minutes / 60, minutes % 60, h24)
    TimePickerDialog(
        onDismissRequest = onClose,
        title = { Text(title, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 20.dp)) },
        confirmButton = { TextButton({ onDone(time.hour * 60 + time.minute) }, shapes = ButtonDefaults.shapes()) { Text("Set") } },
        dismissButton = { TextButton(onClose, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    ) {
        // A phone held sideways has no room for the dial.
        BoxWithConstraints { if (maxHeight >= TimePickerDialogDefaults.MinHeightForTimePicker) TimePicker(time) else TimeInput(time) }
    }
}

private suspend fun write(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    // "wt" empties a file that is being replaced, so nothing of a longer one is left at its end.
    runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) } }.isSuccess
}

/** The text of the file, or null when it cannot be read or is far too large to be a backup. */
private suspend fun read(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)!!.use { stream ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (out.size() <= LIMIT) {
                val n = stream.read(buffer)
                if (n < 0) return@use out.toByteArray().decodeToString()
                out.write(buffer, 0, n)
            }
            null
        }
    }.getOrNull()
}

private const val LIMIT = 4_000_000

private const val BY_HAND = "Hold an empty spot on your home screen and pick “Widgets”"
