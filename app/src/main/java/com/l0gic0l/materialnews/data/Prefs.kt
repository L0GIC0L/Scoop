package com.l0gic0l.materialnews.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * How everything is stored. Fields still at their default are left out, and a value this version does
 * not know, such as a choice added by a newer one, falls back to the default instead of failing.
 */
val StateJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
    coerceInputValues = true
}

/** How much of each story the lists show. */
enum class Density(val label: String) { CARDS("Cards"), COMFY("Comfy"), COMPACT("Compact") }

/** When pictures are fetched. */
enum class Pictures(val label: String) { ALWAYS("Always"), WIFI("On Wi-Fi"), NEVER("Never") }

/** What a story opens in. */
enum class OpenIn(val label: String) { READER("Reader"), PAGE("Web page"), BROWSER("Browser") }

/** The letters of the reader. */
enum class ReaderFont(val label: String) { SANS("Sans"), SERIF("Serif"), MONO("Mono") }

/** The paper of the reader. */
enum class Paper(val label: String) { THEME("Theme"), WHITE("White"), SEPIA("Sepia"), GRAY("Gray"), BLACK("Black") }

@Serializable
data class UiPrefs(
    // Look
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Black backgrounds in the dark theme. */
    val pureBlack: Boolean = false,
    val accent: AccentColor = AccentColor.BLUE,
    /** Degrees the default palette is turned by when [accent] is CUSTOM. */
    val customHue: Float = 0f,
    val palette: PaletteStyle = PaletteStyle.VIBRANT,
    val contrast: Contrast = Contrast.NORMAL,
    val corners: Corners = Corners.ROUND,
    val iconShape: IconShape = IconShape.MIXED,
    val headlines: HeadlineStyle = HeadlineStyle.MEDIUM,
    /** Each section's badge in a color of its own. */
    val cardColors: Boolean = true,
    val backdrop: Backdrop = Backdrop.GLOW,
    val topBar: TopBar = TopBar.EDGE,
    val screenLock: ScreenLock = ScreenLock.AUTO,

    // Motion
    val motion: MotionStyle = MotionStyle.BOUNCY,
    val motionSpeed: MotionSpeed = MotionSpeed.NORMAL,
    val arrival: Arrival = Arrival.POP,
    /** Turns off everything that moves only for its looks. */
    val reduceMotion: Boolean = false,
    val haptics: HapticStrength = HapticStrength.MEDIUM,

    // Lists
    val density: Density = Density.CARDS,
    val pictures: Pictures = Pictures.ALWAYS,
    val summaries: Boolean = true,
    /** Leaves out of For you what was read. */
    val hideRead: Boolean = false,
    /** Has the language model in Tritomite, if there is one, sum up the biggest stories once a day. */
    val written: Boolean = true,

    // Reading
    val openIn: OpenIn = OpenIn.READER,
    val readerFont: ReaderFont = ReaderFont.SANS,
    /** Percent of the usual size. */
    val readerSize: Int = 100,
    /** Percent of the size of the letters. */
    val readerSpacing: Int = 155,
    val paper: Paper = Paper.THEME,
    val keepScreenOn: Boolean = true,
    /** Percent of the usual speed. */
    val voiceSpeed: Int = 100,

    // Ads
    val blockAds: Boolean = true,
    val hideCookies: Boolean = true,
    /** Without scripts most pages are bare, and fast. */
    val scripts: Boolean = true,
    /** Sites whose ads are left on. */
    val adsOn: Set<String> = emptySet(),

    // Updates
    /** Minutes between background updates; 0 turns them off. */
    val refreshMinutes: Int = 60,
    val wifiOnly: Boolean = false,
    /** How many of the top stories are kept to read without a connection. */
    val offline: Int = 0,
    val briefing: Boolean = false,
    /** Minutes after midnight. */
    val briefingAt: Int = 7 * 60 + 30,
    /** Tells of new stories in the topics that are followed. */
    val followAlerts: Boolean = false,
    /** Tells of what many publishers write about at once. */
    val bigNews: Boolean = false,
    val quiet: Boolean = true,
    val quietFrom: Int = 22 * 60,
    val quietTo: Int = 7 * 60,
) {
    val accentHue get() = if (accent == AccentColor.CUSTOM) customHue else accent.hueShift
}
