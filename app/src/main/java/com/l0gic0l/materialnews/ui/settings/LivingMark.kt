@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.story.icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import com.l0gic0l.materialnews.ui.expressive.rememberMorphingShape
import com.l0gic0l.materialnews.ui.motion.decorativeMotion
import kotlinx.coroutines.delay

/**
 * The app's mark: a shape that turns into another one every few seconds, carrying the sign of another section each time.
 * A tap moves it on. It is only decoration, so TalkBack passes over it.
 */
@Composable
internal fun LivingMark(size: Dp, modifier: Modifier = Modifier, onTap: () -> Unit = {}) {
    val scheme = MaterialTheme.colorScheme
    val moving = decorativeMotion()
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(moving) {
        while (moving) {
            delay(3200)
            step++
        }
    }
    val shape = rememberMorphingShape(markShapes[step % markShapes.size], turn = 90f)
    val pop = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val ink = scheme.onPrimary
    Box(
        modifier
            .size(size)
            .clearAndSetSemantics {}
            .background(scheme.primary, shape)
            .clickable(interactionSource = null, indication = null) {
                step++
                onTap()
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(step, transitionSpec = { (scaleIn(pop, 0.2f) + fadeIn()) togetherWith (scaleOut(pop, 0.2f) + fadeOut()) }, label = "mark") { i ->
            Icon(markSigns[i % markSigns.size].icon, null, Modifier.size(size * 0.5f), tint = ink)
        }
    }
}

private val markShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie6Sided,
    MaterialShapes.Flower, MaterialShapes.SoftBurst, MaterialShapes.Cookie4Sided,
)

private val markSigns = Topic.entries
