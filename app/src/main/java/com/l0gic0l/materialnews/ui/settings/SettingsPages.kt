package com.l0gic0l.materialnews.ui.settings

import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WebAsset
import androidx.compose.material.icons.rounded.Panorama
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.materialnews.brief.There
import com.l0gic0l.materialnews.data.AccentColor
import com.l0gic0l.materialnews.data.Arrival
import com.l0gic0l.materialnews.data.Backdrop
import com.l0gic0l.materialnews.data.Contrast
import com.l0gic0l.materialnews.data.Corners
import com.l0gic0l.materialnews.data.Density
import com.l0gic0l.materialnews.data.HapticStrength
import com.l0gic0l.materialnews.data.HeadlineStyle
import com.l0gic0l.materialnews.data.IconShape
import com.l0gic0l.materialnews.data.MotionSpeed
import com.l0gic0l.materialnews.data.MotionStyle
import com.l0gic0l.materialnews.data.OpenIn
import com.l0gic0l.materialnews.data.PaletteStyle
import com.l0gic0l.materialnews.data.Pictures
import com.l0gic0l.materialnews.data.ScreenLock
import com.l0gic0l.materialnews.data.ThemeMode
import com.l0gic0l.materialnews.data.TopBar
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.data.surprise
import com.l0gic0l.materialnews.ui.clockWords
import com.l0gic0l.materialnews.ui.read.readingRows

/** One setting. The search looks through [title] and [words]. */
internal class SettingRow(val title: String, val words: String, val content: @Composable () -> Unit)

internal class SettingGroup(val title: String?, val rows: List<SettingRow>)

/**
 * One page of Settings: groups of rows, under a [preview] that shows what they do. [turn] is how far
 * round the color wheel the page's colors are from the theme's own.
 */
internal class SettingPage(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val turn: Float,
    val preview: (@Composable () -> Unit)? = null,
    val groups: List<SettingGroup>,
)

/** A time of day that is picked from a clock. */
internal enum class TimeOf(val title: String, val of: (UiPrefs) -> Int, val set: UiPrefs.(Int) -> UiPrefs) {
    BRIEFING("Briefing at", { it.briefingAt }, { copy(briefingAt = it) }),
    QUIET_FROM("Quiet from", { it.quietFrom }, { copy(quietFrom = it) }),
    QUIET_TO("Quiet until", { it.quietTo }, { copy(quietTo = it) }),
}

/** What the rows ask of the screen they are on: its dialogs, the permissions and other apps. */
internal class SettingsActions(
    val change: (UiPrefs.() -> UiPrefs) -> Unit = {},
    val reset: () -> Unit = {},
    val backUp: () -> Unit = {},
    val restore: () -> Unit = {},
    val exportFeeds: () -> Unit = {},
    val importFeeds: () -> Unit = {},
    val pick: (TimeOf) -> Unit = {},
    /** Does what it is given once Android allows it. */
    val notify: (() -> Unit) -> Unit = { it() },
    val browse: (String) -> Unit = {},
    /** Sends a notification to see and hear. */
    val sample: () -> Unit = {},
    /** Opens what Android has to say about the app's notifications. */
    val sounds: () -> Unit = {},
    /** Puts a widget on the home screen: the headlines, or the biggest story. */
    val widget: () -> Unit = {},
    val biggest: () -> Unit = {},
    val sources: () -> Unit = {},
    val hidden: () -> Unit = {},
    /** Opens Tritomite, or the page to get it from. */
    val tritomite: () -> Unit = {},
    /** Fetches the filter lists now. */
    val lists: () -> Unit = {},
    /** Forgets what is liked. */
    val forget: () -> Unit = {},
)

private class Rows(private val act: SettingsActions) {
    val list = mutableListOf<SettingRow>()

    fun row(title: String, words: String = "", content: @Composable () -> Unit) {
        list += SettingRow(title, words, content)
    }

