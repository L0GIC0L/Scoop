package com.l0gic0l.materialnews.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.ui.theme.LocalCorners

/**
 * How screens open and close, the same as folders in FileFold. A new screen slides in from the right. On the way back
 * the open one shrinks a little, rounds its corners and slides off, and the one before shows behind it. The back
 * gesture plays the same with the finger, so it can be watched, and called off.
 */
class ScreenMotion {
    internal lateinit var slide: FiniteAnimationSpec<IntOffset>
    internal lateinit var shrink: FiniteAnimationSpec<Float>

    /** The screen that is on its way back, whose corners are rounded. */
    internal var leaving: String? = null

    fun enter(): EnterTransition = slideInHorizontally(slide) { (it * COMES).toInt() } + fadeIn(tween(200, 50))

    /** The screen left behind when another opens over it. */
    fun exit(): ExitTransition {
        leaving = null
        return slideOutHorizontally(slide) { (-it * BEHIND).toInt() } + fadeOut(tween(150))
    }

    /** The screen that comes back when the one over it closes. */
    fun popEnter(): EnterTransition = slideInHorizontally(slide) { (-it * BEHIND).toInt() } + fadeIn(tween(250))

    fun popExit(id: String): ExitTransition {
        leaving = id
        return slideOutHorizontally(slide) { (it * GOES).toInt() } + scaleOut(shrink, SMALL) + fadeOut(fade)
    }

    companion object {
        /** How far screens move, in parts of their width. */
        const val COMES = 1 / 6f
        const val GOES = 1 / 5f
        const val BEHIND = 1 / 12f

        /** The size of a screen that leaves. */
        const val SMALL = 0.9f

        /** It stays solid until late, or two pages of text would lie over each other while the finger holds it. */
        val fade: FiniteAnimationSpec<Float> = tween(150, 250)

        /** How far the finger takes a story along. The rest, in which it fades, comes when the finger lets go. */
        const val HELD = 0.6f

        /** Less for a panel beside the pages, which slides off by its whole width. */
        const val HELD_BESIDE = 0.2f
        val ROUND = 28.dp
    }
}

@Composable
fun rememberScreenMotion(): ScreenMotion {
    val scheme = MaterialTheme.motionScheme
    return remember { ScreenMotion() }.also {
        it.slide = scheme.defaultSpatialSpec()
        it.shrink = scheme.defaultSpatialSpec()
    }
}

/** Rounds the corners of the screen [id] while it leaves, like a card that is put down. */
@Composable
fun Modifier.roundedOnTheWayBack(scope: AnimatedVisibilityScope, motion: ScreenMotion, id: String): Modifier {
    val full = ScreenMotion.ROUND * LocalCorners.current
    val round by scope.transition.animateDp(label = "round") { if (it == EnterExitState.PostExit) full else 0.dp }
    return graphicsLayer {
        if (round > 0.dp && motion.leaving == id) {
            shape = RoundedCornerShape(round)
            clip = true
        }
    }
}
