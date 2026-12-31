package com.l0gic0l.materialnews.work

import com.l0gic0l.materialnews.brief.Checked
import com.l0gic0l.materialnews.brief.Digest
import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.Cluster
import com.l0gic0l.materialnews.news.Edition
import com.l0gic0l.materialnews.news.Fetched
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.news.Taste
import com.l0gic0l.materialnews.news.Topic
import java.time.ZonedDateTime
import kotlinx.serialization.Serializable

enum class Channel(val label: String, val about: String) {
    BRIEFING("Daily briefing", "The five biggest stories once a day"),
    BIG("Big news", "What many publishers write about at once"),
    FOLLOWED("What I follow", "New stories about your topics and places"),
}

/** Something to tell. [url] is the story that opens; without one the app opens on its first page. */
data class Notice(val channel: Channel, val tag: String, val title: String, val text: String, val lines: List<String> = emptyList(), val url: String? = null, /** All of it, for when the notification is opened wide. */ val whole: String? = null)

/** What was told already, so that nothing is told twice. */
@Serializable
data class Sent(val briefingDay: Long = 0, val urls: List<String> = emptyList(), val bigAt: Long = 0)

class Due(val notices: List<Notice>, val sent: Sent)

/** Decides what is worth a notification. */
object Notices {
    private const val MANY = 5
    private const val FRESH = 6 * 3600
    private const val PAUSE = 3 * 3600

    fun quiet(p: UiPrefs, minute: Int): Boolean = p.quiet && if (p.quietFrom <= p.quietTo) minute in p.quietFrom until p.quietTo else minute >= p.quietFrom || minute < p.quietTo

    /** With what was written about the stories, where there is something. */
    fun briefing(edition: Edition, digest: Digest = Digest()): Notice? {
        val top = edition.briefing.map { it.lead }
        if (top.isEmpty()) return null
        val told = edition.briefing.map { digest.about(it)?.text }
        return Notice(
            Channel.BRIEFING, "briefing", "Your briefing", top.first().title, top.map { it.title },
            whole = if (told.all { it == null }) null else top.zip(told).joinToString("\n") { (story, text) -> "• " + (text?.let { Checked.sentences(it).first() } ?: story.title) },
        )
    }

    /** Asked for at a time of its own, the briefing comes at night too. One that is hours late is left out. */
    fun briefingDue(p: UiPrefs, before: Sent, now: ZonedDateTime): Boolean {
        val minute = now.hour * 60 + now.minute
        return p.briefing && before.briefingDay < now.toLocalDate().toEpochDay() && minute >= p.briefingAt && minute < p.briefingAt + 4 * 60
    }

    fun due(s: AppState, edition: Edition, found: Map<String, Fetched>, before: Sent, now: ZonedDateTime, digest: Digest = Digest()): Due {
        val p = s.prefs
        val minute = now.hour * 60 + now.minute
        val seconds = now.toEpochSecond()
        val day = now.toLocalDate().toEpochDay()
        val told = before.urls.toHashSet()
        val out = ArrayList<Notice>()
        var sent = before
        if (briefingDue(p, before, now)) briefing(edition, digest)?.let { out += it; sent = sent.copy(briefingDay = day) }
        if (!quiet(p, minute)) {
            val read = s.history.map { it.story.url }.toSet()
            fun isNew(story: Story) = seconds - story.at < FRESH && story.url !in told && story.url !in read
            if (p.bigNews && seconds - before.bigAt > PAUSE) {
                // Told once for the whole group, whichever story leads it later.
                val big: Cluster? = edition.topics[Topic.TOP].orEmpty().filter { c -> c.sources >= MANY && isNew(c.lead) && c.stories.none { it.url in told } }.maxByOrNull { it.sources }
                if (big != null) {
                    out += Notice(Channel.BIG, "big", big.lead.title, "${big.lead.source} and ${big.sources - 1} more", url = big.lead.url)
                    sent = sent.copy(bigAt = seconds)
                    told += big.stories.map { it.url }
                }
            }
            if (p.followAlerts) for (f in s.follows.filterNot { it.quiet }) {
                val stories = (edition.all.flatMap { it.stories }.filter(Taste.matcher(f)) + found[f.words.lowercase()]?.stories.orEmpty()).filter { isNew(it) }.filterNot(Taste.unwanted(s, f.words)).distinctBy { it.url }.sortedByDescending { it.at }
                val first = stories.firstOrNull() ?: continue
                out += if (stories.size == 1) Notice(Channel.FOLLOWED, "f:${f.words}", first.title, "${f.words} · ${first.source}", url = first.url)
                else Notice(Channel.FOLLOWED, "f:${f.words}", f.words, first.title, stories.take(5).map { it.title }, first.url)
                told += stories.map { it.url }
            }
        }
        return Due(out, sent.copy(urls = (before.urls + (told - before.urls.toSet())).takeLast(800)))
    }
}
