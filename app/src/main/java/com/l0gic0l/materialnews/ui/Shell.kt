@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui

import android.content.pm.ActivityInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.l0gic0l.materialnews.data.OpenIn
import com.l0gic0l.materialnews.data.Paper
import com.l0gic0l.materialnews.data.Pictures
import com.l0gic0l.materialnews.data.ScreenLock
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Links
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.ui.adaptive.Fold
import com.l0gic0l.materialnews.ui.adaptive.LocalFold
import com.l0gic0l.materialnews.ui.adaptive.LocalRoom
import com.l0gic0l.materialnews.ui.adaptive.LocalScreenSettled
import com.l0gic0l.materialnews.ui.adaptive.Room
import com.l0gic0l.materialnews.ui.adaptive.rememberFold
import com.l0gic0l.materialnews.ui.adaptive.roomFor
import com.l0gic0l.materialnews.ui.adaptive.splitAt
import com.l0gic0l.materialnews.ui.components.LocalBarBelow
import com.l0gic0l.materialnews.ui.components.floatingColor
import com.l0gic0l.materialnews.ui.components.floatingShape
import com.l0gic0l.materialnews.ui.effects.LocalSharedBackdrop
import com.l0gic0l.materialnews.ui.effects.PageBackdrop
import com.l0gic0l.materialnews.ui.effects.SharedBackdrop
import com.l0gic0l.materialnews.ui.effects.rememberParticleState
import com.l0gic0l.materialnews.ui.feed.CoverageScreen
import com.l0gic0l.materialnews.ui.feed.EarlierScreen
import com.l0gic0l.materialnews.ui.feed.Empty
import com.l0gic0l.materialnews.ui.feed.FollowingScreen
import com.l0gic0l.materialnews.ui.feed.ForYouScreen
import com.l0gic0l.materialnews.ui.feed.HeadlinesScreen
import com.l0gic0l.materialnews.ui.feed.HiddenScreen
import com.l0gic0l.materialnews.ui.feed.HideDialog
import com.l0gic0l.materialnews.ui.feed.SavedScreen
import com.l0gic0l.materialnews.ui.feed.SearchScreen
import com.l0gic0l.materialnews.ui.feed.SourceScreen
import com.l0gic0l.materialnews.ui.feed.SourcesScreen
import com.l0gic0l.materialnews.ui.feed.TopicScreen
import com.l0gic0l.materialnews.ui.feed.Ways
import com.l0gic0l.materialnews.ui.listen.NowReading
import com.l0gic0l.materialnews.ui.listen.READING_BAR
import com.l0gic0l.materialnews.ui.motion.AnimationSpeed
import com.l0gic0l.materialnews.ui.motion.ScreenMotion
import com.l0gic0l.materialnews.ui.motion.rememberScreenMotion
import com.l0gic0l.materialnews.ui.motion.roundedOnTheWayBack
import com.l0gic0l.materialnews.ui.read.ReaderPane
import com.l0gic0l.materialnews.ui.settings.SettingsPageScreen
import com.l0gic0l.materialnews.ui.settings.SettingsScreen
import com.l0gic0l.materialnews.ui.story.LocalMarks
import com.l0gic0l.materialnews.ui.story.LocalNow
import com.l0gic0l.materialnews.ui.story.LocalPictures
import com.l0gic0l.materialnews.ui.story.LocalStories
import com.l0gic0l.materialnews.ui.story.Marks
import com.l0gic0l.materialnews.ui.story.StoryActions
import com.l0gic0l.materialnews.ui.story.StoryMenu
import com.l0gic0l.materialnews.ui.theme.LocalCorners
import com.l0gic0l.materialnews.ui.theme.LocalDark
import com.l0gic0l.materialnews.ui.theme.NewsTheme
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.launch

/** The four places in the app. A story opens over them, or beside them where there is room. */
internal enum class Spot(val label: String, val icon: ImageVector, val chosen: ImageVector, val route: String) {
    FOR_YOU("For you", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome, "home"),
    HEADLINES("Headlines", Icons.Outlined.Public, Icons.Rounded.Public, "headlines"),
    FOLLOWING("Following", Icons.Outlined.StarBorder, Icons.Rounded.Star, "following"),
    SAVED("Saved", Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmarks, "saved"),
}

