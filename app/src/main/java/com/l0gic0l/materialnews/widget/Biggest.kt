package com.l0gic0l.materialnews.widget

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.l0gic0l.materialnews.MainActivity
import com.l0gic0l.materialnews.NewsApp
import com.l0gic0l.materialnews.R
import com.l0gic0l.materialnews.data.Pictures
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Edition
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.ago
import com.l0gic0l.materialnews.ui.theme.schemeOf
import kotlinx.coroutines.withTimeoutOrNull

class BiggestReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BiggestWidget() }

/** The biggest story with its picture. */
class BiggestWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 110.dp), DpSize(250.dp, 110.dp), DpSize(250.dp, 200.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val news = NewsApp.of(context).news
        news.sort()
        // Where there is a picture, the widget comes with it and not first without.
        val first = biggest(news.edition.value)
        val ready = picture(context, first, news.state.value.prefs.pictures)
        provideContent {
            val edition by news.edition.collectAsState()
            val state by news.state.collectAsState()
            val story = biggest(edition)
            var shown by remember { mutableStateOf(first to ready) }
            LaunchedEffect(story?.image, state.prefs.pictures) { shown = story to picture(context, story, state.prefs.pictures) }
            Biggest(state.prefs, story, shown.second.takeIf { shown.first?.image == story?.image })
        }
    }

    private fun biggest(edition: Edition): Story? = (edition.briefing.firstOrNull() ?: edition.topics[Topic.TOP]?.firstOrNull())?.lead
}

/** The picture of [story], if it may be fetched now and comes in time. */
private suspend fun picture(context: Context, story: Story?, choice: Pictures): Bitmap? {
    val url = story?.image ?: return null
    if (choice == Pictures.NEVER || choice == Pictures.WIFI && context.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered) return null
    // The home screen takes pictures of a limited size only, and none that lies in the memory of the graphics chip.
    val request = ImageRequest.Builder(context).data(url).size(800, 600).allowHardware(false).build()
    val image = withTimeoutOrNull(8_000) { SingletonImageLoader.get(context).execute(request) as? SuccessResult }?.image ?: return null
    // A tiny one would be a blur.
    return image.takeIf { it.width >= 200 }?.toBitmap()?.let { b -> if (b.width <= 1000) b else Bitmap.createScaledBitmap(b, 1000, (b.height * 1000L / b.width).toInt().coerceAtLeast(1), true) }
}

@Composable
internal fun Biggest(prefs: UiPrefs, story: Story?, picture: Bitmap?, now: Long = System.currentTimeMillis() / 1000) {
    val context = LocalContext.current
    val light = schemeOf(context, prefs, false)
    val dark = schemeOf(context, prefs, true)
    val small = LocalSize.current.let { it.width < 250.dp || it.height < 200.dp }
    val narrow = LocalSize.current.width < 250.dp
    val ground = ColorProvider(light.surfaceContainer, dark.surfaceContainer)
    val opens = if (story == null) actionRunCallback<RefreshNow>() else actionStartActivity(MainActivity.intent(context, story.url))
    Box(GlanceModifier.fillMaxSize().appWidgetBackground().then(outline(ground)).clickable(opens), Alignment.BottomStart) {
        // On a picture the letters are white in any look, as it is darkened below them.
        val ink = if (picture != null) ColorProvider(Color.White, Color.White) else ColorProvider(light.onSurface, dark.onSurface)
        val faint = if (picture != null) ColorProvider(Color(0xFFE6E6E6), Color(0xFFE6E6E6)) else ColorProvider(light.onSurfaceVariant, dark.onSurfaceVariant)
        if (picture != null) {
            Image(ImageProvider(picture), null, GlanceModifier.fillMaxSize(), ContentScale.Crop)
            Box(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_shade))) {}
        } else Box(GlanceModifier.fillMaxSize().padding(16.dp), Alignment.TopStart) {
            Image(ImageProvider(R.drawable.ic_news), null, GlanceModifier.size(24.dp), colorFilter = ColorFilter.tint(ColorProvider(light.primary, dark.primary)))
        }
        Column(GlanceModifier.fillMaxWidth().padding(if (narrow) 12.dp else 16.dp)) {
            if (story == null) Text("Touch to fetch the news", style = TextStyle(faint, 14.sp))
            else {
                Text(story.title, style = TextStyle(ink, if (small) 14.sp else 20.sp, FontWeight.Bold), maxLines = if (small && !narrow) 2 else 3)
                Text("${story.source} · ${ago(story.at, now)}", GlanceModifier.padding(top = 4.dp), TextStyle(faint, 12.sp), maxLines = 1)
            }
        }
    }
}
