package com.l0gic0l.materialnews.data

import kotlin.random.Random

/**
 * Looks that set several choices at once. A preset starts from the default look, so what it does not
 * mention goes back to normal; settings that are not about looks stay as they are.
 */
enum class LookPreset(val label: String, private val change: UiPrefs.() -> UiPrefs) {
    WALLPAPER("Material You", { this }),
    SUNRISE("Sunrise", {
        copy(accent = AccentColor.ORANGE, palette = PaletteStyle.PLAYFUL, corners = Corners.EXTRA, backdrop = Backdrop.GLOW, headlines = HeadlineStyle.HEAVY, transition = ScreenTransition.RISE)
    }),
    OCEAN("Ocean", {
        copy(accent = AccentColor.CYAN, corners = Corners.ROUND, iconShape = IconShape.CIRCLE, backdrop = Backdrop.WAVES, arrival = Arrival.WIPE, headlines = HeadlineStyle.LIGHT)
    }),
    MEADOW("Meadow", { copy(accent = AccentColor.GREEN, palette = PaletteStyle.SOFT, iconShape = IconShape.COOKIE, backdrop = Backdrop.SHAPES, arrival = Arrival.RISE) }),
    CANDY("Candy", {
        copy(theme = ThemeMode.LIGHT, accent = AccentColor.PINK, palette = PaletteStyle.PLAYFUL, corners = Corners.EXTRA, backdrop = Backdrop.SHAPES, headlines = HeadlineStyle.HEAVY)
    }),
    STORM("Storm", {
        copy(theme = ThemeMode.DARK, accent = AccentColor.PURPLE, backdrop = Backdrop.SPARKS, headlines = HeadlineStyle.HEAVY)
    }),
    MIDNIGHT("Midnight", { copy(theme = ThemeMode.DARK, pureBlack = true, accent = AccentColor.BLUE, backdrop = Backdrop.NONE, headlines = HeadlineStyle.LIGHT) }),
    TERMINAL("Terminal", {
        copy(theme = ThemeMode.DARK, pureBlack = true, accent = AccentColor.GREEN, corners = Corners.SHARP, iconShape = IconShape.SQUARE, backdrop = Backdrop.NONE, cardColors = false,
            arrival = Arrival.WIPE, transition = ScreenTransition.FADE, motion = MotionStyle.SMOOTH)
    }),
    PAPER("Paper", {
        copy(theme = ThemeMode.LIGHT, palette = PaletteStyle.MONO, contrast = Contrast.MEDIUM, corners = Corners.SOFT, iconShape = IconShape.SQUARE, backdrop = Backdrop.NONE, cardColors = false,
            arrival = Arrival.RISE, transition = ScreenTransition.SLIDE, motion = MotionStyle.SMOOTH)
    }),
    ;

    /** [prefs] with this look. The presets have colors of their own, so wallpaper colors go off, except for the default. */
    fun applyTo(prefs: UiPrefs): UiPrefs = prefs.withLookOf(UiPrefs(dynamicColor = this == WALLPAPER)).change()
}

/** These preferences with everything about the look and the movement taken from [other]. */
fun UiPrefs.withLookOf(other: UiPrefs) = copy(
    theme = other.theme, dynamicColor = other.dynamicColor, pureBlack = other.pureBlack, accent = other.accent, customHue = other.customHue,
    palette = other.palette, contrast = other.contrast, corners = other.corners, iconShape = other.iconShape, headlines = other.headlines,
    cardColors = other.cardColors, backdrop = other.backdrop, motion = other.motion, transition = other.transition, arrival = other.arrival,
)

/** A look put together by chance. Contrast stays as it was, for anyone who needs it. */
fun UiPrefs.surprise(random: Random = Random): UiPrefs = copy(
    dynamicColor = false,
    accent = AccentColor.CUSTOM, customHue = random.nextInt(72) * 5f,
    palette = listOf(PaletteStyle.VIBRANT, PaletteStyle.PLAYFUL, PaletteStyle.SOFT).random(random),
    corners = Corners.entries.random(random), iconShape = IconShape.entries.random(random),
    headlines = HeadlineStyle.entries.random(random),
    backdrop = (Backdrop.entries - Backdrop.NONE).random(random),
    transition = ScreenTransition.entries.random(random), arrival = (Arrival.entries - Arrival.NONE).random(random),
)
