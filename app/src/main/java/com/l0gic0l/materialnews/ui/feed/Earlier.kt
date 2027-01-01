package com.l0gic0l.materialnews.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.brief.Day
import com.l0gic0l.materialnews.news.Taste
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.dayBefore
import com.l0gic0l.materialnews.ui.expressive.SectionTitle
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.story.LocalNow
import com.l0gic0l.materialnews.ui.story.StoryRow
import java.time.Instant
import java.time.ZoneId

private fun today(now: Long) = Instant.ofEpochSecond(now).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/** The briefings before today's, without what was hidden since. */
@Composable
internal fun rememberEarlier(app: Model): List<Day> {
    val days by app.briefer.days.collectAsStateWithLifecycle()
    val state by app.news.state.collectAsStateWithLifecycle()
    val today = today(LocalNow.current)
    return remember(days, today, state.hidden, state.muted) {
        val unwanted = Taste.unwanted(state)
        days.filter { it.day < today }.map { d -> d.copy(notes = d.notes.filterNot { unwanted(it.story) }) }.filter { it.notes.isNotEmpty() }
    }
}

/** What was in the briefing on each of the last days. */
@Composable
fun EarlierScreen(app: Model, onBack: () -> Unit) {
    val days = rememberEarlier(app)
    val state by app.news.state.collectAsStateWithLifecycle()
    val digest by app.briefer.digest.collectAsStateWithLifecycle()
    val written = state.prefs.written
    val today = today(LocalNow.current)
    PageScaffold("Yesterday and before", onBack, subtitle = "Your briefings of the last seven days") { m ->
        if (days.isEmpty()) Empty("Nothing yet", "From tomorrow on, today's briefing is here.", Icons.Rounded.History, m)
        else CardGrid(m) {
            for (d in days) part("day ${d.day}") {
                val name = dayBefore(d.day, today)
                Column {
                    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle(name, Modifier.weight(1f))
                        IconButton({ app.listenTo(if (written) d.notes else d.notes.map { it.copy(text = "") }) }) { Icon(Icons.Rounded.Headphones, "Listen to $name", tint = MaterialTheme.colorScheme.primary) }
                    }
                    Stack(d.notes.withIndex().toList()) { (i, n), shape -> StoryRow(n.story, shape, number = i + 1, told = n.text.takeIf { written && it.isNotEmpty() }) }
                }
            }
            if (written && days.any { d -> d.notes.any { it.text.isNotEmpty() } }) across("by") { ToldBy(digest.by) }
        }
    }
}
