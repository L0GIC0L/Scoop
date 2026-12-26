@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.materialnews.data.IconShape
import com.l0gic0l.materialnews.data.LookPreset
import com.l0gic0l.materialnews.data.ScreenTransition
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Topic
import com.l0gic0l.materialnews.ui.effects.PageBackdrop
import com.l0gic0l.materialnews.ui.effects.rememberParticleState
import com.l0gic0l.materialnews.ui.expressive.Badge
import com.l0gic0l.materialnews.ui.expressive.Fitting
import com.l0gic0l.materialnews.ui.expressive.RollingText
import com.l0gic0l.materialnews.ui.expressive.ShapeBadge
import com.l0gic0l.materialnews.ui.expressive.fitted
import com.l0gic0l.materialnews.ui.motion.decorativeMotion
import com.l0gic0l.materialnews.ui.motion.rememberSeconds
import com.l0gic0l.materialnews.ui.motion.reveal
import com.l0gic0l.materialnews.ui.read.paperColors
import com.l0gic0l.materialnews.ui.read.readerLetters
import com.l0gic0l.materialnews.ui.story.SourceMark
import com.l0gic0l.materialnews.ui.story.icon
import com.l0gic0l.materialnews.ui.story.turn
import com.l0gic0l.materialnews.ui.theme.LocalPrefs
import com.l0gic0l.materialnews.ui.theme.corner
import com.l0gic0l.materialnews.ui.theme.schemeOf
import com.l0gic0l.materialnews.ui.theme.tint
import kotlinx.coroutines.delay

/*
 * The card on top of a Settings page: a small working model of what the page changes. TalkBack skips
 * those that only show how something looks.
 */

@Composable
private fun PreviewCard(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceContainerHigh, content: @Composable () -> Unit) {
    Surface(shape = corner(28.dp), color = color, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = modifier.fillMaxWidth()) { content() }
}

/** The looks that change several settings at once, each as a small picture of itself. */
@Composable
internal fun LookPresetRow(prefs: UiPrefs, onPick: (LookPreset) -> Unit) {
    val systemDark = isSystemInDarkTheme()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (preset in LookPreset.entries) {
            val look = remember(preset, prefs) { preset.applyTo(prefs) }
            val scheme = remember(preset, systemDark) { schemeOf(preset.applyTo(UiPrefs()), systemDark) }
            PresetCard(preset, look, if (preset == LookPreset.WALLPAPER && prefs.dynamicColor) MaterialTheme.colorScheme else scheme, chosen = look == prefs) { onPick(preset) }
        }
    }
}

@Composable
private fun PresetCard(preset: LookPreset, look: UiPrefs, scheme: ColorScheme, chosen: Boolean, onClick: () -> Unit) {
    val corners = look.corners.factor
    val border by animateColorAsState(if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "preset")
    val shapes = when (look.iconShape) {
        IconShape.MIXED -> listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny)
        IconShape.COOKIE -> List(3) { MaterialShapes.Cookie9Sided }
        IconShape.CIRCLE -> List(3) { MaterialShapes.Circle }
        IconShape.SQUARE -> List(3) { MaterialShapes.Square }
    }
    Column(
        Modifier
            .width(112.dp)
            .clip(RoundedCornerShape(20.dp * corners))
            .background(scheme.background)
            .border(if (chosen) 3.dp else 1.dp, border, RoundedCornerShape(20.dp * corners))
            .selectable(chosen, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            shapes.zip(listOf(scheme.primary, scheme.tertiary, scheme.secondary)).forEach { (shape, color) -> Box(Modifier.size(22.dp).background(color, shape.toShape())) }
        }
        Box(Modifier.fillMaxWidth().height(16.dp).background(scheme.primaryContainer, RoundedCornerShape(8.dp * corners)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (chosen) Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.padding(end = 4.dp).size(16.dp))
            Fitting(preset.label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
        }
    }
}

/** Plays the screen change and a spring. It plays again after every change, and on a tap. */
@Composable
internal fun MotionPreview(prefs: UiPrefs) {
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(prefs.motion, prefs.motionSpeed, prefs.transition, prefs.arrival, prefs.reduceMotion) { round++ }
    PreviewCard {
        Box(Modifier.clickable(onClickLabel = "Play again") { round++ }) {
            Row(Modifier.height(190.dp).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ScreenModel(prefs.transition, round)
                Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("The way stories open", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 40.dp))
                    SpringModel(round)
                }
            }
            IconButton(onClick = { round++ }, modifier = Modifier.align(Alignment.TopEnd)) { Icon(Icons.Rounded.Replay, contentDescription = "Play again") }
        }
    }
}

