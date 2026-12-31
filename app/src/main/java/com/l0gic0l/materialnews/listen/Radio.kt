package com.l0gic0l.materialnews.listen

import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.news.attempt
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.reader.Block
import com.l0gic0l.materialnews.reader.BlockKind
import com.l0gic0l.materialnews.reader.Speech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A story to be read aloud: all of it, or only what is said about it in [brief]. */
data class Item(val story: Story, val brief: String? = null)

/** What is being read aloud, and which of the stories it is at. */
data class OnAir(val items: List<Item>, val at: Int = 0, val playing: Boolean = true, val loading: Boolean = false) {
    val item: Item get() = items[at]
}

/** Something that reads an article aloud, from one of its blocks on. */
interface Voice {
    val speech: StateFlow<Speech>
    fun play(article: Article, from: Int = 0, speed: Int = 100)
    fun stop()
}

/** The right to be heard: what else plays falls silent, and the phone stays awake. */
interface Turn {
    /** False if something more important is heard, like a call. */
    fun take(): Boolean
    fun leave()
    /** Whoever holds the turn is told when it is [lost], and when it is [back] after a short while. */
    var lost: (forGood: Boolean) -> Unit
    var back: () -> Unit
}

/** Reads one story after the other aloud, also while the app is closed. All of it happens on the thread of [scope]. */
class Radio(private val scope: CoroutineScope, private val voice: Voice, private val turn: Turn, private val speed: () -> Int, private val article: suspend (Story) -> Article) {
    private val _air = MutableStateFlow<OnAir?>(null)
    /** Null while it is off. */
    val air: StateFlow<OnAir?> = _air

    private val _problem = MutableStateFlow<String?>(null)
    /** Why it went silent by itself, until somebody has [heard] of it. */
    val problem: StateFlow<String?> = _problem
    fun heard() { _problem.value = null }

    private var job: Job? = null
    /** The block it was at when it was paused. */
    private var block = 0
    private var waits = false
    private val texts = HashMap<String, Article>()

    init {
        turn.lost = { forGood -> if (_air.value?.playing == true) { hush(); waits = !forGood } }
        turn.back = { if (waits) play() }
    }

    fun start(items: List<Item>) {
        if (items.isEmpty()) return
        texts.clear()
        go(items, 0, 0)
    }

    fun play() { val a = _air.value ?: return; if (!a.playing) go(a.items, a.at, block) }
    fun pause() { waits = false; if (_air.value?.playing == true) { hush(); turn.leave() } }
    fun toggle() { if (_air.value?.playing == true) pause() else play() }

    /** The story at [to]; behind the last one it is over. */
    fun skip(to: Int) {
        val a = _air.value ?: return
        if (to >= a.items.size) return stop()
        val at = to.coerceAtLeast(0)
        if (a.playing) go(a.items, at, 0) else { block = 0; _air.value = a.copy(at = at) }
    }
    fun next() { _air.value?.let { skip(it.at + 1) } }
    fun previous() { _air.value?.let { skip(if (block > 2) it.at else it.at - 1) } }

    fun stop() {
        job?.cancel(); job = null
        waits = false; block = 0
        voice.stop(); turn.leave(); texts.clear()
        _air.value = null
    }

    private fun hush() { job?.cancel(); job = null; voice.stop(); _air.update { it?.copy(playing = false, loading = false) } }

    private fun go(items: List<Item>, first: Int, from: Int) {
        job?.cancel()
        voice.stop()
        waits = false
        if (!turn.take()) { _air.value = OnAir(items, first, playing = false); block = from; _problem.value = "Something else is being heard"; return }
        _air.value = OnAir(items, first, loading = true)
        block = from
        job = scope.launch {
            var start = from
            for (n in first until items.size) {
                block = start
                _air.value = OnAir(items, n, loading = true)
                val text = text(items[n], n)
                // The next one is fetched meanwhile, so that there is no silence in between.
                val ahead = launch { items.getOrNull(n + 1)?.let { text(it, n + 1) } }
                _air.value = OnAir(items, n)
                voice.play(text, start, speed())
                val end = voice.speech.first { s -> s.at?.let { block = it }; s.at == null }
                if (end.problem != null) { _problem.value = end.problem; ahead.cancel(); stop(); return@launch }
                ahead.join()
                start = 0
                delay(BREATH)
            }
            stop()
        }
    }

    private suspend fun text(item: Item, n: Int): Article {
        val s = item.story
        texts[s.url]?.let { return it }
        val title = "${s.title.trimEnd('.')}. ${s.source}."
        fun said(vararg lines: String) = Article(title, blocks = lines.filter { it.isNotBlank() }.map { Block(BlockKind.TEXT, it) }.ifEmpty { listOf(Block(BlockKind.RULE)) })
        val text = if (item.brief != null) said(item.brief) else attempt { article(s) }.getOrNull()?.copy(title = title) ?: said(s.summary, "The rest of this story could not be fetched.")
        texts[s.url] = text
        return text
    }

    private companion object { const val BREATH = 600L }
}
