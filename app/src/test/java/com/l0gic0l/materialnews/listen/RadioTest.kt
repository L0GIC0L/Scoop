package com.l0gic0l.materialnews.listen

import android.app.Application
import android.os.Looper
import androidx.media3.common.Player
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.reader.Block
import com.l0gic0l.materialnews.reader.BlockKind
import com.l0gic0l.materialnews.reader.Speech
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Says nothing, and is done with a story when it is told so. */
class FakeVoice : Voice {
    override val speech = MutableStateFlow(Speech())
    val read = mutableListOf<Pair<String, Int>>()
    val texts = mutableListOf<String>()
    override fun play(article: Article, from: Int, speed: Int) { read += article.title to from; texts += article.blocks.joinToString(" ") { it.text }; speech.value = Speech(from) }
    override fun stop() { speech.value = Speech() }
}

class FakeTurn : Turn {
    var free = true
    var taken = false
    override var lost: (Boolean) -> Unit = {}
    override var back: () -> Unit = {}
    override fun take() = free.also { taken = it }
    override fun leave() { taken = false }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RadioTest {
    private val voice = FakeVoice()
    private val turn = FakeTurn()
    private var fetched = mutableListOf<String>()
    private val items = listOf("a", "b", "c").map { Item(Story("https://x.example/$it", "Story $it", "The $it Times", summary = "In short, $it.", at = 0)) }
    private fun TestScope.radio(scope: CoroutineScope = backgroundScope) = Radio(scope, voice, turn, { 100 }) { s ->
        fetched += s.url.takeLast(1)
        if (s.url.endsWith("b")) throw IOException("No connection")
        Article("Its own title", blocks = List(9) { Block(BlockKind.TEXT, "Line $it") })
    }

    @Test fun `one story follows the other, and then it is over`() = runTest {
        val r = radio(); r.start(items); runCurrent()
        assertEquals(listOf("Story a. The a Times." to 0), voice.read); assertTrue(turn.taken)
        assertEquals("the next one is there before it is needed", listOf("a", "b"), fetched)
        voice.stop(); advanceTimeBy(700); runCurrent()
        assertEquals(1, r.air.value?.at); assertEquals("In short, b. The rest of this story could not be fetched.", voice.texts.last())
        voice.stop(); advanceTimeBy(700); voice.stop(); advanceTimeBy(700); runCurrent()
        assertNull(r.air.value); assertFalse(turn.taken); assertNull(r.problem.value)
    }

    @Test fun `it goes on in the paragraph where it was paused`() = runTest {
        val r = radio(); r.start(items); runCurrent()
        voice.speech.value = Speech(4); runCurrent()
        r.pause(); runCurrent(); assertFalse(r.air.value!!.playing); assertFalse(turn.taken)
        r.toggle(); runCurrent(); assertEquals("Story a. The a Times." to 4, voice.read.last()); assertTrue(r.air.value!!.playing)
        r.previous(); runCurrent(); assertEquals("Story a. The a Times." to 0, voice.read.last())
        r.next(); runCurrent(); assertEquals(1, r.air.value?.at)
        r.previous(); runCurrent(); assertEquals(0, r.air.value?.at)
        r.skip(9); assertNull(r.air.value)
    }

    @Test fun `a call only interrupts it, other music ends it`() = runTest {
        val r = radio(); r.start(items); runCurrent()
        turn.lost(false); runCurrent(); assertFalse(r.air.value!!.playing)
        turn.back(); runCurrent(); assertTrue(r.air.value!!.playing)
        turn.lost(true); turn.back(); runCurrent(); assertFalse(r.air.value!!.playing)
        r.play(); r.pause(); turn.back(); runCurrent(); assertFalse("who paused it wants it silent", r.air.value!!.playing)
        turn.free = false; r.play(); runCurrent(); assertFalse(r.air.value!!.playing); assertEquals("Something else is being heard", r.problem.value)
    }

    @Test fun `a briefing says what it was given and fetches nothing`() = runTest {
        val r = radio(); r.start(items.take(1).map { it.copy(brief = "What it is about.") }); runCurrent()
        assertEquals(listOf("What it is about."), voice.texts); assertTrue(fetched.isEmpty())
        voice.speech.value = Speech(problem = "This phone has no voice to read with"); runCurrent()
        assertNull(r.air.value); assertEquals("This phone has no voice to read with", r.problem.value)
    }

    @Test fun `the phone sees a player it can steer`() = runTest {
        val r = radio(CoroutineScope(Dispatchers.Main.immediate + Job()))
        val p = RadioPlayer(r, { true }); val looper = shadowOf(Looper.getMainLooper())
        assertEquals(Player.STATE_IDLE, p.playbackState); assertEquals(0, p.mediaItemCount)
        r.start(items); looper.idle()
        assertEquals(3, p.mediaItemCount); assertTrue(p.isPlaying); assertEquals("Story a", p.mediaMetadata.title); assertEquals("The a Times", p.mediaMetadata.artist)
        p.seekToNext(); looper.idle(); assertEquals(1, r.air.value?.at); assertEquals(1, p.currentMediaItemIndex)
        p.pause(); looper.idle(); assertFalse(r.air.value!!.playing); assertFalse(p.isPlaying)
        p.play(); looper.idle(); assertTrue(r.air.value!!.playing)
        p.stop(); looper.idle(); assertNull(r.air.value); assertEquals(Player.STATE_IDLE, p.playbackState)
        p.release()
    }
}
