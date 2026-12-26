@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui

import android.content.pm.ActivityInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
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
import androidx.navigationevent.NavigationEvent
import com.l0gic0l.materialnews.data.OpenIn
import com.l0gic0l.materialnews.data.Paper
import com.l0gic0l.materialnews.data.Pictures
import com.l0gic0l.materialnews.data.ScreenLock
import com.l0gic0l.materialnews.data.ScreenTransition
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
import com.l0gic0l.materialnews.ui.components.LocalReachesBottom
import com.l0gic0l.materialnews.ui.feed.CoverageScreen
import com.l0gic0l.materialnews.ui.feed.Empty
import com.l0gic0l.materialnews.ui.feed.FollowingScreen
import com.l0gic0l.materialnews.ui.feed.ForYouScreen
import com.l0gic0l.materialnews.ui.feed.HeadlinesScreen
import com.l0gic0l.materialnews.ui.feed.SavedScreen
import com.l0gic0l.materialnews.ui.feed.SearchScreen
import com.l0gic0l.materialnews.ui.feed.SourceScreen
import com.l0gic0l.materialnews.ui.feed.SourcesScreen
import com.l0gic0l.materialnews.ui.feed.TopicScreen
import com.l0gic0l.materialnews.ui.feed.Ways
import com.l0gic0l.materialnews.ui.motion.AnimationSpeed
import com.l0gic0l.materialnews.ui.motion.BackGestureState
import com.l0gic0l.materialnews.ui.motion.ScreenMotion
import com.l0gic0l.materialnews.ui.motion.notesTouch
import com.l0gic0l.materialnews.ui.motion.predictiveBack
import com.l0gic0l.materialnews.ui.motion.rememberBackGesture
import com.l0gic0l.materialnews.ui.motion.rememberScreenMotion
import com.l0gic0l.materialnews.ui.motion.roundedWhileMoving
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
import com.l0gic0l.materialnews.ui.theme.LocalDark
import com.l0gic0l.materialnews.ui.theme.NewsTheme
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
    val marks = remember(state.history, state.saved, reading) { Marks(state.history.map { it.story.url }.toSet(), state.saved.map { it.url }.toSet(), reading?.url) }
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

private val BAR = 64.dp
private val NARROWEST = 320.dp

/** What the menu of a story is open for. */
private class Asked(val story: Story, val cluster: Cluster?)

