@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.materialnews.ui.read

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l0gic0l.materialnews.data.Paper
import com.l0gic0l.materialnews.data.ReaderFont
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.reader.Block
import com.l0gic0l.materialnews.reader.BlockKind
import com.l0gic0l.materialnews.reader.Style
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.adaptive.LocalRoom
import com.l0gic0l.materialnews.ui.components.barRoom
import com.l0gic0l.materialnews.ui.expressive.Stack
import com.l0gic0l.materialnews.ui.settings.ChoiceRow
import com.l0gic0l.materialnews.ui.settings.PercentRow
import com.l0gic0l.materialnews.ui.story.LocalPictures
import com.l0gic0l.materialnews.ui.story.SourceLine
import com.l0gic0l.materialnews.ui.story.WebPicture
import com.l0gic0l.materialnews.ui.theme.LocalPrefs
import com.l0gic0l.materialnews.ui.theme.corner
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the reader writes on, and with. */
class PaperColors(val paper: Color, val ink: Color, val faint: Color, val accent: Color, val raised: Color)

@Composable
fun paperColors(paper: Paper): PaperColors {
    val s = MaterialTheme.colorScheme
    return when (paper) {
        Paper.THEME -> PaperColors(s.surface, s.onSurface, s.onSurfaceVariant, s.primary, s.surfaceContainerHigh)
        Paper.WHITE -> PaperColors(Color.White, Color(0xFF1B1B1F), Color(0xFF5B5B63), Color(0xFF2A55B8), Color(0xFFF1F1F6))
        Paper.SEPIA -> PaperColors(Color(0xFFF7EEDC), Color(0xFF3A2F1E), Color(0xFF6E5F47), Color(0xFF8A4B12), Color(0xFFECDFC5))
        Paper.GRAY -> PaperColors(Color(0xFF2B2D31), Color(0xFFDCDDE1), Color(0xFFA9ABB3), Color(0xFFA9C2FF), Color(0xFF3A3C42))
        Paper.BLACK -> PaperColors(Color.Black, Color(0xFFD6D6DA), Color(0xFF9A9AA2), Color(0xFFA9C2FF), Color(0xFF17171A))
    }
}

private fun UiPrefs.family() = when (readerFont) { ReaderFont.SANS -> FontFamily.SansSerif; ReaderFont.SERIF -> FontFamily.Serif; ReaderFont.MONO -> FontFamily.Monospace }

internal fun readerLetters(prefs: UiPrefs, size: Float = 17f, spacing: Float = prefs.readerSpacing / 100f) = prefs.letters(size, spacing)

private fun UiPrefs.letters(size: Float = 17f, spacing: Float = readerSpacing / 100f) = (size * readerSize / 100f).let { TextStyle(fontFamily = family(), fontSize = it.sp, lineHeight = (it * spacing).sp) }

/**
 * The text of a story as a page to scroll. [spoken] is the block that is being read aloud. [onEnd] is called once most of it has been read.
 * It begins [place] paragraphs down, where it was left the last time; [onBackThere] tells so, with the way to the top. [onPlace] says where the person is. */