/** What the app was opened for, by a notification, a widget, a shortcut or another app that shares an address. */
data class Opening(val story: String? = null, val screen: String? = null)

/** The whole app. [opening] is what it was opened for, until that has been done. */
@Composable
fun Shell(app: Model, opening: MutableState<Opening?>, fold: Fold = rememberFold()) {
    val state by app.news.state.collectAsStateWithLifecycle()
    val prefs = state.prefs
    val reading by app.reading.collectAsStateWithLifecycle()
    SideEffect { AnimationSpeed.user = prefs.motionSpeed.factor }
    val now by produceState(app.clock()) { while (true) { delay(30_000); value = app.clock() } }
    val marks = remember(state.history, state.saved, reading) { Marks(state.history.map { it.story.url }.toSet(), state.saved.map { it.url }.toSet()) }
    NewsTheme(prefs) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            // Beside another app there can be less room than on any phone. Then everything is drawn smaller, so that all of it fits.
            val density = LocalDensity.current
            val smaller = if (maxWidth < NARROWEST) Density(density.density * (maxWidth / NARROWEST), density.fontScale) else density
            CompositionLocalProvider(
                LocalDensity provides smaller, LocalFold provides fold, LocalRoom provides roomFor(maxWidth, maxHeight, fold), LocalNow provides now, LocalMarks provides marks, LocalPictures provides picturesAllowed(prefs.pictures),
            ) {
                Frame(app, prefs, opening)
            }
        }
    }
}

/** The floating bar with the room around it. */
private val BAR = 80.dp
private val NARROWEST = 320.dp

/** What the menu of a story is open for. */
private class Asked(val story: Story, val cluster: Cluster?)