@Composable
private fun Frame(app: Model, prefs: UiPrefs, opening: MutableState<Opening?>) {
    val room = LocalRoom.current
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    var spot by rememberSaveable { mutableStateOf(Spot.FOR_YOU) }
    LaunchedEffect(route) { Spot.entries.firstOrNull { it.route == route }?.let { spot = it } }
    val reading by app.reading.collectAsStateWithLifecycle()
    // The story that is leaving is still to be seen on its way out.
    var last by remember { mutableStateOf<Story?>(null) }
    SideEffect { reading?.let { last = it } }
    var asked by remember { mutableStateOf<Asked?>(null) }
    val messages = remember { SnackbarHostState() }
    val motion = rememberScreenMotion(prefs.transition)
    val browser = LocalUriHandler.current
    val pair = room == Room.PAIR || room == Room.BOOK

    fun read(story: Story) {
        if (prefs.openIn == OpenIn.BROWSER) { app.news.open(story); runCatching { browser.openUri(story.url) }.onFailure { app.say("No app can open this") } } else app.read(story)
    }
    fun show(to: String) { if (!pair) app.close(); nav.navigate(to) { launchSingleTop = true } }
    fun open(s: Spot) {
        val again = s == spot
        if (!pair) app.close()
        spot = s
        nav.toTab(s.route, again)
    }
    val go = remember(nav, pair) { Ways({ show("search") }, { show("settings") }, { show("topic/${Uri.encode(it)}") }, { show("source/${Uri.encode(it)}") }, { show("sources") }) }
    val cover = { c: Cluster -> app.cover(c); show("coverage") }
    val stories = StoryActions(::read, { s, c -> asked = Asked(s, c) }, app::save, cover)

    LaunchedEffect(opening.value) {
        val o = opening.value ?: return@LaunchedEffect
        opening.value = null
        o.story?.let { url ->
            val known = app.news.edition.value.all.asSequence().flatMap { it.stories }.plus(app.news.state.value.saved).firstOrNull { it.url == url }
            read(known ?: Story(url, "", Links.host(url), at = app.clock()))
        }
        when (o.screen) { "search" -> show("search"); null -> {}; else -> Spot.entries.firstOrNull { it.route == o.screen }?.let(::open) }
    }
    LaunchedEffect(Unit) { for (m in app.messages.produceIn(this)) launch { if (messages.tell(m.text, m.action)) m.then() } }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(app, owner) { owner.repeatOnLifecycle(Lifecycle.State.STARTED) { while (true) { app.news.refresh(); delay(15 * 60_000L) } } }

    val wide = room == Room.RAIL || pair
    val dark = LocalDark.current
    val paper = reading != null && !pair && when (prefs.paper) { Paper.THEME -> dark; Paper.WHITE, Paper.SEPIA -> false; Paper.GRAY, Paper.BLACK -> true }
    Window(prefs, white = if (reading != null && !pair) paper else dark, awake = prefs.keepScreenOn && reading != null)

    CompositionLocalProvider(LocalStories provides stories) {
        // A story gets the whole of a phone.
        Around(rail = wide, bar = wide || reading == null, nav = {
            if (wide) NavigationRail {
                Spacer(Modifier.weight(1f))
                for (s in Spot.entries) NavigationRailItem(s == spot, { open(s) }, { SpotIcon(s, s == spot) }, label = { Text(s.label) })
                Spacer(Modifier.weight(1f))
            } else ShortNavigationBar {
                val position = if (room == Room.PHONE) NavigationItemIconPosition.Top else NavigationItemIconPosition.Start
                for (s in Spot.entries) ShortNavigationBarItem(s == spot, { open(s) }, { SpotIcon(s, s == spot) }, { Text(s.label) }, iconPosition = position)
            }
        }) {
            val taken = if (wide) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)) else Modifier
            Box(Modifier.fillMaxSize().then(taken).notesTouch(motion)) {
                Halves(reading != null, motion, pages = { m, visible ->
                    // The bar keeps its place under the pages while a story lies over them, or they would jump.
                    val below = if (wide) Modifier else Modifier.padding(bottom = BAR + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()).consumeWindowInsets(PaddingValues(bottom = BAR + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
                    CompositionLocalProvider(LocalReachesBottom provides wide) {
                        Box(m) {
                            Pages(nav, motion, below) { gesture ->
                                screen("home", gesture, motion) { ForYouScreen(app, go) }
                                screen("headlines", gesture, motion) { HeadlinesScreen(app, go) }
                                screen("following", gesture, motion) { FollowingScreen(app, go) }
                                screen("saved", gesture, motion) { SavedScreen(app) }
                                screen("search", gesture, motion) { e -> SearchScreen(app, go) { if (e.resumed) nav.popBackStack() } }
                                screen("topic/{words}", gesture, motion) { e -> TopicScreen(app, e.arguments?.getString("words").orEmpty()) { if (e.resumed) nav.popBackStack() } }
                                screen("source/{id}", gesture, motion) { e -> SourceScreen(app, e.arguments?.getString("id").orEmpty()) { if (e.resumed) nav.popBackStack() } }
                                screen("sources", gesture, motion) { e -> SourcesScreen(app, go) { if (e.resumed) nav.popBackStack() } }
                                screen("coverage", gesture, motion) { e -> CoverageScreen(app) { if (e.resumed) nav.popBackStack() } }
                                screen("settings", gesture, motion) { e -> SettingsScreen(app, visible, messages, { if (e.resumed) nav.popBackStack() }, go) { id -> if (e.resumed) nav.navigate("settings/$id") } }
                                screen("settings/{id}", gesture, motion) { e -> SettingsPageScreen(app, e.arguments?.getString("id").orEmpty(), messages, go) { if (e.resumed) nav.popBackStack() } }
                            }
                        }
                    }
                }, reader = { m ->
                    Box(m.background(MaterialTheme.colorScheme.background)) {
                        val story = reading ?: last.takeIf { !pair }
                        if (story != null) key(story.url) { ReaderPane(app, story, app::close) }
                        else Empty("Pick a story", "It opens here.", Icons.Rounded.AutoStories)
                    }
                })
                SnackbarHost(messages, Modifier.align(Alignment.BottomCenter).padding(bottom = if (wide || reading != null) 0.dp else BAR).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)))
            }
        }
        asked?.let { a -> StoryMenu(app, a.story, a.cluster, go.source, cover) { asked = null } }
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

/** Opens a tab as it was left, or, touched [again], at its first page. */
private fun NavController.toTab(route: String, again: Boolean) {
    if (again && popBackStack(route, false)) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** The bar along the bottom or the rail at the side, and the app in what is left. The app stays the same one when that changes. */
@Composable
private fun Around(rail: Boolean, bar: Boolean, nav: @Composable () -> Unit, content: @Composable () -> Unit) {
    Layout(listOf(content, nav), Modifier.fillMaxSize()) { (main, ends), room ->
        val b = ends.first().measure(room.copy(minWidth = 0, minHeight = 0))
        val left = if (rail) b.width else 0
        val m = main.first().measure(Constraints.fixed(room.maxWidth - left, room.maxHeight))
        layout(room.maxWidth, room.maxHeight) {
            m.place(left, 0)
            if (bar) b.place(0, if (rail) 0 else room.maxHeight - b.height)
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
 * The pages, and the reader over them or beside them. What is in the reader stays there while it leaves.
 */
@Composable
private fun Halves(open: Boolean, motion: ScreenMotion, pages: @Composable (Modifier, visible: Boolean) -> Unit, reader: @Composable (Modifier) -> Unit) {
    val room = LocalRoom.current
    val pair = room == Room.PAIR || room == Room.BOOK
    var origin by remember { mutableStateOf<Offset?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        val (split, start) = when (room) {
            Room.BOOK -> splitAt(LocalFold.current?.hinge, origin, true, constraints.maxWidth)
            Room.PAIR -> minOf(constraints.maxWidth * 9 / 20, with(LocalDensity.current) { 560.dp.roundToPx() }).let { it to it }
            else -> constraints.maxWidth to 0
        }
        val change = updateTransition(open, label = "reader")
        val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        val wide by change.animateFloat({ spatial }, label = "wide") { if (it) 1f else 0f }
        val pagesOn = pair || !open || change.isRunning
        val readerOn = pair || open || change.isRunning
        pages(
            Modifier.layout { it, _ ->
                val placed = it.measure(Constraints.fixed(split, constraints.maxHeight))
                layout(split, constraints.maxHeight) { if (pagesOn) placed.place(0, 0) }
            }.then(if (pair) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End)) else Modifier),
            pair || !open,
        )
        if (readerOn) reader(
            Modifier.layout { it, _ ->
                val left = if (pair) start else 0
                val placed = it.measure(Constraints.fixed(constraints.maxWidth - left, constraints.maxHeight))
                layout(constraints.maxWidth, constraints.maxHeight) { placed.placeWithLayer(left, 0) { if (!pair) enters(motion, motion.kind, wide) } }
            }.then(if (pair) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)) else Modifier),
        )
    }
}

