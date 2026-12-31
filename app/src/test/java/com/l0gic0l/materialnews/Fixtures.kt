package com.l0gic0l.materialnews

import android.content.Intent
import com.l0gic0l.materialnews.brief.Pen
import com.l0gic0l.materialnews.brief.There
import com.l0gic0l.materialnews.data.Web
import com.l0gic0l.materialnews.data.WebError
import com.l0gic0l.materialnews.news.Catalog
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.news.Topic
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.flow.MutableStateFlow

/** Made-up news for the tests. */
object Fixtures {
    /** December 26, 2026, 15:00 UTC. */
    const val NOW = 1_798_297_200L

    private class Raw(val id: String, val topic: Topic, val hours: Double, val title: String, val summary: String, val picture: Boolean = true)

    private val raw = listOf(
        Raw("bbc", Topic.TOP, 1.0, "Iceland volcano erupts near Grindavik as thousands leave their homes", "Lava reached the harbor road early on Saturday, the weather office said."),
        Raw("npr", Topic.TOP, 1.6, "Volcano erupts in Iceland, forcing thousands from Grindavik", "The eruption began before dawn on the Reykjanes peninsula."),
        Raw("guardian", Topic.WORLD, 2.0, "Grindavik emptied after Iceland volcano eruption", "Residents had an hour to leave as lava moved towards the town."),
        Raw("cbs", Topic.WORLD, 2.4, "Iceland volcano: lava flows toward town of Grindavik", "It is the tenth eruption in the area in three years."),
        Raw("bbc", Topic.BUSINESS, 3.0, "Shoppers return record number of gifts in the days after Christmas", "Shops are charging for returns to keep up with the cost."),
        Raw("npr", Topic.BUSINESS, 4.0, "Record gift returns after Christmas squeeze shops", "Retailers expect a sixth of all gifts to come back."),
        Raw("abc", Topic.BUSINESS, 5.0, "After Christmas, shoppers return gifts in record numbers", "Lines were long at stores across the country."),
        Raw("ars", Topic.TECHNOLOGY, 2.5, "A battery made from salt now powers a whole island", "Sodium cells are heavier than lithium ones, and far cheaper."),
        Raw("verge", Topic.TECHNOLOGY, 6.0, "The best foldable phones are finally thin enough", "We carried five of them for a month."),
        Raw("techcrunch", Topic.TECHNOLOGY, 7.0, "Robot startup raises money to fold everyone's laundry", "", picture = false),
        Raw("nasa", Topic.SCIENCE, 9.0, "Telescope finds water vapor around a small, rocky planet", "The planet is forty light years away and about as large as Earth."),
        Raw("phys", Topic.SCIENCE, 11.0, "Bees can count higher than anyone thought", "Trained with sugar water, they told seven dots from eight."),
        Raw("stat", Topic.HEALTH, 8.0, "One shot a year may be enough to keep blood pressure down", "The trial followed three thousand patients."),
        Raw("espn", Topic.SPORTS, 3.5, "Backup goalkeeper scores in the last minute to win the cup", "He had not played since August."),
        Raw("cbssports", Topic.SPORTS, 12.0, "Seven games to watch this weekend, ranked", "", picture = false),
        Raw("variety", Topic.ENTERTAINMENT, 5.5, "Silent film from 1924 becomes a surprise holiday hit", "Theaters added shows with a live orchestra."),
        Raw("thr", Topic.ENTERTAINMENT, 14.0, "The year in film scores: twelve that stayed with us", ""),
        Raw("thehill", Topic.US, 4.5, "Senate returns early to vote on rail safety bill", "Both parties say they have the votes."),
        Raw("pbs", Topic.TOP, 6.5, "How one town rebuilt its library after the flood", "Volunteers dried forty thousand books by hand."),
        Raw("phoronix", Topic.LINUX, 5.0, "New kernel speeds up old laptops with little memory", "The change to swapping has been five years in the making."),
        Raw("omgubuntu", Topic.LINUX, 10.0, "Ubuntu gets a new way to install apps without a terminal", "", picture = false),
    )

    val stories: List<Story> = raw.mapIndexed { i, r ->
        Story("https://example.com/${r.id}/$i", r.title, Catalog[r.id]!!.name, r.id, r.summary, if (r.picture) "https://pictures.example.com/$i.jpg" else null, null, NOW - (r.hours * 3600).toLong(), r.topic)
    }