@Composable
fun ArticleView(story: Story, article: Article, colors: PaperColors, spoken: Int?, onImage: (String, String) -> Unit, onEnd: () -> Unit = {}, place: Int = 0, onPlace: (Int) -> Unit = {}, onBackThere: (() -> Unit) -> Unit = {}) {
    val prefs = LocalPrefs.current
    // A line or two down is no place to come back to.
    val from = place.takeIf { it in 2..article.blocks.size } ?: 0
    val list = rememberLazyListState(from)
    val scope = rememberCoroutineScope()
    var told by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (from > 0 && !told) { told = true; onBackThere { scope.launch { list.animateScrollToItem(0) } } } }
    val leave by rememberUpdatedState(onPlace)
    LaunchedEffect(list) {
        // Whoever has come to the end begins at the top the next time.
        @OptIn(FlowPreview::class)
        snapshotFlow { if (list.canScrollForward) list.firstVisibleItemIndex else 0 }.drop(1).debounce(700).collect { leave(it) }
    }
    DisposableEffect(list) { onDispose { if (list.layoutInfo.totalItemsCount > 0) leave(if (list.canScrollForward) list.firstVisibleItemIndex else 0) } }
    val done by remember { derivedStateOf { list.layoutInfo.let { i -> val last = i.visibleItemsInfo.lastOrNull(); if (last == null || i.totalItemsCount < 2) 0f else if (!list.canScrollForward) 1f else (last.index.toFloat() / i.totalItemsCount) } } }
    LaunchedEffect(story.url) {
        // Whoever only leafs through to the end has not read it.
        delay(8_000)
        snapshotFlow { done }.first { it >= 0.75f }
        onEnd()
    }
    // The voice takes the page along.
    LaunchedEffect(spoken) { if (spoken != null && list.layoutInfo.visibleItemsInfo.none { it.index == spoken + 1 && it.offset < list.layoutInfo.viewportEndOffset * 2 / 3 }) list.animateScrollToItem(spoken + 1, -120) }
    Box(Modifier.fillMaxSize().background(colors.paper), contentAlignment = Alignment.TopCenter) {
        SelectionContainer {
            LazyColumn(Modifier.widthIn(max = 760.dp).fillMaxSize(), list, PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp + barRoom)) {
                item("title") {
                    Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SourceLine(story, color = colors.faint)
                        Text(story.title.ifEmpty { article.title }, style = prefs.letters(27f, 1.24f), fontWeight = FontWeight.Bold, color = colors.ink, modifier = Modifier.semantics { heading() })
                        Text(listOfNotNull(article.byline ?: story.author, "${article.minutes} min read").joinToString("  ·  "), style = MaterialTheme.typography.labelLarge, color = colors.faint)
                    }
                }
                itemsIndexed(article.blocks) { i, block -> BlockView(block, colors, prefs, i == spoken, onImage) }
                item("end") {
                    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = colors.faint.copy(alpha = 0.3f))
                        Text("From ${story.source}, ${story.host}", style = MaterialTheme.typography.labelLarge, color = colors.faint)
                    }
                }
            }
        }
        // A panel has round corners, so there the line keeps to the width of the text.
        LinearProgressIndicator({ done }, (if (LocalRoom.current.pair) Modifier.widthIn(max = 760.dp).padding(horizontal = 20.dp) else Modifier).fillMaxWidth().height(3.dp), color = colors.accent, trackColor = Color.Transparent, drawStopIndicator = {})
    }
}

@Composable
private fun BlockView(block: Block, colors: PaperColors, prefs: UiPrefs, spoken: Boolean, onImage: (String, String) -> Unit) {
    val ground by animateColorAsState(if (spoken) colors.raised else Color.Transparent, label = "spoken")
    val text = remember(block, colors.accent) { styled(block, colors) }
    val body = prefs.letters()
    Box(Modifier.fillMaxWidth().background(ground, corner(12.dp))) {
        when (block.kind) {
            BlockKind.TEXT -> Text(text, style = body, color = colors.ink, modifier = Modifier.padding(vertical = 9.dp))
            BlockKind.HEADING -> Text(text, style = prefs.letters(if (block.level <= 2) 22f else 19f, 1.3f), fontWeight = FontWeight.Bold, color = colors.ink, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp).semantics { heading() })
            BlockKind.QUOTE -> Row(Modifier.height(IntrinsicSize.Min).padding(vertical = 9.dp)) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(colors.accent, corner(2.dp)))
                Text(text, style = body, fontStyle = FontStyle.Italic, color = colors.ink, modifier = Modifier.padding(start = 16.dp))
            }
            BlockKind.ITEM -> Row(Modifier.padding(start = (block.level * 20).dp, top = 4.dp, bottom = 4.dp)) {
                Text(block.number?.let { "$it." } ?: "•", style = body, color = colors.accent, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 24.dp).padding(end = 6.dp))
                Text(text, style = body, color = colors.ink)
            }
            BlockKind.CODE -> Box(Modifier.padding(vertical = 9.dp).fillMaxWidth().background(colors.raised, corner(12.dp)).horizontalScroll(rememberScrollState()).padding(14.dp)) {
                Text(block.text, style = prefs.letters(14f, 1.45f).copy(fontFamily = FontFamily.Monospace), color = colors.ink, softWrap = false)
            }
            BlockKind.RULE -> HorizontalDivider(Modifier.padding(vertical = 18.dp), color = colors.faint.copy(alpha = 0.3f))
            BlockKind.IMAGE -> Picture(block, colors, onImage)
        }
    }
}