/** The way a page comes, for the reader, [p] of the way there. */
private fun GraphicsLayerScope.enters(motion: ScreenMotion, kind: ScreenTransition, p: Float) {
    if (p == 1f) return
    alpha = (p * 2f).coerceIn(0f, 1f)
    when (kind) {
        ScreenTransition.GROW -> {
            scaleX = 0.3f + 0.7f * p
            scaleY = scaleX
            transformOrigin = motion.lastTouch
            shape = RoundedCornerShape(64.dp * (1 - p).coerceIn(0f, 1f))
            clip = true
        }
        ScreenTransition.SLIDE -> translationX = size.width * (1 - p) / 4
        ScreenTransition.RISE -> translationY = size.height * (1 - p) / 4
        ScreenTransition.FADE -> { scaleX = 0.96f + 0.04f * p; scaleY = scaleX; transformOrigin = TransformOrigin.Center }
    }
}

/*
 * The back gesture scrubs these with the finger, like Android's Settings. A swipe usually lets go
 * at a third of the way or less, so the shrink is front-loaded (it shows from the start of the
 * drag) while the slide and fade are back-loaded: barely visible while dragging, then the screen
 * leaves toward the side the finger was moving to as soon as you let go. predictiveBack adds the
 * rounded corners, the finger tracking and the dimmed screen underneath.
 */
private const val GESTURE = 400

private val gestureExit: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition = { edge ->
    val side = if (edge == NavigationEvent.EDGE_RIGHT) -1 else 1
    scaleOut(tween(GESTURE, easing = LinearOutSlowInEasing), targetScale = 0.9f, transformOrigin = TransformOrigin.Center) +
        slideOutHorizontally(tween(GESTURE, easing = EaseInCubic)) { side * it / 3 } +
        // Opaque through the first half, so the screen underneath never ghosts through it mid-drag.
        fadeOut(
            keyframes {
                durationMillis = GESTURE
                1f at GESTURE / 2 using LinearEasing
            },
        )
}

// No scale here: the revealed screen fills the window, so the dimming covers all of it.
private val gestureEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = { fadeIn(tween(GESTURE, easing = LinearEasing), initialAlpha = 0.5f) }

/** From one tab to another is no way deeper into the app, so the new one only fades in, a little smaller at first. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs() = initialState.destination.route in TABS && targetState.destination.route in TABS
private val TABS = Spot.entries.map { it.route }

@Composable
private fun Pages(nav: NavHostController, motion: ScreenMotion, modifier: Modifier, build: NavGraphBuilder.(BackGestureState) -> Unit) {
    val gesture = rememberBackGesture()
    val come = fadeIn(tween(220, 60)) + scaleIn(tween(280, 60, LinearOutSlowInEasing), 0.96f)
    val go = fadeOut(tween(90))
    NavHost(
        nav, "home",
        // A solid background so screens never show through each other mid-transition.
        modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = { if (betweenTabs()) come else motion.enter(targetState.id) },
        exitTransition = { if (betweenTabs()) go else motion.exit(targetState.id) },
        popEnterTransition = { if (betweenTabs()) come else motion.popEnter(initialState.id) },
        popExitTransition = { if (betweenTabs()) go else motion.popExit(initialState.id) },
        predictivePopEnterTransition = gestureEnter,
        predictivePopExitTransition = { edge -> motion.gestureStarted(); gestureExit(edge) },
    ) { build(gesture) }
}

/** A destination with the Settings-style back gesture and the settled flag for fold layouts. */
private fun NavGraphBuilder.screen(route: String, gesture: BackGestureState, motion: ScreenMotion, content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit) {
    composable(route) { entry ->
        val settled = transition.currentState == transition.targetState
        Box(Modifier.fillMaxSize().roundedWhileMoving(this, motion, entry.id).predictiveBack(this, gesture)) {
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
