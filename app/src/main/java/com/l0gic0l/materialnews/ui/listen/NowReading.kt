package com.l0gic0l.materialnews.ui.listen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.materialnews.listen.OnAir
import com.l0gic0l.materialnews.listen.Radio
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.ui.expressive.PopIcon
import com.l0gic0l.materialnews.ui.theme.corner

/** How much room [NowReading] takes above the bar with the places. */
val READING_BAR = 72.dp

/** The story that is being read aloud, with what one needs while listening. A touch opens it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NowReading(radio: Radio, air: OnAir?, onOpen: (Story) -> Unit, modifier: Modifier = Modifier) {
    // What is leaving is still to be seen on its way out.
    var last by remember { mutableStateOf(air) }
    SideEffect { if (air != null) last = air }
    AnimatedVisibility(air != null, modifier, fadeIn() + expandVertically(expandFrom = Alignment.Bottom), fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)) {
        val a = air ?: last ?: return@AnimatedVisibility
        val story = a.item.story
        Box(Modifier.fillMaxWidth().height(READING_BAR).padding(horizontal = 12.dp, vertical = 4.dp), Alignment.Center) {
            Surface({ onOpen(story) }, Modifier.widthIn(max = 640.dp).fillMaxWidth(), shape = corner(24.dp), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shadowElevation = 3.dp) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp), Alignment.Center) { if (a.loading) LoadingIndicator(color = LocalContentColor.current) else Icon(Icons.Rounded.Headphones, null) }
                    Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
                        Text(story.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${a.at + 1} of ${a.items.size} · ${story.source}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(radio::toggle) { PopIcon(if (a.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (a.playing) "Pause the news" else "Go on with the news") }
                    if (a.at < a.items.lastIndex) IconButton(radio::next) { Icon(Icons.Rounded.SkipNext, "Next story") }
                    IconButton(radio::stop) { Icon(Icons.Rounded.Close, "Stop the news") }
                }
            }
        }
    }
}