@Composable
private fun Frame(app: Model, prefs: UiPrefs, opening: MutableState<Opening?>) {
    val room = LocalRoom.current
    val nav = rememberNavController()
    val here = nav.currentBackStackEntryAsState().value
    val route = here?.destination?.route
    var spot by rememberSaveable { mutableStateOf(Spot.FOR_YOU) }
    LaunchedEffect(route) { Spot.entries.firstOrNull { it.route == route }?.let { spot = it } }
    val reading by app.reading.collectAsStateWithLifecycle()
    val air by app.radio.air.collectAsStateWithLifecycle()
    val radioProblem by app.radio.problem.collectAsStateWithLifecycle()
    LaunchedEffect(radioProblem) { radioProblem?.let { app.radio.heard(); app.say(it) } }
    // The story that is leaving is still to be seen on its way out.
    var last by remember { mutableStateOf<Story?>(null) }
    SideEffect { reading?.let { last = it } }
    var asked by remember { mutableStateOf<Asked?>(null) }
    // The story whose words are to choose from, for stories never to be shown.
    var hiding by remember { mutableStateOf<Story?>(null) }
    // Beside each other, what was opened last goes first on back: a page that was opened since the story was, and then the story.
    val openedOn = remember(reading?.url) { here?.id }
    val later = here != null && here.id != openedOn && route !in TABS
    val messages = remember { SnackbarHostState() }
    val motion = rememberScreenMotion()
    val browser = LocalUriHandler.current
    val pair = room.pair

    fun read(story: Story) {
        if (prefs.openIn == OpenIn.BROWSER) { app.news.open(story); runCatching { browser.openUri(story.url) }.onFailure { app.say("No app can open this") } } else app.read(story)
    }
    fun show(to: String) { if (!pair) app.close(); nav.navigate(to) { launchSingleTop = true } }
    fun open(s: Spot, afresh: Boolean = false) {
        val again = s == spot
        if (!pair) app.close()
        spot = s
        nav.toTab(s.route, again, afresh)
    }
    val notify by rememberUpdatedState(rememberNotify(messages))
    val go = remember(nav, pair) { Ways({ show("search") }, { show("settings") }, { show("topic/${Uri.encode(it)}") }, { show("source/${Uri.encode(it)}") }, { show("sources") }, { show("hidden") }, { show("earlier") }) { notify(it) } }
    val cover = { c: Cluster -> app.cover(c); show("coverage") }
    val stories = StoryActions(::read, { s, c -> asked = Asked(s, c) }, app::save, cover)

    LaunchedEffect(opening.value) {
        val o = opening.value ?: return@LaunchedEffect
        opening.value = null
        o.story?.let { url ->
            val known = app.news.edition.value.all.asSequence().flatMap { it.stories }.plus(app.news.state.value.saved).firstOrNull { it.url == url }
            read(known ?: Story(url, "", Links.host(url), at = app.clock()))
        }
        when (o.screen) { "search", "hidden" -> show(o.screen); null -> {}; else -> Spot.entries.firstOrNull { it.route == o.screen }?.let { open(it, afresh = true) } }
    }
    LaunchedEffect(Unit) { for (m in app.messages.produceIn(this)) launch { if (messages.tell(m.text, m.action)) m.then() } }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(app, owner) { owner.repeatOnLifecycle(Lifecycle.State.STARTED) { while (true) { app.news.refresh(); app.briefer.daily(); app.briefer.weekly(); delay(15 * 60_000L) } } }

    // Only a phone held sideways has the places at its side.
    val rail = room == Room.RAIL
    val dark = LocalDark.current
    val paper = reading != null && !pair && when (prefs.paper) { Paper.THEME -> dark; Paper.WHITE, Paper.SEPIA -> false; Paper.GRAY, Paper.BLACK -> true }
    Window(prefs, white = if (reading != null && !pair) paper else dark, awake = prefs.keepScreenOn && reading != null)

    // Only beside its story a card is marked as the open one. Below a story it would change its color on the way back.
    val marks = LocalMarks.current.let { m -> remember(m, reading, pair) { Marks(m.read, m.saved, reading?.url?.takeIf { pair }) } }
    val backdrop = rememberGraphicsLayer()
    var start by remember { mutableStateOf(Offset.Zero) }
    val shared = remember(rail, pair) { if (rail || pair) SharedBackdrop(backdrop) { Offset(start.x, 0f) } else null }
    // One background for the whole window, which stays as it is when a page makes room for a story or for the rail. The pages
    // show their part of it, as they have to be solid while they move.
    if (shared != null) PageBackdrop(prefs.backdrop, rememberParticleState(), Modifier.fillMaxSize().drawWithContent { backdrop.record { this@drawWithContent.drawContent() }; drawLayer(backdrop) })
    // Text that lies on no card would be black in the dark too.
    CompositionLocalProvider(LocalStories provides stories, LocalMarks provides marks, LocalSharedBackdrop provides shared, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Around(rail = {
            if (rail) NavigationRail(containerColor = Color.Transparent) {
                Spacer(Modifier.weight(1f))
                for (s in Spot.entries) NavigationRailItem(s == spot, { open(s) }, { SpotIcon(s, s == spot) }, label = { Text(s.label) })
                Spacer(Modifier.weight(1f))
            }
        }) {
            val taken = if (rail) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)) else Modifier
            Box(Modifier.fillMaxSize().then(taken).onPlaced { start = it.positionInParent() }) {
                Halves(reading != null, pair && later, app::close, motion, pages = { m, visible ->
                    CompositionLocalProvider(LocalBarBelow provides (if (rail) 0.dp else BAR) + if (air != null) READING_BAR else 0.dp) {
                        Box(m) {
                            Pages(nav, motion) {
                                screen("home", motion) { ForYouScreen(app, go) }
                                screen("headlines", motion) { HeadlinesScreen(app, go) }
                                screen("following", motion) { FollowingScreen(app, go) }
                                screen("saved", motion) { SavedScreen(app) }
                                screen("search", motion) { e -> SearchScreen(app, go) { if (e.resumed) nav.popBackStack() } }
                                screen("topic/{words}", motion) { e -> TopicScreen(app, e.arguments?.getString("words").orEmpty()) { if (e.resumed) nav.popBackStack() } }
                                screen("source/{id}", motion) { e -> SourceScreen(app, e.arguments?.getString("id").orEmpty()) { if (e.resumed) nav.popBackStack() } }
                                screen("sources", motion) { e -> SourcesScreen(app, go) { if (e.resumed) nav.popBackStack() } }
                                screen("earlier", motion) { e -> EarlierScreen(app) { if (e.resumed) nav.popBackStack() } }
                                screen("hidden", motion) { e -> HiddenScreen(app) { if (e.resumed) nav.popBackStack() } }
                                screen("coverage", motion) { e -> CoverageScreen(app) { if (e.resumed) nav.popBackStack() } }
                                screen("settings", motion) { e -> SettingsScreen(app, visible, messages, { if (e.resumed) nav.popBackStack() }, go) { id -> if (e.resumed) nav.navigate("settings/$id") } }
                                screen("settings/{id}", motion) { e -> SettingsPageScreen(app, e.arguments?.getString("id").orEmpty(), messages, go) { if (e.resumed) nav.popBackStack() } }
                            }
                            // It belongs to the pages, so a story lies over both.
                            Column(Modifier.align(Alignment.BottomCenter)) {
                                NowReading(app.radio, air, ::read, if (rail) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End)) else Modifier)
                                if (!rail) FloatingBottom(Modifier) { position ->
                                    for (s in Spot.entries) ShortNavigationBarItem(s == spot, { open(s) }, { SpotIcon(s, s == spot) }, { Text(s.label) }, iconPosition = position)
                                }
                            }
                        }
                    }
                }, reader = { m ->
                    val story = reading ?: last
                    // Beside the list a story is a panel in the color of the cards, from the top of the window to its bottom.
                    val scheme = MaterialTheme.colorScheme.let { if (pair) it.copy(surface = it.surfaceContainer, background = it.surfaceContainer) else it }
                    MaterialTheme(scheme, MaterialTheme.motionScheme) {
                        Box(m.background(scheme.background)) {
                            if (story != null) key(story.url) { ReaderPane(app, story, app::close) }
                        }
                    }
                })
                SnackbarHost(messages, Modifier.align(Alignment.BottomCenter).padding(bottom = if (reading != null && !pair) 0.dp else (if (rail) 0.dp else BAR) + if (air != null) READING_BAR else 0.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)))
            }
        }
        asked?.let { a -> StoryMenu(app, a.story, a.cluster, go.source, cover, { hiding = it }) { asked = null } }
        hiding?.let { s -> HideDialog(s.title, { hiding = null }) { hiding = null; app.hide(it) } }
    }
}

