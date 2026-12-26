package com.l0gic0l.materialnews.ui.story

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.l0gic0l.materialnews.news.Links
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.ago
import com.l0gic0l.materialnews.ui.theme.tint
import kotlin.math.absoluteValue

/** Whether pictures may be fetched, by the settings and the connection. */
val LocalPictures = compositionLocalOf { true }

/** The time everything on the screen is told from; it moves on every minute. */
val LocalNow = compositionLocalOf { 0L }

val Topic.icon: ImageVector get() = when (this) {
    Topic.TOP -> Icons.Rounded.Newspaper
    Topic.US -> Icons.Rounded.Flag
    Topic.WORLD -> Icons.Rounded.Public
    Topic.BUSINESS -> Icons.Rounded.AccountBalance
    Topic.TECHNOLOGY -> Icons.Rounded.Memory
    Topic.LINUX -> Icons.Rounded.Terminal
    Topic.SCIENCE -> Icons.Rounded.Biotech
    Topic.HEALTH -> Icons.Rounded.HealthAndSafety
    Topic.SPORTS -> Icons.Rounded.SportsBasketball
    Topic.ENTERTAINMENT -> Icons.Rounded.TheaterComedy
}

/** Degrees round the color wheel from the theme's own color, for each section its own. */
val Topic.turn: Float get() = ordinal * 41f

private fun turnOf(name: String) = (name.hashCode().absoluteValue % 12) * 30f

/** The first letter of a publisher on a shape in a color of its own. Fetching real logos would tell someone what is read. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SourceMark(name: String, size: Dp = 22.dp) {
    val c = tint(turnOf(name))
    val shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Circle, MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Cookie4Sided)
    Box(Modifier.size(size).background(c.strong, shapes[name.hashCode().absoluteValue % shapes.size].toShape()).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Text(name.removePrefix("The ").take(1).uppercase(), color = c.onStrong, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize * (size / 22.dp)))
    }
}

/** Who published it and how long ago. */
@Composable
fun SourceLine(story: Story, modifier: Modifier = Modifier, mark: Boolean = true) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (mark) SourceMark(story.source)
        Text(story.source, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Text("· ${ago(story.at, LocalNow.current)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Whether [story] gets a picture. One without any gets a drawn one, unless pictures are switched off or have to wait for Wi-Fi. */
@Composable
fun hasPicture(): Boolean = LocalPictures.current

/** A picture from the web; [onGone] is called if there is none after all, or if it is far too small for its place. */
@Composable
fun WebPicture(url: String, modifier: Modifier, shape: Shape, name: String? = null, scale: ContentScale = ContentScale.Crop, paper: Color = MaterialTheme.colorScheme.surfaceContainerHighest, onGone: () -> Unit = {}) {
    val context = LocalContext.current
    var width by remember { mutableIntStateOf(0) }
    AsyncImage(
        remember(url) { ImageRequest.Builder(context).data(url).crossfade(true).build() }, name,
        modifier.onSizeChanged { width = it.width }.clip(shape).background(paper), contentScale = scale,
        onSuccess = { if (it.result.image.width * STRETCH < width) onGone() }, onError = { onGone() },
    )
}

/** A picture stretched to more than this many times its size is a blur. */
private const val STRETCH = 5

/** The picture of a story. Until it is there, and if it never comes, there is a drawn one. */
@Composable
fun StoryPicture(story: Story, modifier: Modifier, shape: Shape) {
    var gone by remember(story.image) { mutableStateOf(false) }
    val url = story.image
    Box(modifier.clip(shape)) {
        DrawnPicture(story, Modifier.fillMaxSize())
        if (url != null && !gone && LocalPictures.current) WebPicture(url, Modifier.fillMaxSize(), RectangleShape, paper = Color.Transparent) { gone = true }
    }
}

/** A picture made on the phone: the symbol of the section over large soft shapes, whose kind, place and color the address of the story picks. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DrawnPicture(story: Story, modifier: Modifier) {
    val topic = story.topic ?: Topic.TOP
    val seed = story.url.hashCode()
    val c = tint(topic.turn + (seed.mod(7) - 3) * 8f)
    val kinds = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Flower, MaterialShapes.Cookie6Sided, MaterialShapes.SoftBurst, MaterialShapes.Circle, MaterialShapes.Pill)
    val large = kinds[seed.mod(kinds.size)].toShape()
    val small = kinds[(seed / 11).mod(kinds.size)].toShape()
    val left = (seed / 5).mod(2) == 0
    val high = (seed / 3).mod(2) == 0
    Box(
        modifier.background(Brush.linearGradient(listOf(c.container, lerp(c.container, c.strong, 0.4f)))).clipToBounds().drawBehind {
            fun put(shape: Shape, part: Float, x: Float, y: Float, alpha: Float) {
                val side = size.maxDimension * part
                translate(size.width * x - side / 2, size.height * y - side / 2) { drawOutline(shape.createOutline(Size(side, side), layoutDirection, this), c.onContainer, alpha) }
            }
            put(large, 0.8f, if (left) 0.1f else 0.9f, if (high) 0.15f else 0.85f, 0.10f)
            put(small, 0.42f, if (left) 0.88f else 0.12f, if (high) 0.9f else 0.1f, 0.14f)
        },
        contentAlignment = Alignment.Center,
    ) { Icon(topic.icon, null, Modifier.fillMaxSize(0.42f), tint = c.onContainer.copy(alpha = 0.85f)) }
}

/** Offers the address of [story] to other apps. */
fun share(context: Context, story: Story) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, story.title).putExtra(Intent.EXTRA_TEXT, "${story.title}\n${Links.clean(story.url)}")
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