    fun switch(title: String, subtitle: String?, icon: ImageVector, on: Boolean, enabled: Boolean = true, change: (UiPrefs.() -> UiPrefs) -> Unit = act.change, set: UiPrefs.(Boolean) -> UiPrefs) =
        row(title, subtitle.orEmpty()) { SwitchRow(title, subtitle, icon, on, enabled) { v -> change { set(v) } } }

    /** One that sends notifications, and so needs leave to be switched on. */
    fun notice(title: String, subtitle: String, icon: ImageVector, on: Boolean, set: UiPrefs.(Boolean) -> UiPrefs) =
        switch(title, subtitle, icon, on, change = { s -> if (on) act.change(s) else act.notify { act.change(s) } }, set = set)

    fun <T> choice(title: String, icon: ImageVector, options: List<T>, current: T, label: (T) -> String, subtitle: String? = null, icons: List<ImageVector>? = null, set: UiPrefs.(T) -> UiPrefs) =
        row(title, subtitle.orEmpty() + " " + options.joinToString(" ", transform = label)) {
            ChoiceRow(title, subtitle, icon, options.map(label), options.indexOf(current), icons) { i -> act.change { set(options[i]) } }
        }

    fun action(title: String, subtitle: String?, icon: ImageVector, onClick: () -> Unit) = row(title, subtitle.orEmpty()) { ActionRow(title, subtitle, icon, onClick) }

    fun info(title: String, text: String, icon: ImageVector) = row(title, text) { RowFrame(title, text, icon) }

    fun time(what: TimeOf, icon: ImageVector, at: Int, h24: Boolean, enabled: Boolean) = row(what.title, "time clock") { ValueRow(what.title, null, icon, clockWords(at, h24), enabled) { act.pick(what) } }
}

private val REFRESH = listOf(0 to "Off", 30 to "30 min", 60 to "1 h", 180 to "3 h", 360 to "6 h")

/** What the app is built with. */
private val LIBRARIES = listOf(
    Triple("EasyList and EasyPrivacy", "The lists of ads and trackers (GPL 3 or CC BY-SA 3)", "https://easylist.to"),
    Triple("Readability4J", "Finds the article in a page, after Mozilla's Readability (Apache 2)", "https://github.com/dankito/Readability4J"),
    Triple("jsoup", "Reads web pages and feeds (MIT)", "https://jsoup.org"),
    Triple("Coil", "Fetches pictures (Apache 2)", "https://coil-kt.github.io/coil/"),
    Triple("Media3", "Tells the phone what is being read aloud (Apache 2)", "https://developer.android.com/media/media3"),
    Triple("OkHttp", "Talks to the network (Apache 2)", "https://square.github.io/okhttp/"),
    Triple("Jetpack Compose and Material 3", "Everything you see (Apache 2)", "https://developer.android.com/jetpack/compose"),
)

