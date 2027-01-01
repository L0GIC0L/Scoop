package com.l0gic0l.materialnews.ui.feed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Hit
import com.l0gic0l.materialnews.news.Kept
import com.l0gic0l.materialnews.news.find
import com.l0gic0l.materialnews.ui.components.SearchBar
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.components.UnderBars
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.story.StoryRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.components.PageTabs
import com.l0gic0l.materialnews.ui.expressive.TabPages

/** What was put aside, and what was read. */
@Composable
fun SavedScreen(app: Model) {
    val state by app.news.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var words by rememberSaveable { mutableStateOf<String?>(null) }
    words?.let { w -> FindAgain(app, w, { words = it }) { words = null }; return }
    PageScaffold("Saved", onBack = null, actions = {
        if (state.saved.isNotEmpty() || state.history.isNotEmpty()) IconButton({ words = "" }) { Icon(Icons.Rounded.Search, "Search what you saved and read") }
        if (tab == 0 && state.saved.isNotEmpty()) IconButton(app::listenToSaved) { Icon(Icons.Rounded.Headphones, "Listen to all of them") }
        if (tab == 1 && state.history.isNotEmpty()) IconButton({
            val before = state.history
            app.news.update { copy(history = emptyList()) }
            app.say("History cleared", "Undo") { app.news.update { copy(history = before) } }
        }) { Icon(Icons.Rounded.DeleteSweep, "Clear history") }
    }, tabs = { PageTabs(listOf("Read later", "History"), tab, listOf(Icons.Rounded.Bookmarks, Icons.Rounded.History)) { tab = it } }) { m ->
            TabPages(tab, m) { t ->
                val stories = remember(state, t) { (if (t == 0) state.saved else state.history.map { it.story }).map { Cluster(listOf(it)) } }
                when {
                    stories.isNotEmpty() -> CardGrid { cards(stories) }
                    t == 0 -> Empty("Nothing saved yet", "Touch the bookmark of a story. Its text is kept on the phone, to be read without a connection.", Icons.Rounded.Bookmarks)
                    else -> Empty("Nothing read yet", "What you open is listed here, on this phone only.", Icons.Rounded.History)
                }
            }
    }
}

/** Looks for [words] in the titles and the texts of everything that was saved or read. */
@Composable
private fun FindAgain(app: Model, words: String, onChange: (String) -> Unit, onClose: () -> Unit) {
    var kept by remember { mutableStateOf<List<Kept>?>(null) }
    var hits by remember { mutableStateOf<List<Hit>?>(null) }
    LaunchedEffect(Unit) { kept = app.news.kept() }
    LaunchedEffect(words, kept) {
        val all = kept ?: return@LaunchedEffect
        delay(150)
        hits = withContext(Dispatchers.Default) { all.find(words) }
    }
    BackHandler(onBack = onClose)
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing, topBar = { SearchBar(words, "Words you remember", onChange, onClose) }) { padding -> UnderBars(padding) { m ->
        val found = hits
        when {
            words.isBlank() -> Empty("Find it again", "Looks through the titles and texts of everything you saved and read. All of it is on this phone.", Icons.Rounded.Search, m)
            found == null -> Loading(m.padding(48.dp))
            found.isEmpty() -> Empty("Nothing found", "Try fewer or other words. Of stories you read before this version, only the headlines are kept.", Icons.Rounded.SearchOff, m)
            else -> CardGrid(m) {
                for ((saved, name) in listOf(true to "Read later", false to "History")) {
                    val own = found.filter { it.saved == saved }.take(50)
                    if (own.isNotEmpty()) across(name) {
                        Column {
                            SectionTitle(name, Modifier.padding(bottom = 8.dp))
                            Stack(own) { h, shape -> StoryRow(h.story, shape, told = h.around) }
                        }
                    }
                }
            }
        }
    } }
}
