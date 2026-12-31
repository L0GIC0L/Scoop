@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.read

import com.l0gic0l.materialnews.ui.expressive.PopIcon
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.data.OpenIn
import com.l0gic0l.materialnews.data.WebError
import com.l0gic0l.materialnews.news.News
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.news.attempt
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.adaptive.LocalRoom
import com.l0gic0l.materialnews.ui.components.appBarInsets
import com.l0gic0l.materialnews.ui.expressive.PillSwitch
import com.l0gic0l.materialnews.ui.feed.Empty
import com.l0gic0l.materialnews.ui.feed.Loading
import com.l0gic0l.materialnews.ui.story.LocalStories
import com.l0gic0l.materialnews.ui.story.SaveButton
import com.l0gic0l.materialnews.ui.theme.LocalPrefs
import com.l0gic0l.materialnews.ui.theme.corner
import kotlinx.coroutines.launch

/** How far the text of a story has come. */
private sealed interface Text { data object Coming : Text; class There(val article: Article) : Text; class Not(val why: String, val offline: Boolean) : Text }

/** A story: its text alone, or its page without the ads. [onClose] is null where nothing is behind it. */
@Composable
fun ReaderPane(app: Model, story: Story, onClose: () -> Unit) {
    val prefs = LocalPrefs.current
    val scope = rememberCoroutineScope()
    // Google hides where its links lead, so only a browser can follow them.
    val hidden = story.host == "news.google.com"
    var page by rememberSaveable(story.url) { mutableStateOf(hidden || prefs.openIn == OpenIn.PAGE) }
    var text by remember(story.url) { mutableStateOf<Text>(Text.Coming) }
    /** Whether the reader still wants to try with what the page looks like in a browser. */
    var again by remember(story.url) { mutableStateOf(hidden && prefs.openIn == OpenIn.READER) }
    var attempts by remember(story.url) { mutableStateOf(0) }
    /** The picture that fills the screen, and what is written below it. */
    var picture by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) }
    var letters by rememberSaveable { mutableStateOf(false) }
    var shield by rememberSaveable { mutableStateOf(false) }
    val speech by app.speaker.speech.collectAsStateWithLifecycle()
    val web = rememberWebState(story.url)

    LaunchedEffect(story.url, attempts) {
        if (hidden) return@LaunchedEffect
        text = Text.Coming
        attempt { app.news.article(story) }.onSuccess { text = Text.There(it) }.onFailure { e ->
            val said = News.words(e)
            val offline = e !is WebError && said != "This page has no text to show"
            text = Text.Not(said, offline)
            // Sites that turn away everything but a browser get one.
            if (!offline && !page) { page = true; again = e is WebError }
        }
    }
    LaunchedEffect(speech.problem) { speech.problem?.let { app.speaker.stop(); app.say(it) } }

    /** Makes an article of the page as it stands in the browser. */
    suspend fun fromPage(quiet: Boolean) {
        val article = web.article()
        if (article != null) { text = Text.There(article); page = false; app.news.keep(story, article) } else if (!quiet) app.say("This page has no text to show")
    }
    LaunchedEffect(web.finished) { if (web.finished > 0 && again && page && !web.address.contains("news.google.com") && !web.address.contains("consent.")) { again = false; fromPage(quiet = true) } }

    BackHandler(page && web.canGoBack) { web.back() }

    val article = (text as? Text.There)?.article
    val colors = paperColors(prefs.paper)
    // The icons of the status bar have one color for the whole window. A panel has only a part of it, so its bar keeps to the theme.
    val bar = if (page || LocalRoom.current.pair) MaterialTheme.colorScheme.surface else colors.paper
    // In a panel the button for the voice covers the ends of lines, so it steps aside while the text is scrolled on.
    val pair = LocalRoom.current.pair
    var onward by remember(story.url, page) { mutableStateOf(false) }
    val watch = remember(story.url, page) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y != 0f) onward = consumed.y < 0
                return Offset.Zero
            }
        }
    }
    Scaffold(
        Modifier.testTag("reader").nestedScroll(watch), contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = if (page) MaterialTheme.colorScheme.background else colors.paper,
        topBar = {
            TopAppBar(
                title = {
                    PillSwitch(listOf("Reader", "Web"), if (page) 1 else 0, Modifier.padding(end = 4.dp).size(width = 168.dp, height = 48.dp)) { i ->
                        app.speaker.stop()
                        if (i == 1) { again = false; page = true } else if (article != null) page = false else if (page && web.finished > 0) scope.launch { fromPage(quiet = false) } else page = false
                    }
                },
                navigationIcon = { IconButton(onClose) { Icon(Icons.Rounded.Close, "Close") } },
                actions = {
                    if (page) IconButton({ shield = true }) {
                        BadgedBox({ if (web.blocked > 0) Badge { Text(if (web.blocked > 99) "99+" else "${web.blocked}") } }) { Icon(Icons.Rounded.Shield, "Ads blocked: ${web.blocked}") }
                    } else IconButton({ letters = true }) { Icon(Icons.Rounded.FormatSize, "Text size and font") }
                    SaveButton(story)
                    val stories = LocalStories.current
                    IconButton({ stories.menu(story, null) }) { Icon(Icons.Rounded.MoreVert, "More about this story") }
                },
                windowInsets = appBarInsets, colors = TopAppBarDefaults.topAppBarColors(containerColor = bar, scrolledContainerColor = bar),
            )
        },
        floatingActionButton = {
            if (!page && article != null) AnimatedVisibility(!pair || !onward || speech.at != null, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                Voice(speech.at != null, speech.paused, onPlay = { app.speaker.resume(article, prefs.voiceSpeed) }, onPause = app.speaker::pause, onStop = app.speaker::stop)
            }
        },
    ) { padding ->
        val side = androidx.compose.ui.platform.LocalLayoutDirection.current
        // The text and the page run on under the navigation bar.
        val room = androidx.compose.foundation.layout.PaddingValues(start = padding.calculateLeftPadding(side), end = padding.calculateRightPadding(side), top = padding.calculateTopPadding())
        Box(Modifier.fillMaxSize().padding(room).consumeWindowInsets(room)) {
            if (page || web.made) WebPane(app, web, page, Modifier.fillMaxSize())
            if (!page) when (val t = text) {
                Text.Coming -> Loading()
                is Text.There -> ArticleView(story, t.article, colors, speech.at?.takeIf { !speech.paused }, onImage = { url, words -> picture = url to words }, onEnd = { app.news.finish(story) },
                    place = remember(story.url) { app.news.place(story) }, onPlace = { app.news.leave(story, it) }, onBackThere = { toTop -> app.say("Back where you stopped", "From the top", toTop) })
                is Text.Not -> Empty(if (t.offline) "Could not open the story" else "No text to show", t.why, if (t.offline) Icons.Rounded.CloudOff else Icons.AutoMirrored.Rounded.Article, action = if (t.offline) "Try again" else "Open the web page") { if (t.offline) attempts++ else page = true }
            }
            if (page && web.progress < 100) LinearProgressIndicator({ web.progress / 100f }, Modifier.fillMaxWidth())
        }
    }
    picture?.let { (url, words) -> PictureViewer(url, words) { picture = null } }
    if (letters) LettersSheet(app) { letters = false }
    if (shield) ShieldSheet(app, web) { shield = false }
}

/** Starts, pauses and stops the voice. */
@Composable
private fun Voice(on: Boolean, paused: Boolean, onPlay: () -> Unit, onPause: () -> Unit, onStop: () -> Unit) {
    Surface(shape = corner(24.dp), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shadowElevation = 3.dp) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ if (on && !paused) onPause() else onPlay() }) {
                val (icon, says) = if (paused) Icons.Rounded.PlayArrow to "Go on" else if (on) Icons.Rounded.Pause to "Pause" else Icons.Rounded.Headphones to "Read aloud"
                PopIcon(icon, says)
            }
            AnimatedVisibility(on) { IconButton(onStop) { Icon(Icons.Rounded.Stop, "Stop reading") } }
        }
    }
}
