package com.l0gic0l.materialnews.ui.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Switches between a few views of the same thing: one pill, in which a smaller one slides to what is chosen. */
@Composable
fun PillSwitch(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val at by animateFloatAsState(selected.toFloat(), MaterialTheme.motionScheme.fastSpatialSpec(), label = "switch")
    // The pill is lower than the area that takes a touch.
    Box(modifier.height(48.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.selectableGroup().fillMaxHeight().drawBehind {
                val inset = 4.dp.toPx()
                val gap = 4.dp.toPx()
                fun pill(x: Float, y: Float, w: Float, h: Float, color: Color) = drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(h / 2))
                pill(0f, inset, size.width, size.height - 2 * inset, scheme.surfaceContainerHighest)
                val part = size.width / options.size
                // A spring that overshoots stays inside.
                pill((at * part).coerceIn(0f, size.width - part) + gap, inset + gap, part - 2 * gap, size.height - 2 * (inset + gap), scheme.primary)
            },
        ) {
            options.forEachIndexed { i, name ->
                val color by animateColorAsState(if (i == selected) scheme.onPrimary else scheme.onSurfaceVariant, label = "word")
                Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).selectable(i == selected, role = Role.RadioButton) { onSelect(i) }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(name, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
                }
            }
        }
    }
}
