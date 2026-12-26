package com.l0gic0l.materialnews.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.data.TopBar
import com.l0gic0l.materialnews.ui.effects.LocalSharedBackdrop
import com.l0gic0l.materialnews.ui.effects.PageBackdrop
import com.l0gic0l.materialnews.ui.effects.rememberParticleState
import com.l0gic0l.materialnews.ui.theme.LocalCorners
import com.l0gic0l.materialnews.ui.theme.LocalPrefs
import com.l0gic0l.materialnews.ui.theme.corner

/** True where there is height to spare for a large title: not on a phone held sideways. */
@Composable
internal fun roomForLargeTitle(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= 600.dp

/** How much of the page shows through a floating bar: enough to see that it goes on, and not so much that it is hard to read. */
private const val SOLID = 0.88f

/** The color of a bar that floats over a page. */
val floatingColor: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = SOLID)

/** The corners of a bar that floats over a page: half of its height, so that it is a pill. */
val floatingShape: Shape @Composable get() = corner(32.dp)

/**
 * The bar at the top of a page. At [fill] 0 there is nothing but what is on it, and as [fill] goes to 1 its background
 * appears: across the whole width, with corners that curve down into the page as if it slid under, or as a floating pill.
 */
@Composable
internal fun PageTop(fill: () -> Float, bar: @Composable () -> Unit) {
    if (LocalPrefs.current.topBar == TopBar.FLOATING) {
        val edge = MaterialTheme.colorScheme.background
        val color = floatingColor
        Box(
            Modifier.fillMaxWidth().drawBehind { drawRect(Brush.verticalGradient(listOf(edge, edge.copy(alpha = 0f))), alpha = fill().coerceIn(0f, 1f)) }
                .windowInsetsPadding(appBarInsets).padding(horizontal = 8.dp, vertical = 4.dp),
        ) { Column(Modifier.clip(floatingShape).drawBehind { drawRect(color, alpha = fill().coerceIn(0f, 1f)) }) { bar() } }
    } else {
        val color = MaterialTheme.colorScheme.surfaceContainerHigh
        val round = 28.dp * LocalCorners.current
        Column(Modifier.fillMaxWidth().drawWithCache {
            val path = barWithInvertedCorners(size, round.toPx())
            onDrawBehind { drawPath(path, color, alpha = fill().coerceIn(0f, 1f)) }
        }.windowInsetsPadding(appBarInsets)) { bar() }
    }
}

/** A bar of [size] and, below its two ends, what is left of a square of [r] when a rounded page is cut out of it. */
private fun barWithInvertedCorners(size: Size, r: Float) = Path().apply {
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height + r)
    if (r > 0f) arcTo(Rect(size.width - 2 * r, size.height, size.width, size.height + 2 * r), 0f, -90f, false)
    lineTo(r, size.height)
    if (r > 0f) arcTo(Rect(0f, size.height, 2 * r, size.height + 2 * r), -90f, -90f, false)
    close()
}

/**
 * A screen with a back arrow, unless [onBack] is null, and a large title that shrinks into the bar as the page
 * scrolls under it. [actions] sit at the end of the bar and [tabs] below it. A [floating] button stays where it is.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageScaffold(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    tabs: (@Composable () -> Unit)? = null,
    floating: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val large = roomForLargeTitle()
    val behaviour = if (large) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()
    val clear = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
    val under by animateFloatAsState(if (behaviour.state.overlappedFraction > 0.01f) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "under")
    val back: @Composable () -> Unit = { if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
    Scaffold(
        modifier = Modifier.nestedScroll(behaviour.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.union(WindowInsets.navigationBars.add(WindowInsets(bottom = LocalBarBelow.current))),
        floatingActionButton = floating,
        topBar = {
            PageTop({ if (large) behaviour.state.collapsedFraction else under }) {
                val name: @Composable () -> Unit = { Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                if (large) MediumFlexibleTopAppBar(name, subtitle = subtitle?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } }, navigationIcon = back, actions = actions, windowInsets = WindowInsets(0), colors = clear, scrollBehavior = behaviour)
                else TopAppBar(name, navigationIcon = back, actions = actions, windowInsets = WindowInsets(0), colors = clear, scrollBehavior = behaviour)
                tabs?.invoke()
            }
        },
    ) { padding ->
        Box {
            val shared = LocalSharedBackdrop.current
            if (shared != null) Spacer(Modifier.fillMaxSize().clipToBounds().drawBehind { val at = shared.at(); translate(-at.x, -at.y) { drawLayer(shared.layer) } })
            else PageBackdrop(LocalPrefs.current.backdrop, rememberParticleState(), Modifier.fillMaxSize())
            UnderBars(padding, content)
        }
    }
}

/** The tabs of a page. The open one has the main colour and the others step back; more than three scroll sideways, without their [icons]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageTabs(names: List<String>, selected: Int, icons: List<ImageVector?> = emptyList(), onSelect: (Int) -> Unit) {
    val many = names.size > 3
    val tabs: @Composable () -> Unit = {
        names.forEachIndexed { i, name ->
            Tab(
                selected = selected == i,
                onClick = { onSelect(i) },
                text = { Text(name, maxLines = 1) },
                icon = icons.getOrNull(i)?.takeIf { !many }?.let { { Icon(it, contentDescription = null) } },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (many) PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp, containerColor = Color.Transparent, divider = {}, tabs = tabs) else PrimaryTabRow(selectedTabIndex = selected, containerColor = Color.Transparent, divider = {}, tabs = tabs)
}

/** The scrolling column a tool's cards sit in; centred and width-limited on big screens. */
@Composable
internal fun PageColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LocalBarAbove.current).padding(bottom = barRoom), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) { content() }
    }
}
