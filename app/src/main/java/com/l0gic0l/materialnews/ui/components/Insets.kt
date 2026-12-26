package com.l0gic0l.materialnews.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** App bar insets that also keep clear of display cutouts in landscape. */
val appBarInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

/** What the phone draws along the bottom. A page scrolls on under the navigation bar and ends above it; a keypad stands above it. */
val bottomInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)

/** How much of the bottom of a page the app's own floating bar covers. */
val LocalBarBelow = compositionLocalOf { 0.dp }

/** How much of the top of a page its bar covers. What scrolls adds this to its beginning, so that it can go on under the bar. */
val LocalBarAbove = compositionLocalOf { PaddingValues() }

/** What the bars along the bottom cover, to add to the end of a list. */
val barRoom: Dp
    @Composable get() = bottomInsets.exclude(WindowInsets.ime).asPaddingValues().calculateBottomPadding() + LocalBarBelow.current

/** [above] and some more, asked for only when something is laid out, so that a bar that shrinks redraws nothing. */
data class ListRoom(val above: PaddingValues, val side: Dp, val top: Dp, val bottom: Dp) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = side
    override fun calculateRightPadding(layoutDirection: LayoutDirection) = side
    override fun calculateTopPadding() = above.calculateTopPadding() + top
    override fun calculateBottomPadding() = bottom
}

/** A page that goes on under the bars of a Scaffold, but stays clear of its sides and of Android's keyboard. */
@Composable
fun UnderBars(scaffold: PaddingValues, page: @Composable (Modifier) -> Unit) {
    val direction = LocalLayoutDirection.current
    val sides = PaddingValues(start = scaffold.calculateStartPadding(direction), end = scaffold.calculateEndPadding(direction))
    val above = remember(scaffold) { ListRoom(scaffold, 0.dp, 0.dp, 0.dp) }
    CompositionLocalProvider(LocalBarAbove provides above) { page(Modifier.padding(sides).consumeWindowInsets(sides).consumeWindowInsets(above).imePadding()) }
}

/** The part of a page that starts below its bar, for what does not scroll. */
@Composable
fun BelowBar(modifier: Modifier, page: @Composable (Modifier) -> Unit) {
    val above = LocalBarAbove.current
    CompositionLocalProvider(LocalBarAbove provides PaddingValues()) { page(modifier.padding(above)) }
}
