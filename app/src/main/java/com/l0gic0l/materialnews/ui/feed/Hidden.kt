@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.news.Grouping
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.theme.corner

/** The words and the publishers whose stories are never shown, and the way back for each. */
@Composable
fun HiddenScreen(app: Model, onBack: () -> Unit) {
    val state by app.news.state.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    PageScaffold("Hidden", onBack, subtitle = "Stories you never want to see", floating = { ExtendedFloatingActionButton({ adding = true }) { Icon(Icons.Rounded.Add, null); Text("Hide words", Modifier.padding(start = 8.dp)) } }) { m ->
        if (state.hidden.isEmpty() && state.muted.isEmpty()) Empty("Nothing is hidden", "Hide a subject by its words, or a publisher in the menu of one of its stories. Searching for hidden words still finds them.", Icons.Rounded.Block, m)
        else CardGrid(m) {
            if (state.hidden.isNotEmpty()) item("words") { Shown("Words", state.hidden, Icons.Rounded.Block) { app.news.unhide(it); app.sort() } }
            if (state.muted.isNotEmpty()) item("publishers") { Shown("Publishers", state.muted.sorted(), Icons.Rounded.Newspaper) { app.news.mute(it, false); app.refresh(false) } }
        }
    }
    if (adding) HideDialog("", { adding = false }) { adding = false; app.hide(it) }
}

@Composable
private fun Shown(title: String, all: List<String>, icon: ImageVector, onShow: (String) -> Unit) {
    Column {
        SectionTitle(title, Modifier.padding(bottom = 8.dp))
        Stack(all) { name, shape ->
            Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    TextButton({ onShow(name) }, shapes = ButtonDefaults.shapes()) { Text("Show again") }
                }
            }
        }
    }
}

/** The words of a [headline] that say what it is about, names first. */
internal fun tellingWords(headline: String): List<String> {
    val all = headline.split(Regex("[^\\p{L}\\p{N}'’-]+")).map { it.removeSuffix("'s").removeSuffix("’s").trim('\'', '’', '-') }.filter { it.length > 2 && Grouping.words(it).isNotEmpty() }.distinctBy { it.lowercase() }
    // The first word has a capital letter in any case.
    return all.sortedByDescending { it.first().isUpperCase() && it != all.first() }.take(10)
}

/** Asks for words whose stories are to be hidden, with those of a [headline] to choose from. */
@Composable
fun HideDialog(headline: String, onClose: () -> Unit, onDone: (String) -> Unit) {
    var words by rememberSaveable { mutableStateOf("") }
    fun done() { if (words.isNotBlank()) onDone(words) }
    AlertDialog(
        onClose, icon = { Icon(Icons.Rounded.Block, null) }, title = { Text("Hide stories about") }, text = { HiddenWords(words, headline, { words = it }, ::done) },
        confirmButton = { TextButton(::done, enabled = words.isNotBlank(), shapes = ButtonDefaults.shapes()) { Text("Hide") } },
        dismissButton = { TextButton(onClose, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}

/** The [words] to type, and those of the [headline] to touch. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HiddenWords(words: String, headline: String, onWords: (String) -> Unit, onDone: () -> Unit) {
    val offered = remember(headline) { tellingWords(headline) }
    val chosen = words.split(' ').filter { it.isNotEmpty() }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            words, onWords, Modifier.fillMaxWidth(), label = { Text("One word or a few") }, singleLine = true, shape = corner(16.dp),
            supportingText = { Text(if (chosen.size > 1) "Only stories that have all of these words" else "Every story that has this word") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onDone() }),
        )
        if (offered.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (w in offered) { val on = w in chosen; FilterChip(on, { onWords((if (on) chosen - w else chosen + w).joinToString(" ")) }, { Text(w) }) }
        }
    }
}