/** Whether the connection is one that pictures may use. */
@Composable
private fun picturesAllowed(choice: Pictures): Boolean {
    if (choice != Pictures.WIFI) return choice == Pictures.ALWAYS
    val phone = LocalContext.current.getSystemService(ConnectivityManager::class.java)
    var free by remember { mutableStateOf(!phone.isActiveNetworkMetered) }
    DisposableEffect(phone) {
        val watch = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, now: NetworkCapabilities) { free = now.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) }
        }
        phone.registerDefaultNetworkCallback(watch)
        onDispose { phone.unregisterNetworkCallback(watch) }
    }
    return free
}

private val NavBackStackEntry.resumed get() = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

/** Opens a tab as it was left, or at its first page when it is touched [again] or opened [afresh] from outside the app. */
private fun NavController.toTab(route: String, again: Boolean, afresh: Boolean) {
    if (again && popBackStack(route, false)) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = !afresh
    }
}

/** The bar with the four places, a pill that floats over the end of the page. */
@Composable
private fun FloatingBottom(modifier: Modifier, items: @Composable (NavigationItemIconPosition) -> Unit) {
    val edge = MaterialTheme.colorScheme.background
    BoxWithConstraints(
        modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(edge.copy(alpha = 0f), edge)))
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val position = if (maxWidth < 520.dp) NavigationItemIconPosition.Top else NavigationItemIconPosition.Start
        ShortNavigationBar(Modifier.widthIn(max = 640.dp).clip(floatingShape), containerColor = floatingColor, windowInsets = WindowInsets(0)) { items(position) }
    }
}