@Composable
private fun Picture(block: Block, colors: PaperColors, onImage: (String, String) -> Unit) {
    var gone by remember(block.image) { mutableStateOf(false) }
    // Where pictures cost money, each comes when it is asked for.
    var wanted by remember(block.image) { mutableStateOf(false) }
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!gone && (LocalPictures.current || wanted)) WebPicture(block.image!!, Modifier.fillMaxWidth().then(block.ratio?.let { Modifier.aspectRatio(it) } ?: Modifier.heightIn(min = 60.dp, max = 640.dp)).clip(corner(20.dp)).clickable(onClickLabel = "Look at it closely", role = Role.Button) { onImage(block.image, block.text) }, corner(20.dp), block.text.ifEmpty { null }, ContentScale.FillWidth) { gone = true }
        else if (!gone) Surface(shape = corner(20.dp), color = colors.raised, contentColor = colors.ink, modifier = Modifier.fillMaxWidth().clickable { wanted = true }) { Text("Show the picture", Modifier.padding(20.dp), style = MaterialTheme.typography.labelLarge) }
        if (block.text.isNotEmpty() && !gone) Text(block.text, style = MaterialTheme.typography.bodySmall, color = colors.faint)
    }
}

private fun styled(block: Block, colors: PaperColors): AnnotatedString = buildAnnotatedString {
    append(block.text)
    for (m in block.marks) when (m.style) {
        Style.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), m.start, m.end)
        Style.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), m.start, m.end)
        Style.CODE -> addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = colors.raised), m.start, m.end)
        Style.STRIKE -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), m.start, m.end)
        Style.SUPER -> addStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.7.em), m.start, m.end)
        Style.SUB -> addStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = 0.7.em), m.start, m.end)
        Style.LINK -> m.link?.let { addLink(LinkAnnotation.Url(it, TextLinkStyles(SpanStyle(color = colors.accent, textDecoration = TextDecoration.Underline))), m.start, m.end) }
    }
}

/** Size, font and paper of the reader, tried out on the story behind the sheet. */
@Composable
fun LettersSheet(app: Model, onClose: () -> Unit) {
    val prefs = LocalPrefs.current
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            Stack(readingRows(prefs, app::prefs)) { row, shape -> Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) { row() } }
        }
    }
}

/** The settings of the reader, here and on their page in Settings. */
fun readingRows(p: UiPrefs, change: (UiPrefs.() -> UiPrefs) -> Unit): List<@Composable () -> Unit> = listOf(
    { PercentRow("Text size", null, Icons.Rounded.FormatSize, p.readerSize, 70..200) { v -> change { copy(readerSize = v) } } },
    { PercentRow("Line spacing", null, Icons.Rounded.FormatLineSpacing, p.readerSpacing, 120..220) { v -> change { copy(readerSpacing = v) } } },
    { ChoiceRow("Font", null, Icons.Rounded.TextFields, ReaderFont.entries.map { it.label }, p.readerFont.ordinal) { i -> change { copy(readerFont = ReaderFont.entries[i]) } } },
    { ChoiceRow("Paper", null, Icons.Rounded.Contrast, Paper.entries.map { it.label }, p.paper.ordinal) { i -> change { copy(paper = Paper.entries[i]) } } },
    { PercentRow("Speed of the voice", null, Icons.Rounded.RecordVoiceOver, p.voiceSpeed, 50..250) { v -> change { copy(voiceSpeed = v) } } },
)
