@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.feed

import com.l0gic0l.materialnews.ui.expressive.arriving
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.ui.components.ListRoom
import com.l0gic0l.materialnews.ui.components.LocalBarAbove
import com.l0gic0l.materialnews.ui.components.LocalBarBelow
import com.l0gic0l.materialnews.ui.components.barRoom
import com.l0gic0l.materialnews.ui.expressive.Badge
import com.l0gic0l.materialnews.ui.expressive.ShapeBadge
import com.l0gic0l.materialnews.ui.story.ClusterCard

/** Cards in as many columns as fit. */
@Composable
fun CardGrid(modifier: Modifier = Modifier, state: LazyStaggeredGridState = rememberLazyStaggeredGridState(), content: LazyStaggeredGridScope.() -> Unit) {
    val room = ListRoom(LocalBarAbove.current, side = 16.dp, top = 8.dp, bottom = 24.dp + barRoom)
    CompositionLocalProvider(LocalBarAbove provides PaddingValues()) { LazyVerticalStaggeredGrid(
        StaggeredGridCells.Adaptive(320.dp), modifier.fillMaxSize(), state,
        contentPadding = room, verticalItemSpacing = 12.dp, horizontalArrangement = Arrangement.spacedBy(12.dp), content = content,
    ) }
}

/** Something as wide as the page. */
fun LazyStaggeredGridScope.across(key: String, content: @Composable () -> Unit) = item(key, "across", StaggeredGridItemSpan.FullLine) { content() }

/** Part of a page that lies beside another one where there are two columns. */
fun LazyStaggeredGridScope.part(key: String, content: @Composable () -> Unit) = item(key, "across", StaggeredGridItemSpan.SingleLane) { content() }

fun LazyStaggeredGridScope.cards(clusters: List<Cluster>, firstLarge: Boolean = false) =
    itemsIndexed(clusters, key = { _, c -> c.id }, contentType = { _, c -> c.sources >= 3 }) { i, c -> ClusterCard(c, Modifier.animateItem().let { if (i < FIRST) it.arriving(i) else it }, large = firstLarge && i == 0) }

/** So many cards rise into place when a page opens. What a scroll brings is there at once. */
private const val FIRST = 8

/** Pull down to look for news. */
@Composable
fun Refreshing(loading: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(loading, onRefresh, modifier.fillMaxSize(), pull, indicator = { PullToRefreshDefaults.LoadingIndicator(pull, loading, Modifier.align(Alignment.TopCenter).padding(LocalBarAbove.current)) }) { content() }
}

/** What stands where nothing else can. */
@Composable
fun Empty(title: String, text: String, icon: ImageVector, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    BoxWithConstraints(modifier.fillMaxSize().padding(LocalBarAbove.current).padding(bottom = LocalBarBelow.current), contentAlignment = Alignment.Center) {
        // In a list the list scrolls, and a second one inside is not allowed.
        val scroll = if (constraints.hasBoundedHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(scroll.widthIn(max = 420.dp).fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ShapeBadge(icon, Badge.COOKIE, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, size = 96.dp)
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (action != null) Button(onAction, shapes = ButtonDefaults.shapes()) { Text(action) }
        }
    }
}

@Composable
fun Loading(modifier: Modifier = Modifier) = Box(modifier.fillMaxSize().padding(LocalBarAbove.current), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
