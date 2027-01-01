package com.l0gic0l.materialnews.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.l0gic0l.materialnews.MainActivity
import com.l0gic0l.materialnews.NewsApp
import com.l0gic0l.materialnews.R
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.ago
import com.l0gic0l.materialnews.ui.theme.schemeOf

/** The widgets on the home screen as a whole. */
object Widgets {
    suspend fun refresh(context: Context) { 
        if (numbers(context, HeadlinesReceiver::class.java).isNotEmpty()) HeadlinesWidget().updateAll(context)
        if (numbers(context, BiggestReceiver::class.java).isNotEmpty()) BiggestWidget().updateAll(context)
    }

    /** Asks the home screen to take the one that [receiver] brings; false if it does not take any this way. */
    fun offer(context: Context, receiver: Class<out GlanceAppWidgetReceiver> = HeadlinesReceiver::class.java): Boolean {
        val home = AppWidgetManager.getInstance(context) ?: return false
        return home.isRequestPinAppWidgetSupported && home.requestPinAppWidget(ComponentName(context, receiver), null, null)
    }

    private fun numbers(context: Context, receiver: Class<*>): IntArray = AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, receiver)) ?: IntArray(0)
}

class HeadlinesReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = HeadlinesWidget() }

/** The top stories, each of which opens in the app. */
class HeadlinesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(DpSize(180.dp, 110.dp), DpSize(300.dp, 200.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val news = NewsApp.of(context).news
        // A home screen can ask before the last stories have been read from the phone.
        news.sort()
        provideContent {
            val edition by news.edition.collectAsState()
            val state by news.state.collectAsState()
            Headlines(state.prefs, edition.topics[Topic.TOP].orEmpty().take(12))
        }
    }
}

@Composable
private fun Headlines(prefs: UiPrefs, clusters: List<Cluster>) {
    val context = LocalContext.current
    val light = schemeOf(context, prefs, false)
    val dark = schemeOf(context, prefs, true)
    val ground = ColorProvider(light.surfaceContainer, dark.surfaceContainer)
    val ink = ColorProvider(light.onSurface, dark.onSurface)
    val faint = ColorProvider(light.onSurfaceVariant, dark.onSurfaceVariant)
    val accent = ColorProvider(light.primary, dark.primary)
    val row = ColorProvider(light.surfaceContainerHighest, dark.surfaceContainerHighest)
    val wide = LocalSize.current.width >= 300.dp
    Column(GlanceModifier.fillMaxSize().appWidgetBackground().then(outline(ground)).padding(12.dp)) {
        Row(GlanceModifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(R.drawable.ic_news), null, GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(accent))
            Text("Headlines", GlanceModifier.defaultWeight().padding(start = 8.dp).clickable(actionStartActivity(MainActivity.intent(context, screen = "home"))), TextStyle(ink, 16.sp, FontWeight.Bold))
            Box(GlanceModifier.size(40.dp).clickable(actionRunCallback<RefreshNow>()), Alignment.Center) { Image(ImageProvider(R.drawable.ic_refresh), "Refresh", GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(faint)) }
        }
        if (clusters.isEmpty()) Box(GlanceModifier.fillMaxSize(), Alignment.Center) { Text("Touch to fetch the news", GlanceModifier.clickable(actionRunCallback<RefreshNow>()), TextStyle(faint, 14.sp)) }
        else LazyColumn(GlanceModifier.fillMaxSize()) {
            itemsIndexed(clusters) { _, c ->
                Column {
                    Column(GlanceModifier.fillMaxWidth().background(ImageProvider(R.drawable.widget_row), colorFilter = ColorFilter.tint(row)).padding(12.dp).clickable(actionStartActivity(MainActivity.intent(context, c.lead.url)))) {
                        Text(c.lead.title, style = TextStyle(ink, 14.sp, FontWeight.Medium), maxLines = if (wide) 2 else 3)
                        Text("${c.lead.source} · ${ago(c.lead.at, System.currentTimeMillis() / 1000)}", GlanceModifier.padding(top = 2.dp), TextStyle(faint, 12.sp), maxLines = 1)
                    }
                    Spacer(GlanceModifier.height(4.dp))
                }
            }
        }
    }
}

/** The [ground] of a widget in the shape that the home screen gives all of them. */
internal fun outline(ground: ColorProvider): GlanceModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceModifier.background(ground).cornerRadius(android.R.dimen.system_app_widget_background_radius)
else GlanceModifier.background(ImageProvider(R.drawable.widget_ground), colorFilter = ColorFilter.tint(ground))

/** The arrow in the corner of the widget. */
class RefreshNow : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        NewsApp.of(context).news.refresh(force = true)
        Widgets.refresh(context)
    }
}