/** A small phone on which a screen opens over the news. */
@Composable
private fun ScreenModel(kind: ScreenTransition, round: Int) {
    val scheme = MaterialTheme.colorScheme
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val open = remember { Animatable(1f) }
    LaunchedEffect(round) {
        open.snapTo(0f)
        delay(350)
        open.animateTo(1f, spec)
    }
    Box(Modifier.width(86.dp).fillMaxSize().clearAndSetSemantics {}.clip(corner(16.dp)).background(scheme.surfaceContainerLowest)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0..3) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..1) Box(Modifier.weight(1f).height(28.dp).background(if (row == 1 && i == 0) scheme.primary else scheme.primaryContainer, corner(8.dp)))
            }
        }
        Column(
            Modifier.fillMaxSize().graphicsLayer {
                val p = open.value
                when (kind) {
                    ScreenTransition.GROW -> {
                        scaleX = 0.2f + 0.8f * p
                        scaleY = scaleX
                        alpha = (p * 3f).coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0.28f, 0.34f)
                    }
                    ScreenTransition.SLIDE -> translationX = (1f - p) * size.width
                    ScreenTransition.RISE -> translationY = (1f - p) * size.height
                    ScreenTransition.FADE -> alpha = p.coerceIn(0f, 1f)
                }
            }.background(scheme.primary, corner(16.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.width(36.dp).height(8.dp).background(scheme.onPrimary, corner(4.dp)))
            for (i in 0..2) Box(Modifier.fillMaxWidth().height(20.dp).background(scheme.onPrimary.copy(alpha = 0.25f), corner(6.dp)))
        }
    }
}

/** A badge that jumps from one end of a track to the other. */
@Composable
private fun SpringModel(round: Int) {
    val scheme = MaterialTheme.colorScheme
    val at by animateFloatAsState(if (round % 2 == 0) 0f else 1f, MaterialTheme.motionScheme.slowSpatialSpec(), label = "spring")
    BoxWithConstraints(Modifier.padding(end = 40.dp).fillMaxWidth().height(48.dp).clearAndSetSemantics {}, contentAlignment = Alignment.CenterStart) {
        val run = maxWidth - 44.dp
        Box(Modifier.fillMaxWidth().height(6.dp).background(scheme.primaryContainer, corner(3.dp)))
        ShapeBadge(Icons.Rounded.Newspaper, Badge.COOKIE, scheme.primary, scheme.onPrimary, Modifier.graphicsLayer { translationX = run.toPx() * at; rotationZ = at * 180f }, size = 44.dp)
    }
}

/** A story on its background: colors, corners, shapes and headlines at a glance. */
@Composable
internal fun LookPreview() {
    val prefs = LocalPrefs.current
    val scheme = MaterialTheme.colorScheme
    PreviewCard(Modifier.clearAndSetSemantics {}, scheme.background) {
        Box(Modifier.height(168.dp).clipToBounds()) {
            PageBackdrop(prefs.backdrop, rememberParticleState(), Modifier.fillMaxSize())
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).fillMaxSize().clip(corner(24.dp)).background(scheme.surfaceContainer).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SourceMark("The Daily")
                        Text("The Daily · 5 min", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                    Text("This is what a headline looks like", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight(prefs.headlines.weight), color = scheme.onSurface)
                }
                Column(Modifier.width(72.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    for (t in listOf(Topic.WORLD, Topic.SCIENCE)) {
                        val c = tint(t.turn)
                        Box(Modifier.fillMaxWidth().height(68.dp).clip(corner(20.dp)).background(scheme.surfaceContainer), contentAlignment = Alignment.Center) { ShapeBadge(t.icon, if (t == Topic.WORLD) Badge.COOKIE else Badge.CLOVER, c.container, c.onContainer, size = 44.dp) }
                    }
                }
            }
        }
    }
}

/** A few lines on the paper of the reader. */
@Composable
internal fun ReadingPreview(prefs: UiPrefs) {
    val colors = paperColors(prefs.paper)
    PreviewCard(Modifier.clearAndSetSemantics {}, colors.paper) {
        Column(Modifier.heightIn(min = 130.dp, max = 190.dp).clipToBounds().padding(16.dp)) {
            Text("The quick brown fox", style = readerLetters(prefs, 22f, 1.24f), fontWeight = FontWeight.Bold, color = colors.ink)
            Text("jumps over the lazy dog, and nobody has to look at an ad while it does.", style = readerLetters(prefs), color = colors.ink, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** The app's mark, for the About page. */
@Composable
internal fun AboutPreview() {
    PreviewCard {
        Column(Modifier.fillMaxWidth().heightIn(min = 170.dp).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            LivingMark(96.dp)
            Text("Material News", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        }
    }
}