/** The rail at the side, if there is one, and the app in what is left. The app stays the same one when that changes. */
@Composable
private fun Around(rail: @Composable () -> Unit, content: @Composable () -> Unit) {
    Layout(listOf(content, rail), Modifier.fillMaxSize()) { (main, ends), room ->
        val b = ends.firstOrNull()?.measure(room.copy(minWidth = 0, minHeight = 0))
        val left = b?.width ?: 0
        val m = main.first().measure(Constraints.fixed(room.maxWidth - left, room.maxHeight))
        layout(room.maxWidth, room.maxHeight) {
            m.place(left, 0)
            b?.place(0, 0)
        }
    }
}

/** An icon that does a small turn, or a hop, when it is chosen. */
@Composable
private fun SpotIcon(spot: Spot, chosen: Boolean) {
    val at by animateFloatAsState(if (chosen) 1f else 0f, MaterialTheme.motionScheme.slowSpatialSpec(), label = "spot")
    Icon(if (chosen) spot.chosen else spot.icon, null, Modifier.graphicsLayer {
        when (spot) {
            Spot.SAVED -> translationY = -8.dp.toPx() * at * (1 - at) * 4
            Spot.FOR_YOU -> rotationZ = 90 * at
            else -> { scaleX = 1 + 0.6f * at * (1 - at); scaleY = scaleX }
        }
    })
}

/**
 * The pages, and the reader over them or beside them. What is in the reader stays there while it leaves. Over the pages
 * it comes and goes like any other screen, see [ScreenMotion], and the back gesture takes it along with the finger.
 * Beside them it is a panel that slides in from the end, and back is not for it while a page was opened [later]. Without a story the pages have the whole window.
 */
@Composable
private fun Halves(open: Boolean, later: Boolean, onClose: () -> Unit, motion: ScreenMotion, pages: @Composable (Modifier, visible: Boolean) -> Unit, reader: @Composable (Modifier) -> Unit) {
    val room = LocalRoom.current
    val pair = room.pair
    var origin by remember { mutableStateOf<Offset?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        val (split, start) = when (room) {
            Room.BOOK -> splitAt(LocalFold.current?.hinge, origin, true, constraints.maxWidth)
            Room.PAIR -> minOf(constraints.maxWidth * 9 / 20, with(LocalDensity.current) { 560.dp.roundToPx() }).let { it to it }
            else -> constraints.maxWidth to 0
        }
        // When a story leaves, the pages take back their room at once, below it.
        val given = if (pair && !open) constraints.maxWidth else split
        val seek = remember { SeekableTransitionState(open) }
        // Whether the reader is on its way back, and not still coming.
        var back by remember { mutableStateOf(open) }
        LaunchedEffect(open) {
            if (seek.currentState != open || seek.targetState != open) seek.animateTo(open)
            back = open
        }
        val change = rememberTransition(seek, "reader")
        val slide by change.animateFloat({ motion.shrink }, label = "slide") { if (it) 1f else 0f }
        val fade by change.animateFloat({ if (back) ScreenMotion.fade else tween(200, 50) }, label = "fade") { if (it) 1f else 0f }
        val behind by change.animateFloat({ tween(if (back) 250 else 150) }, label = "behind") { if (it) 0f else 1f }
        val round = ScreenMotion.ROUND * LocalCorners.current
        val pagesOn = pair || !open || change.isRunning
        val readerOn = open || change.isRunning
        pages(
            Modifier.layout { it, _ ->
                val placed = it.measure(Constraints.fixed(given, constraints.maxHeight))
                layout(given, constraints.maxHeight) {
                    if (pagesOn) placed.placeWithLayer(0, 0) { if (!pair) { translationX = -size.width * ScreenMotion.BEHIND * slide; alpha = behind } }
                }
            }.then(if (pair && open) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End)) else Modifier),
            pair || !open,
        )
        // Set up when the story opens, so it goes before what the pages do on back. The web page in the reader comes after it, and goes first.
        val scope = rememberCoroutineScope()
        if (open) {
            PredictiveBackHandler(!later) { progress ->
                try {
                    progress.collect { seek.seekTo(it.progress * if (pair) ScreenMotion.HELD_BESIDE else ScreenMotion.HELD, false) }
                    onClose()
                } catch (e: CancellationException) {
                    scope.launch { seek.animateTo(true) }
                    throw e
                }
            }
        }
        if (readerOn) reader(
            Modifier.layout { it, _ ->
                val left = if (pair) start else 0
                val placed = it.measure(Constraints.fixed(constraints.maxWidth - left, constraints.maxHeight))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placed.placeWithLayer(left, 0) {
                        if (slide == 1f && fade == 1f) return@placeWithLayer
                        if (pair) {
                            // At rest its edge is straight, so that it closes with the bar and the background beside it. On its way it is a card.
                            val away = (1 - slide).coerceIn(0f, 1f)
                            translationX = size.width * away
                            val r = round * (away * 10).coerceAtMost(1f)
                            shape = RoundedCornerShape(topStart = r, bottomStart = r)
                            clip = true
                            return@placeWithLayer
                        }
                        alpha = fade
                        translationX = size.width * (1 - slide) * if (back) ScreenMotion.GOES else ScreenMotion.COMES
                        if (back) {
                            scaleX = 1 - (1 - ScreenMotion.SMALL) * (1 - slide)
                            scaleY = scaleX
                            shape = RoundedCornerShape(round * (1 - slide).coerceIn(0f, 1f))
                            clip = true
                        }
                    }
                }
            }.then(if (pair) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)) else Modifier),
        )
    }
}