    fun feed(stories: List<Story>): String = buildString {
        append("<rss xmlns:media=\"http://search.yahoo.com/mrss/\"><channel><title>x</title>")
        for (s in stories) append("<item><title>${s.title.replace("&", "&amp;")}</title><link>${s.url}</link><description>${s.summary}</description><pubDate>${DateTimeFormatter.RFC_1123_DATE_TIME.format(Instant.ofEpochSecond(s.at).atOffset(ZoneOffset.UTC))}</pubDate>${s.image?.let { "<media:content medium=\"image\" url=\"$it\"/>" }.orEmpty()}</item>")
        append("</channel></rss>")
    }

    val PAGE = """
        <html><head><title>Volcano wakes near Grindavik - Example News</title><meta property="og:image" content="https://news.example.com/img/lava.jpg"><script>tracking()</script></head><body>
        <nav><a href="/">Home</a><a href="/world">World</a></nav>
        <div class="ad-slot">Buy now</div>
        <article><h1>Volcano wakes near Grindavik</h1><p class="byline">By Ada Writer</p>
        <figure><img src="/img/lava.jpg" width="1200" height="675"><figcaption>Lava at night</figcaption></figure>
        <p>Lava reached the harbor road early on Saturday, after the ground had shaken for most of the night. More than <b>four thousand people</b> left the town within an hour, most of them in their own cars, and nobody was hurt.</p>
        <p>Advertisement</p>
        <p>The crack is about three kilometers long, according to <a href="/office">the weather office</a>, which had raised its warning to red a day before. It expects the flow to slow down by Sunday, as it did in the nine eruptions before this one.</p>
        <h2>What happens next</h2>
        <p>Crews with heavy machines are raising the walls around the power plant, which gives heat to thirty thousand homes. The roads to the airport are open, and planes are coming and going as planned, the operator said.</p>
        <blockquote><p>We have done this so often that the children know what to pack, and still nobody gets used to it.</p></blockquote>
        <ol><li>Leave by the eastern road, which is lit through the night.</li><li>Take medicine for three days, and something warm to wear.</li></ol>
        <p>The town was founded by fishermen, and has been emptied ten times in three years. About half of the families have bought homes elsewhere since then, but many come back whenever they are allowed to, to look after their boats and their sheep.</p>
        <div class="newsletter-box"><p>Subscribe to our newsletter</p></div>
        </article><footer>Copyright Example News</footer></body></html>""".trimIndent()
}

/** Answers with the made-up news, and fails where told to. */
class FakeWeb : Web {
    val asked = ConcurrentLinkedQueue<String>()
    var down: java.io.IOException? = null
    var pages: (String) -> String = { Fixtures.PAGE }

    override suspend fun bytes(url: String, maxAge: Int): ByteArray {
        asked += url
        down?.let { throw it }
        if ("bing.com" in url || "news.google.com" in url) return Fixtures.feed(Fixtures.stories.take(4).mapIndexed { i, s -> s.copy(url = "https://elsewhere.example.com/$i", title = "${s.title} again") }).toByteArray()
        for (source in Catalog.sources) for ((topic, at) in source.feeds) if (at == url) return Fixtures.feed(Fixtures.stories.filter { it.sourceId == source.id && it.topic == topic }).toByteArray()
        throw WebError(404)
    }

    override suspend fun page(url: String): String { asked += url; down?.let { throw it }; return pages(url) }
}

/** A language model that answers as it is told to. */
class FakePen(var state: There = There.READY) : Pen {
    override val there = MutableStateFlow(state)
    override val name = "Gemma 4 E2B"
    val asked = ConcurrentLinkedQueue<String>()
    /** Whether somebody waited, for each question. */
    val waits = ConcurrentLinkedQueue<Boolean>()
    var rests = 0
    var answer: suspend (String) -> String = { p -> if ("Are A and B" in p) "NO" else said(p) }
    override suspend fun look() = state.also { there.value = it }
    override suspend fun ask(system: String, prompt: String, most: Int, later: Boolean): String { asked += prompt; waits += !later; return answer(prompt) }
    override suspend fun rest() { rests++ }
    override fun opening() = Intent()

    companion object {
        fun said(prompt: String) = when {
            "volcano" in prompt.substringBefore('\n') -> "More than four thousand people left Grindavik within an hour as lava reached the harbor road. The weather office expects the flow to slow down by Sunday."
            "gift" in prompt.substringBefore('\n') -> "Shoppers return gifts in record numbers, and shops are charging for returns to keep up with the cost."
            else -> "Volunteers dried the books by hand after the flood."
        }
    }
}
