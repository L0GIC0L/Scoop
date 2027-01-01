package com.l0gic0l.materialnews.ui

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.materialnews.Fixtures
import com.l0gic0l.materialnews.data.ThemeMode
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.widget.Biggest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the home screen gets to show. */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class WidgetTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val picture = Bitmap.createBitmap(800, 450, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFB8C8D8.toInt()) }
    private val story = Fixtures.stories.first()

    private fun show(name: String, width: Int, height: Int, story: Story?, picture: Bitmap?): View {
        val views = runBlocking { GlanceRemoteViews().compose(context, DpSize(width.dp, height.dp)) { Biggest(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false), story, picture, Fixtures.NOW) } }.remoteViews
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val frame = FrameLayout(activity)
        activity.setContentView(frame)
        frame.addView(views.apply(activity, frame), FrameLayout.LayoutParams(width * 2, height * 2))
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        frame.getChildAt(0).captureRoboImage("src/test/screenshots/$name.png")
        return frame
    }

    private fun View.says(words: String): Boolean = ArrayList<View>().also { findViewsWithText(it, words, View.FIND_VIEWS_WITH_TEXT) }.isNotEmpty()

    @Test fun theBiggestStoryWithItsPicture() {
        assertTrue(show("widget_wide", 320, 160, story, picture).says(story.title))
        assertTrue(show("widget_large", 320, 260, story, picture).says(story.source))
        assertTrue(show("widget_small", 150, 160, story, picture).says(story.title))
    }

    @Test fun withoutAPictureOrAnyNews() {
        assertTrue(show("widget_plain", 320, 160, story, null).says(story.title))
        assertTrue(show("widget_empty", 320, 160, null, null).says("Touch to fetch the news"))
    }
}