/** From one tab to another is no way deeper into the app, so the new one only fades in, a little smaller at first. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs() = initialState.destination.route in TABS && targetState.destination.route in TABS
private val TABS = Spot.entries.map { it.route }

@Composable
private fun Pages(nav: NavHostController, motion: ScreenMotion, build: NavGraphBuilder.() -> Unit) {
    val come = fadeIn(tween(220, 60)) + scaleIn(tween(280, 60, LinearOutSlowInEasing), 0.96f)
    val go = fadeOut(tween(90))
    NavHost(
        nav, "home",
        // A solid background so screens never show through each other mid-transition.
        Modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = { if (betweenTabs()) come else motion.enter() },
        exitTransition = { if (betweenTabs()) go else motion.exit() },
        popEnterTransition = { if (betweenTabs()) come else motion.popEnter() },
        popExitTransition = { if (betweenTabs()) go else motion.popExit(initialState.id) },
        predictivePopEnterTransition = { if (betweenTabs()) come else motion.popEnter() },
        predictivePopExitTransition = { if (betweenTabs()) go else motion.popExit(initialState.id) },
        builder = build,
    )
}

/** A destination with the settled flag for fold layouts. */
private fun NavGraphBuilder.screen(route: String, motion: ScreenMotion, content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit) {
    composable(route) { entry ->
        val settled = transition.currentState == transition.targetState
        Box(Modifier.fillMaxSize().roundedOnTheWayBack(this, motion, entry.id)) {
            CompositionLocalProvider(LocalScreenSettled provides settled) { content(entry) }
        }
    }
}

/** What concerns the window itself: the color of the icons in the status bar, whether the screen may go dark, and which way up it is. */
@Composable
private fun Window(prefs: UiPrefs, white: Boolean, awake: Boolean) {
    val view = LocalView.current
    val dark = LocalDark.current
    val activity = LocalActivity.current
    SideEffect { view.keepScreenOn = awake }
    LaunchedEffect(activity, white, dark) {
        val window = activity?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).run { isAppearanceLightStatusBars = !white; isAppearanceLightNavigationBars = !dark }
    }
    LaunchedEffect(prefs.screenLock) {
        activity?.requestedOrientation = when (prefs.screenLock) {
            ScreenLock.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ScreenLock.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
            ScreenLock.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
        }
    }
}
