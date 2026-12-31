package com.l0gic0l.materialnews.ui.feed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.components.PageTabs
import com.l0gic0l.materialnews.ui.expressive.TabPages

/** What was put aside, and what was read. */
@Composable
fun SavedScreen(app: Model) {
    val state by app.news.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    PageScaffold("Saved", onBack = null, actions = {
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
