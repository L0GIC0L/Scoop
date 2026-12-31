package com.l0gic0l.materialnews.reader

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.l0gic0l.materialnews.listen.PhoneTurn
import com.l0gic0l.materialnews.listen.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** What is being read aloud: the block it is at, or null while it is silent. */
data class Speech(val at: Int? = null, val paused: Boolean = false, val problem: String? = null)

/** Reads articles aloud with the voice of the phone. */
class Speaker(private val context: Context) : Voice {
    private val _speech = MutableStateFlow(Speech())
    override val speech: StateFlow<Speech> = _speech

    private var engine: TextToSpeech? = null
    private var ready = false
    private var lines: List<Pair<Int, String>> = emptyList()
    private var rate = 1f

    /** Reads [article] from block [from] on. */
    override fun play(article: Article, from: Int, speed: Int) {
        rate = speed / 100f
        // The headline goes with the first block.
        lines = (if (from == 0) listOf(0 to article.title) else emptyList()) +
            article.blocks.withIndex().filter { (i, b) -> i >= from && b.kind != BlockKind.IMAGE && b.kind != BlockKind.RULE && b.text.isNotBlank() }.flatMap { (i, b) -> parts(b.text).map { i to it } }
        if (lines.isEmpty()) return
        _speech.value = Speech(lines.first().first)
        val e = engine
        if (e != null && ready) speak(e)
        else if (e == null) engine = TextToSpeech(context) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) engine?.let { it.setOnUtteranceProgressListener(progress); it.setAudioAttributes(PhoneTurn.SPOKEN); if (_speech.value.at != null) speak(it) } else { engine = null; _speech.value = Speech(problem = "This phone has no voice to read with") }
        }
    }

    fun pause() { _speech.update { it.copy(paused = true) }; engine?.stop() }

    fun resume(article: Article, speed: Int = 100) = play(article, _speech.value.at ?: 0, speed)

    override fun stop() { lines = emptyList(); _speech.value = Speech(); engine?.stop() }

    fun close() { stop(); engine?.shutdown(); engine = null; ready = false }

    private fun speak(e: TextToSpeech) {
        e.setSpeechRate(rate)
        val now = lines
        now.forEachIndexed { i, (_, text) -> e.speak(text, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, Bundle(), "${System.identityHashCode(now)}:$i") }
    }

    private val progress = object : UtteranceProgressListener() {
        private fun line(id: String): Int? = id.split(':').let { (of, i) -> if (of == "${System.identityHashCode(lines)}") i.toInt() else null }
        override fun onStart(id: String) { line(id)?.let { i -> _speech.update { s -> if (s.at == null || s.paused) s else s.copy(at = lines.getOrNull(i)?.first) } } }
        override fun onDone(id: String) { if (line(id) == lines.lastIndex) _speech.value = Speech() }
        @Deprecated("Deprecated in Java") override fun onError(id: String) { if (line(id) != null) _speech.value = Speech(problem = "The voice stopped") }
    }

    /** Android takes no more than a few thousand letters at once. */
    private fun parts(text: String): List<String> {
        if (text.length < MOST) return listOf(text)
        val out = ArrayList<String>()
        var rest = text
        while (rest.length > MOST) {
            val cut = rest.lastIndexOf(". ", MOST).takeIf { it > 0 }?.plus(1) ?: rest.lastIndexOf(' ', MOST).takeIf { it > 0 } ?: MOST
            out += rest.take(cut)
            rest = rest.drop(cut).trimStart()
        }
        return out + rest
    }

    private companion object { const val MOST = 3000 }
}
