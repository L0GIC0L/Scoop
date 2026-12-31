package com.l0gic0l.materialnews

import android.app.Application
import android.content.Context
import android.webkit.WebSettings
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.l0gic0l.materialnews.block.Blocker
import com.l0gic0l.materialnews.brief.Briefer
import com.l0gic0l.materialnews.brief.TritomitePen
import com.l0gic0l.materialnews.data.Http
import com.l0gic0l.materialnews.data.Store
import com.l0gic0l.materialnews.data.Web
import com.l0gic0l.materialnews.listen.ListenService
import com.l0gic0l.materialnews.listen.PhoneTurn
import com.l0gic0l.materialnews.listen.Radio
import com.l0gic0l.materialnews.news.News
import com.l0gic0l.materialnews.reader.Speaker
import com.l0gic0l.materialnews.widget.Widgets
import com.l0gic0l.materialnews.work.Background
import com.l0gic0l.materialnews.work.Notifier
import com.l0gic0l.materialnews.work.Schedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** What there is one of: the news and the network, for the screens, the widget and the background updates alike. */
class NewsApp : Application(), SingletonImageLoader.Factory {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val http by lazy { Http(cacheDir, browser = { agent }) }
    private val web: Web get() = http
    private val store by lazy { Store(filesDir) }
    val news by lazy { News(web, store, scope) }
    val briefer by lazy { Briefer(news, TritomitePen(this), store, scope) }
    /** With a voice of its own, as it reads on when the app is closed. */
    val radio by lazy { Radio(scope, Speaker(this), PhoneTurn(this), { news.state.value.prefs.voiceSpeed }, news::article) }
    val blocker by lazy { Blocker(this, web, scope) }
    val background by lazy { Background(this, news, blocker, briefer, store) }

    /** What the phone's own browser calls itself. A phone without one still reads feeds. */
    private val agent by lazy { runCatching { WebSettings.getDefaultUserAgent(this) }.getOrDefault("Mozilla/5.0 (Linux; Android) Scoop/1.0") }

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        Notifier(this).introduce()
        scope.launch { news.state.map { Schedule.every(it.prefs) to it.prefs.wifiOnly }.distinctUntilChanged().collect { (minutes, wifiOnly) -> Schedule.set(this@NewsApp, minutes, wifiOnly) } }
        scope.launch { ListenService.follow(this@NewsApp, radio) }
        // While the app is in use, the widget follows what it learns and how it looks.
        scope.launch { combine(news.edition, news.state.map { it.prefs }.distinctUntilChanged()) { e, p -> e to p }.drop(1).debounce(1500).collect { Widgets.refresh(this@NewsApp) } }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context).components { add(OkHttpNetworkFetcherFactory(callFactory = { http.client })) }.build()

    companion object {
        fun of(context: Context) = context.applicationContext as NewsApp
    }
}
