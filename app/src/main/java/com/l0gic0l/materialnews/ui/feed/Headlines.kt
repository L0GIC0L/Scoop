package com.l0gic0l.materialnews.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.components.PageScaffold
import com.l0gic0l.materialnews.ui.components.PageTabs
import kotlinx.coroutines.launch

/** The sections, the same for everyone. */
@Composable
fun HeadlinesScreen(app: Model, go: Ways) {
    val edition by app.news.edition.collectAsStateWithLifecycle()
    val status by app.news.status.collectAsStateWithLifecycle()
    val pager = rememberPagerState { Topic.entries.size }
    val scope = rememberCoroutineScope()
    PageScaffold("Headlines", onBack = null, actions = { IconButton(go.search) { Icon(Icons.Rounded.Search, "Search") } }) { m ->
        Column(m) {
            PageTabs(Topic.entries.map { it.label }, pager.currentPage) { scope.launch { pager.animateScrollToPage(it) } }
            HorizontalPager(pager, key = { Topic.entries[it] }) { i ->
                val clusters = edition.topics[Topic.entries[i]].orEmpty()
                Refreshing(status.loading, { app.refresh() }) {
                    when {
                        clusters.isNotEmpty() -> CardGrid { cards(clusters.take(80), firstLarge = true) }
                        status.problem != null -> Empty("No news yet", status.problem.orEmpty(), Icons.Rounded.CloudOff, action = "Try again") { app.refresh() }
                        status.loading || status.at == 0L -> Loading()
                        else -> Empty("Nothing here", "None of your publishers has a feed for ${Topic.entries[i].label}.", Icons.Rounded.Newspaper, action = "Choose publishers", onAction = go.sources)
                    }
                }
            }
        }
    }
}
