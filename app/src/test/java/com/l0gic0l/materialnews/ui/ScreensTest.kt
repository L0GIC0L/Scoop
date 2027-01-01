package com.l0gic0l.materialnews.ui

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.graphics.Insets
import android.view.ViewGroup
import androidx.compose.ui.test.swipe
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.test.FakeImageLoaderEngine
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.materialnews.FakePen
import com.l0gic0l.materialnews.FakeWeb
import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.block.Blocker
import com.l0gic0l.materialnews.brief.Briefer
import com.l0gic0l.materialnews.brief.There
import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.Backdrop
import com.l0gic0l.materialnews.data.Density
import com.l0gic0l.materialnews.data.Follow
import com.l0gic0l.materialnews.data.Paper
import com.l0gic0l.materialnews.data.Store
import com.l0gic0l.materialnews.data.ThemeMode
import com.l0gic0l.materialnews.data.TopBar
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.listen.FakeTurn
import com.l0gic0l.materialnews.listen.FakeVoice
import com.l0gic0l.materialnews.listen.Radio
import com.l0gic0l.materialnews.news.News
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.reader.Speaker
import com.l0gic0l.materialnews.ui.adaptive.Fold
import com.l0gic0l.materialnews.ui.story.StoryPicture
import com.l0gic0l.materialnews.ui.theme.NewsTheme
import java.io.File
import java.io.IOException
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole app on made-up news. What it looked like is in src/test/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class ScreensTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()
    private val web = FakeWeb()
    private val pen = FakePen(There.NO_APP)
    private val voice = FakeVoice()
    private lateinit var app: Model
    private val opening = mutableStateOf<Opening?>(null)
    private val still = UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false)
    private val used = AppState(still, follows = listOf(Follow("Iceland volcano"), Follow("Foldable phones")), welcomed = true)

    @OptIn(DelicateCoilApi::class)
    @Before fun pictures() {
        val colors = listOf(0xFF7A8FB8, 0xFFB88A6A, 0xFF6F9C86, 0xFF9A7FA8, 0xFFC0A35E, 0xFF5E93A8).map { it.toInt() }
        val engine = FakeImageLoaderEngine.Builder().default { chain -> coil3.request.SuccessResult(ColorImage(colors[Math.floorMod(chain.request.data.hashCode(), colors.size)], 800, 450), chain.request) }.build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(ApplicationProvider.getApplicationContext()).components { add(engine) }.build())
    }

    private fun start(state: AppState = used, size: DpSize? = null, fold: Fold = Fold(), first: Opening? = null) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val main = Dispatchers.Main.immediate
        val news = News(web, Store(folder.root), scope, main, main) { Fixtures.NOW }
        news.update { state }
        app = Model(news, Blocker(folder.newFolder(), web, scope, main) { sequenceOf("||ads.example.com^") }, Speaker(ApplicationProvider.getApplicationContext()), Briefer(news, pen, Store(folder.root), scope, main, ZoneOffset.UTC) { Fixtures.NOW }, Radio(scope, voice, FakeTurn(), { 100 }, news::article)) { Fixtures.NOW }
        opening.value = first
        compose.setContent { Box(size?.let { Modifier.requiredSize(it) } ?: Modifier, contentAlignment = Alignment.TopStart) { Shell(app, opening, fold) } }
        compose.waitUntil(20_000) { !app.news.status.value.loading && (web.down != null || app.news.edition.value.all.isNotEmpty()) }
        compose.waitForIdle()
    }

    /** Tells the app what Android draws at the top and the bottom, which Robolectric leaves out. In pixels. */
    private fun bars(top: Int, bottom: Int) {
        compose.runOnUiThread {
            WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false)
            val insets = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0)).setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom)).build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0), insets)
        }
        compose.waitForIdle()
    }

    private fun shot(name: String) { compose.waitForIdle(); compose.onRoot().captureRoboImage("src/test/screenshots/$name.png") }
    private fun tab(name: String) = compose.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
    private fun go(name: String) { tab(name).performClick(); compose.waitForIdle() }
    private fun back() { compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }; compose.waitForIdle() }
    private fun lead() = compose.onAllNodesWithText("Iceland volcano erupts near Grindavik as thousands leave their homes").onFirst()
    private fun untilShown(text: String) = compose.waitUntil(20_000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun everyTabOpens() {
        start()
        tab("For you").assertIsSelected()
        shot("phone_for_you")
        go("Headlines")
        shot("phone_headlines")
        go("Following")
        shot("phone_following")
        go("Saved")
        shot("phone_saved_empty")
        tab("Saved").assertIsSelected()
    }

    @Test fun followingWithMoreCare() {
        start(used.copy(follows = listOf(Follow("Iceland volcano", seen = Fixtures.NOW - 30 * 86_400), Follow("Foldable phones"))))
        go("Following")
        compose.waitUntil(20_000) { compose.onAllNodesWithText(" new", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnUiThread { app.news.ring("Iceland volcano", true) }
        shot("phone_following_care")
        compose.onNodeWithContentDescription("Stop notifications about Iceland volcano").assertExists()
        compose.onNodeWithContentDescription("Notify me about Foldable phones").assertExists()
        compose.onAllNodesWithText("More").onFirst().performClick()
        untilShown("new since your last visit"); shot("phone_topic_new")
        assertEquals(Fixtures.NOW, app.news.state.value.follows[0].seen)
        back(); go("Following")
        assertTrue("seen by now", compose.onAllNodesWithText(" new", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test fun puttingWhatIsFollowedInOrder() {
        var order = emptyList<String>()
        compose.setContent { com.l0gic0l.materialnews.ui.feed.InOrder(used.follows) { order = it } }
        shot("follow_order")
        val moves = compose.onNodeWithContentDescription("Move Foldable phones").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        compose.runOnUiThread { moves.single { it.label == "Move up" }.action() }
        assertEquals(listOf("Foldable phones", "Iceland volcano"), order)
    }

    @Test fun theFirstStartAsksWhatOneLikes() {
        start(AppState(still))
        compose.onNodeWithText("What do you like to read?").assertIsDisplayed()
        shot("phone_welcome")
        compose.onNodeWithText("Not now").performScrollTo()
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.45f) }
        compose.onNodeWithText("Not now").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Search topics and publishers").assertIsDisplayed()
        compose.onNodeWithText("What do you like to read?").assertDoesNotExist()
    }

    /** Touching anything else must not bring up the keyboard. */
    @Test fun choosingWhatOneLikesDoesNotStartTyping() {
        start(AppState(still))
        compose.onNodeWithText("Technology").performTouchInput { click() }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    @Test @Config(sdk = [26]) fun choosingWhatOneLikesOnAnOldPhone() = choosingWhatOneLikesDoesNotStartTyping()

    @Test fun aStoryOpensWithoutItsPageAndClosesAgain() {
        start()
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        shot("phone_reader")
        assertEquals(listOf(app.reading.value!!.url), app.news.state.value.history.map { it.story.url })
        back()
        assertEquals(null, app.reading.value)
        lead().assertIsDisplayed()
    }

    @Test fun theBackGestureTakesTheStoryAlongAndCanBeCalledOff() {
        start()
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        val back = compose.activity.onBackPressedDispatcher
        fun swipe() {
            compose.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(0f, 900f, 0f, BackEventCompat.EDGE_LEFT)) }
            compose.waitForIdle()
            for (i in 1..4) { compose.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(80f * i, 900f, i / 10f, BackEventCompat.EDGE_LEFT)) }; compose.waitForIdle() }
        }
        swipe()
        shot("phone_back_gesture")
        compose.runOnUiThread { back.dispatchOnBackCancelled() }
        compose.waitForIdle()
        assertTrue(app.reading.value != null)
        shot("phone_back_called_off")
        swipe()
        compose.runOnUiThread { back.onBackPressed() }
        compose.waitForIdle()
        assertEquals(null, app.reading.value)
        lead().assertIsDisplayed()
    }

    @Test fun pagesGoOnUnderTheBars() {
        for ((name, theme) in listOf("light" to ThemeMode.LIGHT, "dark" to ThemeMode.DARK)) {
            if (name == "light") start() else { compose.runOnUiThread { app.prefs { copy(theme = theme) } }; go("For you") }
            compose.onRoot().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
            shot("phone_scrolled_$name")
            go("Headlines")
            compose.onRoot().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
            shot("phone_headlines_scrolled_$name")
        }
    }

    @Test fun drawnPictures() {
        val stories = (0..23).map { Fixtures.stories.first().copy(url = "https://example.com/drawn/$it", image = null, topic = Topic.entries[it % Topic.entries.size]) }
        compose.setContent {
            NewsTheme(still) {
                Column(Modifier.padding(8.dp), Arrangement.spacedBy(8.dp)) {
                    for (row in stories.chunked(4)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (s in row) StoryPicture(s, Modifier.weight(1f).aspectRatio(1.3f), RoundedCornerShape(18.dp)) }
                    StoryPicture(stories[4], Modifier.fillMaxWidth().aspectRatio(16f / 9), RoundedCornerShape(22.dp))
                }
            }
        }
        shot("drawn_pictures")
    }

    @Test fun aStoryThatCannotBeReadSaysSo() {
        web.pages = { throw IOException("down") }
        start()
        lead().performClick()
        compose.waitForIdle()
        shot("phone_reader_failed")
    }

    @Test fun nothingWithoutAConnectionButTheWordsForIt() {
        web.down = java.net.UnknownHostException()
        start()
        shot("phone_offline")
        assertTrue(compose.onAllNodesWithText("No connection", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun theMenuOfAStory() {
        start()
        lead().performTouchInput { longClick() }
        compose.waitForIdle()
        shot("phone_menu")
        compose.onNodeWithText("Hide stories about…").performScrollTo().assertIsDisplayed()
    }

    @Test fun hidingASubject() {
        start()
        compose.runOnUiThread { app.hide("Iceland volcano") }
        untilShown("Stories about Iceland volcano are hidden")
        compose.onNodeWithText("Iceland volcano erupts near Grindavik as thousands leave their homes").assertDoesNotExist()
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        lead().assertExists()
        compose.runOnUiThread { app.hide("Iceland volcano"); app.mute("NPR"); opening.value = Opening(screen = "hidden") }
        compose.waitForIdle()
        shot("phone_hidden")
        compose.onAllNodesWithText("Show again").onFirst().performClick()
        compose.waitForIdle()
        assertTrue(app.news.state.value.hidden.isEmpty())
    }

    /** What is in the dialog. A text field in a dialog itself never comes to rest under Robolectric, so that part is for the emulator. */
    @Test fun choosingWordsToHide() {
        val words = mutableStateOf("")
        compose.setContent { NewsTheme(still) { androidx.compose.material3.Surface(Modifier.padding(24.dp)) { com.l0gic0l.materialnews.ui.feed.HiddenWords(words.value, "Iceland volcano erupts near Grindavik as thousands leave their homes", { words.value = it }) {} } } }
        for (w in listOf("Iceland", "volcano", "erupts", "erupts")) compose.onNode(hasText(w) and hasClickAction() and hasSetTextAction().not()).performClick()
        assertEquals("Iceland volcano", words.value)
        compose.onNodeWithText("Only stories that have all of these words").assertIsDisplayed()
        shot("phone_hide")
    }

    @Test fun wordsToHideByComeFromTheHeadline() = assertEquals(listOf("Iceland", "Grindavik", "Volcano", "erupts"), com.l0gic0l.materialnews.ui.feed.tellingWords("Volcano erupts in Iceland’s Grindavik"))

    @Test fun aPictureStaysInItsFrame() {
        val frame = androidx.compose.ui.geometry.Size(400f, 800f)
        assertEquals(0f, com.l0gic0l.materialnews.ui.read.held(Offset(50f, -50f), 1f, frame).getDistance(), 0f)
        assertEquals(Offset(200f, -50f), com.l0gic0l.materialnews.ui.read.held(Offset(900f, -50f), 2f, frame))
    }

    @Test fun aStoryGoesOnWhereItWasLeft() {
        web.pages = { com.l0gic0l.materialnews.Fixtures.PAGE.replace("<h2>", (1..12).joinToString("") { "<p>Part $it of the night went by like the one before, with the ground shaking every few minutes and the lights of the trucks on the road out of town.</p>" } + "<h2>") }
        start()
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        compose.onNodeWithTag("reader").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.2f, durationMillis = 600) }
        compose.waitForIdle()
        back()
        val place = app.news.place(app.news.state.value.history.first().story)
        assertTrue("$place", place >= 2)
        lead().performClick()
        untilShown("Back where you stopped")
        shot("phone_reader_again")
        compose.onNodeWithText("min read", substring = true).assertDoesNotExist()
        compose.onNodeWithText("From the top").performClick()
        untilShown("min read")
    }

    @Test fun searching() {
        start()
        compose.onNodeWithText("Search topics and publishers").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("volcano")
        untilShown("Iceland")
        shot("phone_search")
    }

    /** Letter by letter, as people type, so that searches are given up and begun anew. */
    @Test fun searchingWhileTyping() {
        start()
        compose.runOnUiThread { opening.value = Opening(screen = "search") }
        compose.waitForIdle()
        for (c in "climate") { compose.onNode(hasSetTextAction()).performTextInput("$c"); compose.mainClock.advanceTimeBy(700); compose.waitForIdle() }
        compose.onNodeWithText("Follow climate").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Following climate").assertExists()
    }

    @Test @Config(sdk = [26]) fun searchingOnAnOldPhone() = searchingWhileTyping()

    @Test fun settingsAndTheirPages() {
        start()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        shot("phone_settings")
        for (page in listOf("Look", "Motion", "News and publishers", "Reading", "Ads and trackers", "Updates and notifications", "Backup and reset", "About")) {
            compose.onNodeWithText(page).performScrollTo()
            // Scrolled to, the last ones may still lie under the floating bar, which would take the touch.
            if (page == "Backup and reset" || page == "About") compose.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }
            compose.waitForIdle()
            compose.onNodeWithText(page).performClick()
            compose.waitForIdle()
            if (page == "About") compose.onNodeWithText("Scoop ", substring = true).assertExists()
            shot("phone_settings_${page.substringBefore(' ').lowercase()}")
            back()
        }
    }

    @Test fun dark() { start(used.copy(prefs = still.copy(theme = ThemeMode.DARK))); shot("phone_dark"); lead().performClick(); untilShown("Lava reached the harbor road early on Saturday, after"); shot("phone_dark_reader") }
    @Test fun everyCardEndsInItsPlace() {
        start()
        lead().assertIsDisplayed()
        go("Headlines")
        lead().assertIsDisplayed()
        // The bookmark that pops up is still one button.
        compose.onAllNodesWithContentDescription("Save").onFirst().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Remove from saved").assertIsDisplayed()
        shot("phone_bookmarked")
        go("Saved")
        lead().assertIsDisplayed()
        shot("phone_saved")
    }

    @Test fun withoutMotion() {
        start(used.copy(prefs = still.copy(reduceMotion = true)))
        lead().assertIsDisplayed()
        shot("phone_still")
    }

    @Test fun compact() { start(used.copy(prefs = still.copy(density = Density.COMPACT))); shot("phone_compact") }
    @Test fun sepia() { start(used.copy(prefs = still.copy(paper = Paper.SEPIA))); lead().performClick(); untilShown("Lava reached the harbor road early on Saturday, after"); shot("phone_sepia") }

    @Test fun fullCoverage() {
        start()
        go("Headlines")
        compose.onAllNodesWithText("Full coverage", substring = true).onFirst().performClick()
        compose.waitForIdle()
        shot("phone_coverage")
    }

    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun unfoldedTheStoryLiesBesideTheList() {
        start()
        shot("fold_for_you")
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        tab("For you").assertIsDisplayed()
        lead().assertIsDisplayed()
        shot("fold_reader")
    }

    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun unfoldedInTheDark() {
        start(used.copy(prefs = still.copy(theme = ThemeMode.DARK)))
        shot("fold_dark_for_you")
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f, durationMillis = 300) }
        go("Headlines")
        compose.onAllNodesWithText("Full coverage", substring = true).onFirst().performTouchInput { swipeUp(startY = 0f, endY = -500f) }
        shot("fold_dark_reader")
    }

    /** The size of a Pixel Fold with small things, and what Android draws at its edges. */
    @Test @Config(qualifiers = "w990dp-h825dp-360dpi") fun unfoldedAStoryIsAPanelBesideThePage() {
        start(used.copy(prefs = still.copy(theme = ThemeMode.DARK, backdrop = Backdrop.WAVES)))
        bars(top = 99, bottom = 54)
        shot("front_for_you")
        go("Headlines")
        shot("front_headlines")
        compose.onRoot().performTouchInput { swipe(Offset(width * 0.3f, height * 0.8f), Offset(width * 0.3f, height * 0.5f)) }
        shot("front_headlines_scrolled")
        go("For you")
        val whole = compose.onNodeWithText("Search topics and publishers").getUnclippedBoundsInRoot().right
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        compose.waitForIdle()
        assertTrue("the page makes room", compose.onNodeWithText("Search topics and publishers").getUnclippedBoundsInRoot().right < 450.dp)
        for (t in listOf("For you", "Headlines", "Following", "Saved")) tab(t).assertIsDisplayed()
        shot("front_story")
        compose.onNodeWithContentDescription("Read aloud").assertIsDisplayed()
        compose.onNodeWithTag("reader").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.4f) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Read aloud").assertDoesNotExist()
        compose.onNodeWithTag("reader").performTouchInput { swipeDown(startY = height * 0.4f, endY = height * 0.5f) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Read aloud").assertIsDisplayed()
        compose.onRoot().performTouchInput { swipe(Offset(width * 0.3f, height * 0.8f), Offset(width * 0.3f, height * 0.3f)) }
        shot("front_story_scrolled")
        val panel = compose.onNodeWithTag("reader").fetchSemanticsNode().boundsInRoot
        val seen = compose.onRoot().captureToImage().toPixelMap()
        val x = panel.left.toInt() + 2
        for (y in listOf(1, seen.height - 2)) assertEquals("the panel's edge is straight at $y", seen[x + 100, 5], seen[x, y])
        val on = compose.activity.onBackPressedDispatcher
        compose.runOnUiThread { on.dispatchOnBackStarted(BackEventCompat(0f, 900f, 0f, BackEventCompat.EDGE_LEFT)); on.dispatchOnBackProgressed(BackEventCompat(400f, 900f, 0.5f, BackEventCompat.EDGE_LEFT)) }
        shot("front_back_gesture")
        compose.runOnUiThread { on.dispatchOnBackCancelled() }
        compose.waitForIdle()
        assertEquals(panel.left, compose.onNodeWithTag("reader").fetchSemanticsNode().boundsInRoot.left, 1f)
        back()
        compose.onNodeWithTag("reader").assertDoesNotExist()
        compose.onRoot().performTouchInput { swipe(Offset(width * 0.3f, height * 0.3f), Offset(width * 0.3f, height * 0.9f)) }
        compose.waitForIdle()
        assertTrue("the page takes it back", compose.onNodeWithText("Search topics and publishers").getUnclippedBoundsInRoot().right == whole)
    }

    /** Opened from outside for one of its places, the app shows that place, not what was last open over it. */
    @Test fun openedForAPlaceShowsThatPlace() {
        start()
        for (screen in listOf("search", "following", "home")) {
            compose.runOnUiThread { opening.value = Opening(screen = screen) }
            compose.waitForIdle()
        }
        tab("For you").assertIsSelected()
        lead().assertExists()
    }

    /** Beside each other, what was opened last goes first. */
    @Test @Config(qualifiers = "w990dp-h825dp-360dpi") fun unfoldedBackTakesWhatWasOpenedLast() {
        start()
        // A story from another app, opened over a page that was itself just opened.
        compose.runOnUiThread { opening.value = Opening(screen = "following") }
        compose.waitForIdle()
        compose.runOnUiThread { opening.value = Opening(story = "https://news.example.com/volcano") }
        untilShown("min read")
        back()
        compose.onNodeWithTag("reader").assertDoesNotExist()
        tab("Following").assertIsSelected()
        go("For you")
        // A page that is opened beside a story.
        lead().performClick()
        untilShown("min read")
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Look").performClick()
        compose.waitForIdle()
        back()
        compose.onNodeWithTag("reader").assertExists()
        compose.onNodeWithText("Search settings").assertIsDisplayed()
        back()
        compose.onNodeWithTag("reader").assertExists()
        lead().assertExists()
        back()
        compose.onNodeWithTag("reader").assertDoesNotExist()
    }

    @Test @Config(qualifiers = "w990dp-h825dp-360dpi") fun unfoldedOnOtherPaper() {
        start(used.copy(prefs = still.copy(theme = ThemeMode.LIGHT, paper = Paper.GRAY)))
        bars(top = 99, bottom = 54)
        lead().performClick()
        untilShown("Lava reached the harbor road early on Saturday, after")
        shot("front_paper")
        compose.onNodeWithContentDescription("Settings").performClick()
        shot("front_settings")
    }

    @Test @Config(qualifiers = "w891dp-h411dp-land-xhdpi") fun aPhoneHeldSidewaysHasARail() {
        start()
        shot("land_for_you")
        lead().performClick()
        untilShown("min read")
        shot("land_reader")
    }

    @Test fun theFloatingTopBar() {
        start(used.copy(prefs = still.copy(topBar = TopBar.FLOATING)))
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        shot("phone_floating_top")
    }

    @Test fun opensAnAddressThatWasShared() {
        start(first = Opening(story = "https://news.example.com/volcano"))
        untilShown("Lava reached the harbor road early on Saturday, after")
        untilShown("Volcano wakes near Grindavik")
    }

    @Test fun withoutAModelNothingIsSaidAboutIt() {
        start()
        for (words in listOf("Sum up", "Summing up", "Summed up on this phone")) compose.onNodeWithText(words, substring = true).assertDoesNotExist()
        assertTrue(pen.asked.isEmpty())
    }

    @Test fun theBriefingIsSummedUp() {
        pen.state = There.READY
        val wait = CompletableDeferred<Unit>()
        pen.answer = { p -> if ("gift" in p.substringBefore('\n')) wait.await(); if ("Are A and B" in p) "NO" else FakePen.said(p) }
        start()
        untilShown("More than four thousand people left Grindavik")
        compose.onNodeWithText("Summing up").assertIsDisplayed()
        shot("phone_briefing_writing")
        wait.complete(Unit)
        untilShown("Summed up on this phone by Gemma 4 E2B")
        compose.waitUntil(20_000) { !app.briefer.writing.value }
        compose.onNodeWithText("Summing up").assertDoesNotExist()
        shot("phone_briefing")
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        shot("phone_briefing_further")
        compose.runOnUiThread { app.prefs { copy(written = false) } }
        compose.waitForIdle()
        compose.onNodeWithText("Summed up on this phone", substring = true).assertDoesNotExist()
    }

    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun unfoldedTheBriefingIsSummedUp() {
        pen.state = There.READY
        start(used.copy(prefs = still.copy(theme = ThemeMode.DARK)))
        untilShown("Summed up on this phone by Gemma 4 E2B")
        shot("fold_briefing")
    }

    @Test fun findingAgainWhatWasSaved() {
        start(used.copy(saved = Fixtures.stories.take(3)))
        kotlinx.coroutines.runBlocking { app.news.article(Fixtures.stories.first()) }
        go("Saved")
        compose.onNodeWithContentDescription("Search what you saved and read").performClick(); compose.waitForIdle()
        compose.onNodeWithContentDescription("Words you remember").performTextInput("heavy machines")
        untilShown("Crews with heavy machines are raising the walls"); shot("phone_find_again")
        back()
        compose.onNodeWithText("Read later").assertIsDisplayed()
    }

    private fun earlier() {
        val today = Fixtures.NOW / 86400
        val s = Fixtures.stories.distinctBy { it.title }
        fun notes(from: Int) = s.drop(from).take(4).mapIndexed { i, it -> """{"story":${com.l0gic0l.materialnews.data.StateJson.encodeToString(com.l0gic0l.materialnews.news.Story.serializer(), it)},"text":"${if (i == 0) "Thousands left their homes on Friday. Scientists expect the eruption to go on for days." else ""}"}""" }.joinToString(",")
        File(folder.root, "days.json").writeText("""{"days":[{"day":${today - 1},"notes":[${notes(0)}]},{"day":${today - 3},"notes":[${notes(4)}]}]}""")
        start()
        compose.waitUntil(20_000) { app.briefer.days.value.size >= 2 }
    }

    @Test fun lookingBackAtTheLastDays() {
        earlier()
        compose.onNode(androidx.compose.ui.test.hasScrollToNodeAction()).performScrollToNode(hasText("Yesterday and before")); shot("phone_earlier_way")
        compose.onNodeWithText("Yesterday and before").performClick()
        untilShown("Your briefings of the last seven days"); shot("phone_earlier")
        compose.onNodeWithText("Yesterday").assertIsDisplayed()
        back(); compose.onNodeWithText("Your briefings of the last seven days").assertDoesNotExist()
    }

    @Test fun whatTheWeekBrought() {
        pen.state = There.READY
        start()
        compose.waitUntil(20_000) { app.briefer.digest.value.week("Iceland volcano") != null }
        go("Following")
        compose.onAllNodesWithText("More").onFirst().performClick()
        untilShown("What the week brought"); shot("phone_topic_week")
        compose.onNodeWithText("Summed up on this phone by Gemma 4 E2B", substring = true).assertExists()
    }

    @Test fun aModelThatFailsIsAskedAgainByHand() {
        pen.state = There.READY
        pen.answer = { throw IOException("Tritomite stopped") }
        start()
        compose.waitUntil(20_000) { app.briefer.digest.value.failed > 0 && !app.briefer.writing.value }
        lead().assertIsDisplayed()
        compose.onNodeWithText("Sum up").performClick()
        untilShown("Tritomite stopped")
        pen.answer = { p -> if ("Are A and B" in p) "NO" else FakePen.said(p) }
        compose.onNodeWithText("Sum up").performClick()
        untilShown("Summed up on this phone")
    }

    @Test fun theBriefingIsReadAloud() {
        start()
        compose.onNodeWithContentDescription("Listen to the briefing").performClick(); compose.waitForIdle()
        compose.onNodeWithText("1 of ", substring = true).assertExists(); shot("phone_listening")
        compose.onNodeWithContentDescription("Next story").performClick(); compose.waitForIdle()
        compose.onNodeWithText("2 of ", substring = true).performClick(); compose.waitForIdle()
        assertEquals("a touch opens it", app.radio.air.value?.item?.story, app.reading.value)
        back()
        compose.onNodeWithContentDescription("Pause the news").performClick(); compose.waitForIdle()
        assertEquals(false, app.radio.air.value?.playing)
        compose.onNodeWithContentDescription("Stop the news").performClick(); compose.waitForIdle()
        compose.onNodeWithText("2 of ", substring = true).assertDoesNotExist()
    }

    @Config(qualifiers = "w891dp-h411dp-land-xhdpi")
    @Test fun savedStoriesAreReadAloudBesideTheRail() {
        start(used.copy(saved = Fixtures.stories.take(3))); go("Saved")
        compose.onNodeWithContentDescription("Listen to all of them").performClick(); compose.waitForIdle()
        compose.onNodeWithText("1 of 3", substring = true).assertExists(); shot("land_listening")
    }

    @Test fun settingsLeadToTheModel() {
        for ((there, words) in listOf(There.NO_APP to "Get Tritomite", There.NO_MODEL to "Get the language model", There.READY to "Writes with Gemma 4 E2B, on this phone")) {
            pen.state = there
            if (there == There.NO_APP) { start(); compose.onNodeWithContentDescription("Settings").performClick(); compose.waitForIdle(); compose.onNodeWithText("News and publishers").performClick() }
            else compose.runOnUiThread { pen.there.value = there }
            compose.waitForIdle()
            compose.onNodeWithText(words).performScrollTo().assertIsDisplayed()
            if (there != There.NO_MODEL) shot("phone_settings_briefing_${there.name.lowercase()}")
        }
    }
}
