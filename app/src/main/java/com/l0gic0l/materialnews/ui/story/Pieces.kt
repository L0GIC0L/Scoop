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
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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

/** Whether there is a picture to show for [story]. */
@Composable
fun hasPicture(story: Story): Boolean = story.image != null && LocalPictures.current

/** A picture from the web; [onGone] is called if there is none after all. */
@Composable
fun WebPicture(url: String, modifier: Modifier, shape: Shape, name: String? = null, scale: ContentScale = ContentScale.Crop, onGone: () -> Unit = {}) {
    val context = LocalContext.current
    AsyncImage(
        remember(url) { ImageRequest.Builder(context).data(url).crossfade(true).build() }, name,
        modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentScale = scale, onError = { onGone() },
    )
}

/** The picture of a story, or its section's symbol where there is none or it did not come. */
@Composable
fun StoryPicture(story: Story, modifier: Modifier, shape: Shape) {
    var gone by remember(story.image) { mutableStateOf(false) }
    val url = story.image
    if (url != null && !gone && LocalPictures.current) WebPicture(url, modifier, shape) { gone = true }
    else {
        val topic = story.topic ?: Topic.TOP
        val c = tint(topic.turn)
        Box(modifier.clip(shape).background(c.container), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(topic.icon, null, Modifier.fillMaxSize(0.36f), tint = c.onContainer.copy(alpha = 0.7f))
        }
    }
}

/** Offers the address of [story] to other apps. */
fun share(context: Context, story: Story) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, story.title).putExtra(Intent.EXTRA_TEXT, "${story.title}\n${Links.clean(story.url)}")
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
