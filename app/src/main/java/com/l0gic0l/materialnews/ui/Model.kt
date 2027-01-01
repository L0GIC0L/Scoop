package com.l0gic0l.materialnews.ui

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.l0gic0l.materialnews.block.Blocker
import com.l0gic0l.materialnews.brief.Briefer
import com.l0gic0l.materialnews.brief.Note
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.listen.Item
import com.l0gic0l.materialnews.listen.Radio
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.News
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.reader.Speaker
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** A line at the bottom of the screen, and what its button does. */
class Message(val text: String, val action: String? = null, val then: () -> Unit = {})

/** What the screens share. */
@Stable
class Model(val news: News, val blocker: Blocker, val speaker: Speaker, val briefer: Briefer, val radio: Radio, val clock: () -> Long = { System.currentTimeMillis() / 1000 }) : ViewModel() {
    private val _reading = MutableStateFlow<Story?>(null)
    /** The story that is open. */
    val reading: StateFlow<Story?> = _reading

    private val _coverage = MutableStateFlow<Cluster?>(null)
    /** The group whose full coverage was asked for last. */
    val coverage: StateFlow<Cluster?> = _coverage

    private val said = Channel<Message>(Channel.BUFFERED)
    val messages: Flow<Message> = said.receiveAsFlow()

    fun say(text: String, action: String? = null, then: () -> Unit = {}) { said.trySend(Message(text, action, then)) }

    fun read(story: Story) {
        if (_reading.value?.url != story.url) speaker.stop()
        news.open(story)
        _reading.value = story
    }

    fun close() { speaker.stop(); _reading.value = null }
    fun cover(cluster: Cluster) { _coverage.value = cluster }

    fun prefs(change: UiPrefs.() -> UiPrefs) = news.prefs(change)

    fun refresh(force: Boolean = true) = viewModelScope.launch { news.refresh(force) }
    fun sort() = viewModelScope.launch { news.sort() }

    /** Has the biggest stories summed up now. */
    fun brief() = viewModelScope.launch { briefer.write()?.let { say(it) } }

    /** Reads the open [article] aloud from where it was. */
    fun aloud(article: Article) { radio.pause(); speaker.resume(article, news.state.value.prefs.voiceSpeed) }

    private fun listen(items: List<Item>) { speaker.stop(); radio.start(items) }

    /** Reads what the briefing says about each of the biggest stories. */
    fun listenToBriefing() {
        val digest = briefer.digest.value.takeIf { news.state.value.prefs.written }
        listen(news.edition.value.briefing.map { c -> Item(c.lead, digest?.about(c)?.text ?: c.lead.summary) })
    }

    /** Reads the briefing of an earlier day. */
    fun listenTo(notes: List<Note>) = listen(notes.map { n -> Item(n.story, n.text.ifEmpty { n.story.summary }) })

    /** Reads all that was saved, from the first word to the last. */
    fun listenToSaved() = listen(news.state.value.saved.map { Item(it) })

    fun save(story: Story, on: Boolean) {
        val before = news.state.value.saved
        news.save(story, on)
        if (on) say("Saved to read later") else say("Removed from saved", "Undo") { news.update { copy(saved = before) } }
    }

    fun like(story: Story, more: Boolean) {
        val before = news.state.value.taste
        news.like(story, more)
        sort()
        say(if (more) "You will see more like this" else "You will see fewer like this", "Undo") { news.update { copy(taste = before) }; sort() }
    }

    fun mute(name: String) {
        news.mute(name, true)
        sort()
        say("$name is hidden", "Undo") { news.mute(name, false); sort() }
    }

    fun hide(words: String) {
        val before = news.state.value.hidden
        if (!news.hide(words)) return say("Those words are in nearly every story")
        sort()
        say("Stories about ${words.trim()} are hidden", "Undo") { news.update { copy(hidden = before) }; sort() }
    }

    override fun onCleared() = speaker.close()
}
