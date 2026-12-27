@file:OptIn(ExperimentalMaterial3Api::class)

package com.l0gic0l.materialnews.ui.read

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.l0gic0l.materialnews.block.Blocker
import com.l0gic0l.materialnews.block.Kind
import com.l0gic0l.materialnews.block.PageStyle
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Links
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.reader.ArticleReader
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.settings.RowFrame
import com.l0gic0l.materialnews.ui.settings.SwitchRow
import com.l0gic0l.materialnews.ui.theme.LocalDark
import com.l0gic0l.materialnews.ui.theme.LocalPrefs
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** The browser as far as the screen has to know it. */
@Stable
class WebState(val url: String) {
    internal var view: WebView? = null
    /** Whether there is a browser; it is made when it is first asked for, and then stays. */
    var made by mutableStateOf(false)
    var progress by mutableIntStateOf(0)
        internal set
    /** How many requests of this page were stopped. */
    var blocked by mutableIntStateOf(0)
        internal set
    /** Counts the pages that have come in whole. */
    var finished by mutableIntStateOf(0)
        internal set
    var canGoBack by mutableStateOf(false)
        internal set
    var address by mutableStateOf(url)
        internal set

    /** Counts the browsers that died, as Android ends them when a page takes too much memory. */
    var died by mutableIntStateOf(0)
        internal set

    fun back() { view?.goBack() }
    fun reload() { view?.reload() }

    /** The article in the page as it is now, or null. */
    suspend fun article(): Article? {
        val v = view ?: return null
        val at = address
        val told = suspendCancellableCoroutine { c -> v.evaluateJavascript("document.documentElement.outerHTML") { c.resume(it) } }
        return withContext(Dispatchers.Default) { runCatching { Json.parseToJsonElement(told).jsonPrimitive.contentOrNull }.getOrNull()?.let { ArticleReader.read(it, at) } }
    }
}

@Composable
fun rememberWebState(url: String): WebState = remember(url) { WebState(url) }

/** Lets nothing through that the filter lists name, and hides what is left of it. */
private class Guard(private val state: WebState, private val blocker: Blocker, private val prefs: () -> UiPrefs) : WebViewClient() {
    /** Read by the threads that fetch, so it is kept apart from the view. */
    @Volatile private var page = Links.host(state.url)
    private fun guards(host: String) = prefs().let { it.blockAds && host !in it.adsOn }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        if (request.isForMainFrame || !guards(page)) return null
        val filters = blocker.filters ?: return null
        if (!filters.blocks(request.url.toString(), page, kindOf(request))) return null
        view.post { state.blocked++ }
        return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
    }

    private fun kindOf(r: WebResourceRequest): Kind {
        val accept = r.requestHeaders["Accept"].orEmpty()
        val end = r.url.path.orEmpty().substringAfterLast('/').substringAfterLast('.', "").lowercase()
        return when {
            accept.startsWith("text/css") -> Kind.STYLE
            accept.startsWith("image/") -> Kind.IMAGE
            accept.startsWith("text/html") -> Kind.FRAME
            end == "js" || end == "mjs" -> Kind.SCRIPT
            end == "woff" || end == "woff2" || end == "ttf" -> Kind.FONT
            end == "mp4" || end == "m3u8" || end == "webm" || end == "mp3" -> Kind.MEDIA
            end == "json" -> Kind.DATA
            else -> Kind.UNKNOWN
        }
    }

    /** Pages may lead to other pages, but not into other apps, and not to an ad. */
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url.toString()
        if (!Links.isWeb(url)) return true
        return request.isForMainFrame && !request.isRedirect && guards(page) && blocker.filters?.blocks(url, page, Kind.FRAME) == true
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        page = Links.host(url)
        state.address = url
        state.blocked = 0
        style(view)
    }

    override fun onPageCommitVisible(view: WebView, url: String) = style(view)

    override fun onPageFinished(view: WebView, url: String) {
        style(view)
        state.address = url
        state.finished++
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) { state.canGoBack = view.canGoBack(); state.address = url }

    /** Without an answer of our own the whole app would go down with the page. */
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        state.view = null
        state.progress = 0
        state.died++
        return true
    }

    /** Doing it twice does nothing. */
    private fun style(view: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) view.evaluateJavascript(PageStyle.everywhere(blocker.filters, guards(page), prefs().hideCookies), null)
        val filters = blocker.filters
        if (guards(page) && filters != null) view.evaluateJavascript(PageStyle.site(filters, page), null)
    }
}

