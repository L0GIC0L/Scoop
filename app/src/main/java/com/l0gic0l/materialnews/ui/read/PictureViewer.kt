@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.read

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

/** How far a picture of [size] at [zoom] can be moved before its [frame] shows what is beside it. */
internal fun held(move: Offset, zoom: Float, frame: Size): Offset {
    val x = frame.width * (zoom - 1) / 2
    val y = frame.height * (zoom - 1) / 2
    return Offset(move.x.coerceIn(-x, x), move.y.coerceIn(-y, y))
}

/** A picture of a story on the whole screen: two fingers or two taps bring it closer. */
@Composable
fun PictureViewer(url: String, words: String, onClose: () -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val scope = rememberCoroutineScope()
        val zoom = remember { Animatable(1f) }
        val move = remember { Animatable<Offset, AnimationVector2D>(Offset.Zero, Offset.VectorConverter) }
        val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        val glide = MaterialTheme.motionScheme.defaultSpatialSpec<Offset>()
        var frame by remember { mutableStateOf(Size.Zero) }
        Box(
            Modifier.fillMaxSize().background(Color.Black).testTag("picture").onSizeChanged { frame = it.toSize() }
                .pointerInput(Unit) {
                    detectTransformGestures { at, pan, by, _ ->
                        val before = zoom.value
                        val after = (before * by).coerceIn(1f, MOST)
                        // What lies between the fingers stays there.
                        val middle = at - Offset(size.width / 2f, size.height / 2f)
                        val to = held((move.value - middle) * (after / before) + middle + pan, after, size.toSize())
                        scope.launch { zoom.snapTo(after); move.snapTo(to) }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { at ->
                        val closer = zoom.value < 1.5f
                        val middle = at - Offset(size.width / 2f, size.height / 2f)
                        scope.launch { zoom.animateTo(if (closer) CLOSER else 1f, spring) }
                        scope.launch { move.animateTo(if (closer) held(middle * (1 - CLOSER), CLOSER, size.toSize()) else Offset.Zero, glide) }
                    })
                },
        ) {
            AsyncImage(url, words.ifEmpty { "Picture" }, Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom.value; scaleY = zoom.value
                translationX = move.value.x; translationY = move.value.y
            }, contentScale = ContentScale.Fit)
            // Closer, only the picture counts.
            if (words.isNotEmpty() && zoom.value < 1.05f) Text(
                words, Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
                color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
            FilledIconButton(onClose, Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp), colors = IconButtonDefaults.filledIconButtonColors(Color.Black.copy(alpha = 0.55f), Color.White)) { Icon(Icons.Rounded.Close, "Close the picture") }
        }
    }
}

private const val MOST = 6f
private const val CLOSER = 2.5f