/** Every page with the current values, built again whenever one of them changes. [there] and [model] tell of the language model, [updated] says when the news last came in, and [lists] how old the filter lists are. */
internal fun settingsPages(p: UiPrefs, act: SettingsActions, h24: Boolean, version: String, updated: String = "Not yet", lists: String = "", liked: List<String> = emptyList(), there: There = There.NO_APP, model: String? = null): List<SettingPage> {
    fun group(title: String? = null, build: Rows.() -> Unit) = SettingGroup(title, Rows(act).apply(build).list)
    val wallpaper = p.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return listOf(
        SettingPage(
            "look", "Look", "Themes, colors, shapes and headlines", Icons.Rounded.Palette, 112f, { LookPreview() },
            listOf(
                group("Ready-made looks") {
                    row("Ready-made looks", "theme preset material you sunrise ocean meadow candy storm midnight terminal paper") { LookPresetRow(p) { preset -> act.change { preset.applyTo(this) } } }
                    action("Surprise me", "A look put together by chance", Icons.Rounded.Casino) { act.change { surprise() } }
                },
                group("Color") {
                    choice("Theme", Icons.Rounded.BrightnessMedium, ThemeMode.entries, p.theme, { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                        icons = listOf(Icons.Rounded.BrightnessMedium, Icons.Rounded.LightMode, Icons.Rounded.DarkMode)) { copy(theme = it) }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) switch("Dynamic color", "Colors from your wallpaper", Icons.Rounded.Wallpaper, p.dynamicColor) { copy(dynamicColor = it) }
                    row("Accent color", AccentColor.entries.joinToString(" ") { it.label } + " hue") {
                        AccentRow(p.accent, p.customHue, enabled = !wallpaper, onPick = { a -> act.change { copy(accent = a) } }, onHue = { h -> act.change { copy(customHue = h) } })
                    }
                    choice("Palette", Icons.Rounded.ColorLens, PaletteStyle.entries, p.palette, PaletteStyle::label, "How colorful everything is") { copy(palette = it) }
                    switch("Colorful marks", "Publishers and sections in colors of their own", Icons.Rounded.Style, p.cardColors) { copy(cardColors = it) }
                    choice("Contrast", Icons.Rounded.Contrast, Contrast.entries, p.contrast, Contrast::label) { copy(contrast = it) }
                    switch("Pure black", "Black background in the dark theme", Icons.Rounded.InvertColors, p.pureBlack) { copy(pureBlack = it) }
                },
                group("Shapes") {
                    choice("Headlines", Icons.Rounded.LineWeight, HeadlineStyle.entries, p.headlines, HeadlineStyle::label) { copy(headlines = it) }
                    choice("Corners", Icons.Rounded.RoundedCorner, Corners.entries, p.corners, Corners::label) { copy(corners = it) }
                    choice("Icon shape", Icons.Rounded.Interests, IconShape.entries, p.iconShape, IconShape::label) { copy(iconShape = it) }
                    choice("Background", Icons.Rounded.AutoAwesome, Backdrop.entries, p.backdrop, Backdrop::label, "What moves behind the cards") { copy(backdrop = it) }
                    choice("Top bar", Icons.Rounded.WebAsset, TopBar.entries, p.topBar, TopBar::label, "What it looks like once a page scrolls below it") { copy(topBar = it) }
                },
                group("Screen") { choice("Rotation", Icons.Rounded.ScreenRotation, ScreenLock.entries, p.screenLock, ScreenLock::label) { copy(screenLock = it) } },
            ),
        ),
        SettingPage(
            "motion", "Motion", "Speed, springs and vibration", Icons.Rounded.Animation, 45f, { MotionPreview(p) },
            listOf(
                group("Style") {
                    choice("Movement", Icons.Rounded.Gesture, MotionStyle.entries, p.motion, MotionStyle::label, "Springs that overshoot, or glide to a stop") { copy(motion = it) }
                    choice("Speed", Icons.Rounded.Speed, MotionSpeed.entries, p.motionSpeed, MotionSpeed::label) { copy(motionSpeed = it) }
                    switch("Reduce motion", "Turns off everything that moves only for its looks", Icons.Rounded.Animation, p.reduceMotion) { copy(reduceMotion = it) }
                },
                group("Touch") { choice("Vibration", Icons.Rounded.Vibration, HapticStrength.entries, p.haptics, HapticStrength::label) { copy(haptics = it) } },
            ),
        ),
        SettingPage(
            "news", "News and publishers", "Where stories come from, and how lists show them", Icons.Rounded.Newspaper, -45f,
            groups = listOf(
                group("Publishers") {
                    action("Choose publishers", "Switch them on and off, or add feeds of your own", Icons.Rounded.Newspaper, act.sources)
                    action("Hidden", "Words and publishers whose stories are never shown", Icons.Rounded.Block, act.hidden)
                    action("Import feeds", "From the OPML file of another reader", Icons.Rounded.FileDownload, act.importFeeds)
                    action("Export feeds", "As an OPML file", Icons.Rounded.FileUpload, act.exportFeeds)
                },
                group("Lists") {
                    choice("Cards", Icons.Rounded.ViewAgenda, Density.entries, p.density, Density::label, "Large pictures, small ones, or headlines alone") { copy(density = it) }
                    choice("Pictures", Icons.Rounded.Image, Pictures.entries, p.pictures, Pictures::label, "Each one is fetched from its publisher") { copy(pictures = it) }
                    switch("Summaries", "The first words of the story on large cards", Icons.Rounded.ShortText, p.summaries) { copy(summaries = it) }
                },
                group("Written briefing") {
                    switch("Sum up the news", "The biggest stories once a day, and once a week what the topics you follow brought", Icons.Rounded.AutoAwesome, p.written, enabled = there == There.READY) { copy(written = it) }
                    when (there) {
                        There.NO_APP -> action("Get Tritomite", "It keeps the language model for this, once for all your apps. The model works on the phone, so nothing you read is sent anywhere.", Icons.Rounded.FileDownload, act.tritomite)
                        There.NO_MODEL -> action("Get the language model", "In Tritomite, 2.6 GB. It works on the phone, so nothing you read is sent anywhere.", Icons.Rounded.FileDownload, act.tritomite)
                        There.READY -> action("Tritomite", "Writes with ${model ?: "its language model"}, on this phone", Icons.Rounded.Psychology, act.tritomite)
                    }
                },
                group("For you") {
                    switch("Leave out what I read", null, Icons.Rounded.DoneAll, p.hideRead) { copy(hideRead = it) }
                    action("Forget what I like", (if (liked.isEmpty()) "The app learns from what you open and what you read to the end." else "So far that is ${liked.joinToString(", ")}. The app learns it from what you open and read to the end.") + " It never leaves the phone.", Icons.Rounded.Psychology, act.forget)
                },
            ),
        ),
        SettingPage(
            "reading", "Reading", "Letters, paper and voice", Icons.Rounded.AutoStories, 160f, { ReadingPreview(p) },
            listOf(
                SettingGroup("Reader", readingRows(p, act.change).zip(listOf("Text size letters", "Line spacing", "Font sans serif mono", "Paper theme white sepia gray black background", "Speed of the voice read aloud")).map { (row, words) -> SettingRow(words.substringBefore(" letters"), words, row) }),
                group("Opening a story") {
                    choice("Stories open in", Icons.AutoMirrored.Rounded.Article, OpenIn.entries, p.openIn, OpenIn::label, "The reader has the text and pictures alone. Ads stay out of the web page too, but not out of your browser.") { copy(openIn = it) }
                    switch("Keep the screen on", "While a story is open", Icons.Rounded.ScreenLockPortrait, p.keepScreenOn) { copy(keepScreenOn = it) }
                },
            ),
        ),
        SettingPage(
            "ads", "Ads and trackers", "What is kept out of web pages", Icons.Rounded.Shield, -90f,
            groups = listOf(
                group("In web pages") {
                    switch("Block ads and trackers", "Stops what EasyList and EasyPrivacy name before it is fetched", Icons.Rounded.Block, p.blockAds) { copy(blockAds = it) }
                    switch("Hide cookie notices", "Without agreeing to them", Icons.Rounded.Cookie, p.hideCookies) { copy(hideCookies = it) }
                    switch("Scripts", "Without them pages are faster, and some stay empty", Icons.Rounded.Code, p.scripts) { copy(scripts = it) }
                },
                group("Filter lists") {
                    action("Update the filter lists", lists.ifEmpty { "EasyList and EasyPrivacy" }, Icons.Rounded.Sync, act.lists)
                    info("By themselves", "The app looks for newer lists every few days, together with the news.", Icons.Rounded.Schedule)
                },
                group("Sites with ads left on") {
                    for (site in p.adsOn.sorted()) action(site, "Touch to block ads there again", Icons.Rounded.Public) { act.change { copy(adsOn = adsOn - site) } }
                    if (p.adsOn.isEmpty()) info("None", "If a page does not work, touch the shield above it.", Icons.Rounded.Public)
                },
            ),
        ),
        SettingPage(
            "updates", "Updates and notifications", "In the background, without a connection and on the home screen", Icons.Rounded.NotificationsActive, -140f,
            groups = listOf(
                group("In the background") {
                    choice("Update every", Icons.Rounded.Sync, REFRESH.map { it.first }, p.refreshMinutes, { m -> REFRESH.first { it.first == m }.second }, "Android may put it off to save the battery") { copy(refreshMinutes = it) }
                    switch("On Wi-Fi only", "Saves mobile data", Icons.Rounded.Wifi, p.wifiOnly) { copy(wifiOnly = it) }
                    choice("Keep to read offline", Icons.Rounded.DownloadForOffline, listOf(0, 10, 25, 50), p.offline, { if (it == 0) "None" else "$it" }, "The text of the top stories, fetched with every update") { copy(offline = it) }
                    info("Last update", updated, Icons.Rounded.HourglassBottom)
                },
                group("On the home screen") {
                    action("Headlines widget", "The top stories, as many as fit", Icons.Rounded.Widgets, act.widget)
                    action("Biggest story widget", "What most publishers write about, with its picture", Icons.Rounded.Panorama, act.biggest)
                },
                group("Notifications") {
                    notice("Daily briefing", "The five biggest stories once a day", Icons.Rounded.WbTwilight, p.briefing) { copy(briefing = it) }
                    time(TimeOf.BRIEFING, Icons.Rounded.Schedule, p.briefingAt, h24, p.briefing)
                    notice("Big news", "What many publishers write about at once", Icons.Rounded.Campaign, p.bigNews) { copy(bigNews = it) }
                    notice("What I follow", "New stories about your topics and places", Icons.Rounded.Star, p.followAlerts) { copy(followAlerts = it) }
                    action("Send a sample", "To see and hear what they are like", Icons.Rounded.Notifications) { act.notify(act.sample) }
                    action("Sounds", "Each kind can have its own, in the settings of Android", Icons.Rounded.MusicNote, act.sounds)
                },
                group("At night") {
                    switch("Quiet hours", "Nothing rings; it waits until the morning", Icons.Rounded.Bedtime, p.quiet) { copy(quiet = it) }
                    time(TimeOf.QUIET_FROM, Icons.Rounded.DarkMode, p.quietFrom, h24, p.quiet)
                    time(TimeOf.QUIET_TO, Icons.Rounded.LightMode, p.quietTo, h24, p.quiet)
                },
            ),
        ),
        SettingPage(
            "data", "Backup and reset", "Keep your setup, or start afresh", Icons.Rounded.SettingsBackupRestore, 80f,
            groups = listOf(
                group("Backup") {
                    action("Back up", "What you follow, saved and set, in one file", Icons.Rounded.FileUpload, act.backUp)
                    action("Restore", "Puts back everything from a backup file", Icons.Rounded.FileDownload, act.restore)
                },
                group("Start afresh") { action("Reset settings", "Everything in Settings back to its default. What you follow and saved stays.", Icons.Rounded.RestartAlt, act.reset) },
            ),
        ),
        SettingPage(
            "about", "About", "Version, privacy and what it is built with", Icons.Rounded.Info, 20f, { AboutPreview() },
            listOf(
                group {
                    info("Scoop $version", "News without ads, accounts or tracking.", Icons.Rounded.Newspaper)
                    info("Privacy", "The app asks publishers for their feeds, articles and pictures, as a browser would. Searches, and the topics and places you follow, go to Bing News, or to Google News if Bing does not answer. What you read and like stays on the phone, and so does what a language model in Tritomite sums up.", Icons.Rounded.Lock)
                    action("Source code", "github.com/L0GIC0L/scoop, under the GNU General Public License 3", Icons.Rounded.Code) { act.browse("https://github.com/L0GIC0L/scoop") }
                },
                group("Built with") { for ((name, gives, url) in LIBRARIES) action(name, gives, Icons.Rounded.Code) { act.browse(url) } },
            ),
        ),
    )
}