/** The page of a story. It stays as it was while [visible] is false. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPane(app: Model, state: WebState, visible: Boolean, modifier: Modifier = Modifier) {
    val prefs = LocalPrefs.current
    val ground = MaterialTheme.colorScheme.background.toArgb()
    val dark = LocalDark.current
    var ready by remember { mutableStateOf(app.blocker.filters != null) }
    LaunchedEffect(Unit) { app.blocker.ready(); ready = true }
    // Before the lists are read, a page would come with all its ads.
    if (!ready) return
    val host = Links.host(state.address)
    val guarded = prefs.blockAds && host !in prefs.adsOn
    val now by androidx.compose.runtime.rememberUpdatedState(prefs)
    var script by remember(state) { mutableStateOf<ScriptHandler?>(null) }
    // One that has died is replaced by a new one.
    key(state.died) { AndroidView(
        { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(ground)
                settings.apply {
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportMultipleWindows(false)
                    javaScriptCanOpenWindowsAutomatically = false
                    mediaPlaybackRequiresUserGesture = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    allowFileAccess = false
                    allowContentAccess = false
                    setGeolocationEnabled(false)
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) WebSettingsCompat.setAlgorithmicDarkeningAllowed(this, dark)
                }
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                webViewClient = Guard(state, app.blocker) { now }
                webChromeClient = object : WebChromeClient() { override fun onProgressChanged(view: WebView, progress: Int) { state.progress = progress } }
                state.view = this
                state.made = true
            }
        },
        // Out of sight it keeps its size, so that it need not lay itself out anew.
        modifier.layout { it, room -> it.measure(room).let { p -> layout(p.width, p.height) { if (visible) p.place(0, 0) } } },
        onRelease = { if (state.view === it) state.view = null; it.destroy() },
    ) }
    LaunchedEffect(state, state.died, guarded, prefs.hideCookies, prefs.scripts) {
        val view = state.view ?: return@LaunchedEffect
        view.settings.javaScriptEnabled = prefs.scripts
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            script?.remove()
            val text = PageStyle.everywhere(app.blocker.filters, guarded, prefs.hideCookies)
            script = if (text.isEmpty()) null else WebViewCompat.addDocumentStartJavaScript(view, text, setOf("*"))
        }
        if (view.url == null) view.loadUrl(state.url) else view.reload()
    }
    DisposableEffect(visible, state.view) {
        // A page out of sight makes no sound and uses no battery.
        state.view?.let { if (visible) it.onResume() else it.onPause() }
        onDispose { }
    }
}

/** What was kept out of the page, and how to let it in. */
@Composable
fun ShieldSheet(app: Model, web: WebState, onClose: () -> Unit) {
    val prefs = LocalPrefs.current
    val host = Links.host(web.address)
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            val rows: List<@Composable () -> Unit> = listOf(
                { RowFrame("${web.blocked} blocked", "Ads and trackers that this page asked for", Icons.Rounded.Block, active = true) },
                { SwitchRow("Block ads on $host", "Switch it off if the page does not work", Icons.Rounded.Public, host !in prefs.adsOn, enabled = prefs.blockAds) { on -> app.prefs { copy(adsOn = if (on) adsOn - host else adsOn + host) } } },
                { SwitchRow("Hide cookie notices", "On all sites", Icons.Rounded.Cookie, prefs.hideCookies) { on -> app.prefs { copy(hideCookies = on) } } },
                { SwitchRow("Scripts", "Without them pages are faster, and some stay empty", Icons.Rounded.Code, prefs.scripts) { on -> app.prefs { copy(scripts = on) } } },
            )
            Stack(rows) { row, shape -> Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) { row() } }
        }
    }
}
