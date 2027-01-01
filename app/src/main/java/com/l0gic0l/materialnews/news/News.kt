package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.data.AppState
import com.l0gic0l.materialnews.data.Follow
import com.l0gic0l.materialnews.data.Opened
import com.l0gic0l.materialnews.data.StateJson
import com.l0gic0l.materialnews.data.Store
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.data.Web
import com.l0gic0l.materialnews.data.WebError
import com.l0gic0l.materialnews.reader.Article
import com.l0gic0l.materialnews.reader.ArticleReader
import java.io.IOException
import kotlin.math.pow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/** The last answer of one feed. */
@Serializable
data class Fetched(val at: Long, val stories: List<Story>)

/** All feeds by their addresses. */
@Serializable
data class Shelf(val feeds: Map<String, Fetched> = emptyMap())

/** The stories sorted into the sections of the app. */
data class Edition(
    val forYou: List<Cluster> = emptyList(),
    val topics: Map<Topic, List<Cluster>> = emptyMap(),
    val all: List<Cluster> = emptyList(),
    /** The biggest stories there are. */
    val briefing: List<Cluster> = emptyList(),
    /** The best about technology, Linux and science. */
    val knowledge: List<Cluster> = emptyList(),
)

/** How the last look for news went. */
data class Status(val loading: Boolean = false, val problem: String? = null, val at: Long = 0)

/** The news and everything the person did with it: fetches, sorts and keeps. */
class News(
    private val web: Web,
    private val store: Store,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<AppState> = _state

    private val _edition = MutableStateFlow(Edition())
    val edition: StateFlow<Edition> = _edition

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status

    /** What was found for the words that are followed or searched for. */
    private val _found = MutableStateFlow<Map<String, Fetched>>(emptyMap())
    val found: StateFlow<Map<String, Fetched>> = _found

    private var shelf = Shelf()
    /** Pairs of stories about one event that their words alone do not show, by their addresses. */
    @Volatile private var same: List<Pair<String, String>> = emptyList()
    private val refreshing = Mutex()
    private val sorting = Mutex()
    private val opened = scope.async(io) { shelf = store.read(SHELF, Shelf.serializer()) ?: Shelf(); _found.value = store.read(FOUND, Shelf.serializer())?.feeds.orEmpty() }

    init {
        @OptIn(FlowPreview::class)
        scope.launch { _state.drop(1).debounce(300).collect { s -> withContext(io) { store.save(s) } } }
        scope.launch { opened.await(); sort() }
        // Texts of stories that are neither saved nor in the history any more.
        scope.launch { val s = _state.value; if (s.prefs.offline == 0) withContext(io) { store.keepArticles(s.keeps()) } }
    }

    fun update(change: AppState.() -> AppState) = _state.update(change)
    fun prefs(change: UiPrefs.() -> UiPrefs) = update { copy(prefs = prefs.change()) }

    /** Writes down at once what is set up, for when the app may be gone in a moment. */
    suspend fun flush() = withContext(io) { store.save(_state.value) }

    // Publishers

    fun sources(s: AppState = _state.value): List<Source> = Catalog.sources + s.own
    fun isOn(source: Source, s: AppState = _state.value): Boolean = s.switched[source.id] ?: source.usual
    fun source(id: String?): Source? = id?.let { Catalog[it] ?: _state.value.own.firstOrNull { o -> o.id == it } }

    // Fetching

    /** Asks the feeds that were last asked more than [every] seconds ago; all of them with [force]. */
    suspend fun refresh(force: Boolean = false, every: Int = 15 * 60) = refreshing.withLock {
        opened.await()
        val s = _state.value
        val now = clock()
        val feeds = sources(s).filter { isOn(it, s) && it.name !in s.muted }.flatMap { source -> source.feeds.map { (topic, url) -> Triple(source, topic, url) } }
        val due = feeds.filter { (_, _, url) -> force || now - (shelf.feeds[url]?.at ?: 0) >= every }
        if (due.isEmpty()) { sort(); return@withLock }
        _status.update { it.copy(loading = true, problem = null) }
        var problem: Throwable? = null
        val answers = coroutineScope {
            val few = Semaphore(12)
            due.map { (source, topic, url) ->
                async {
                    few.withPermit {
                        attempt { read(url, source.name, source.id, topic)?.stories }.onFailure { problem = it }.getOrNull()?.let { url to Fetched(now, it) }
                    }
                }
            }.awaitAll().filterNotNull()
        }
        val wanted = feeds.map { it.third }.toSet()
        shelf = Shelf((shelf.feeds + answers).filterKeys { it in wanted })
        if (answers.isNotEmpty()) withContext(io) { store.write(SHELF, Shelf.serializer(), shelf) }
        sort()
        // One silent publisher among many is no news, also when it was the only one that was asked again.
        _status.value = Status(false, if (answers.isEmpty() && due.size * 2 > feeds.size) words(problem) else null, shelf.feeds.values.maxOfOrNull { it.at } ?: 0)
    }

    private suspend fun read(url: String, name: String?, id: String?, topic: Topic?): Feed? {
        val bytes = web.bytes(url)
        return withContext(compute) { FeedReader.read(bytes, url, clock(), name, id, topic) }
    }

    /** Sorts what there is into the sections again, after something about them has changed. */
    suspend fun sort() = sorting.withLock {
        val s = _state.value
        val now = clock()
        _edition.value = withContext(compute) {
            // What a publisher that was switched off had to say goes at once, not with the next look for news.
            val on = sources(s).filter { isOn(it, s) }.map { it.id }.toSet()
            arrange(s, shelf.feeds.values.flatMap { it.stories }.filter { it.sourceId in on }, now, same)
        }
        if (_status.value.at == 0L) _status.update { it.copy(at = shelf.feeds.values.maxOfOrNull { f -> f.at } ?: 0) }
    }

    /** Puts the two stories of each pair into one group from now on. */
    suspend fun join(pairs: List<Pair<String, String>>) { if (pairs != same) { same = pairs; opened.await(); sort() } }

    // Topics, searches and publishers

    /** Looks for [words] everywhere, unless that was done within [every] seconds. The message says what went wrong. */
    suspend fun search(words: String, every: Int = 10 * 60): String? {
        opened.await()
        val key = words.trim().lowercase()
        if (key.isEmpty() || clock() - (_found.value[key]?.at ?: 0) < every) return null
        var problem: Throwable? = null
        for (url in Catalog.searches(words.trim())) {
            val stories = attempt { read(url, null, null, null)?.stories }.onFailure { problem = it }.getOrNull().orEmpty()
            if (stories.isEmpty()) continue
            _found.update { it + (key to Fetched(clock(), stories.sortedByDescending { s -> s.at })) }
            // What is followed is there again at the next start; other searches are not kept.
            val kept = _state.value.follows.map { it.words.lowercase() }
            withContext(io) { store.write(FOUND, Shelf.serializer(), Shelf(_found.value.filterKeys { it in kept })) }
            return null
        }
        return problem?.let(::words) ?: "Nothing found"
    }

    /** What is known about [words]: found by a search, or among the stories that are here anyway. It reads all of them, which takes a while. */
    suspend fun about(words: String, found: Map<String, Fetched> = _found.value, edition: Edition = _edition.value): List<Cluster> = withContext(compute) {
        val s = _state.value
        val about = Taste.matcher(Follow(words))
        val here = edition.all.flatMap { it.stories }.filter { ensureActive(); about(it) }
        val there = found[words.trim().lowercase()]?.stories.orEmpty()
        Grouping.group((here + there).filterNot(Taste.unwanted(s, words)).distinctBy { it.url }, clock()).sortedByDescending { it.newest }
    }

    fun from(source: Source, edition: Edition = _edition.value): List<Cluster> =
        edition.all.flatMap { it.stories }.filter { it.sourceId == source.id }.sortedByDescending { it.at }.map { Cluster(listOf(it)) }

    /** Adds the feed behind [typed], an address of a feed or of a site that has one. Gives back what to say about it. */
    suspend fun addFeed(typed: String, name: String? = null, topic: Topic = Topic.TOP): Result<Source> = attempt {
        val start = Links.typed(typed) ?: throw IOException("That is not an address")
        val bytes = web.bytes(start)
        val direct = withContext(compute) { FeedReader.read(bytes, start, clock()) }
        val (url, feed) = if (direct != null && direct.stories.isNotEmpty()) start to direct
        else withContext(compute) { FeedReader.advertised(bytes.decodeToString(), start) }.firstNotNullOfOrNull { u -> read(u, null, null, null)?.takeIf { it.stories.isNotEmpty() }?.let { u to it } } ?: throw IOException("There is no feed at that address")
        val known = sources().firstOrNull { url in it.feeds.values }
        if (known != null) { switch(known, true); return@attempt known }
        val source = Source("own:$url", name ?: feed.title, Links.host(feed.site ?: url), mapOf(topic to url), "Added by you", own = true)
        update { copy(own = own + source, favorites = favorites + source.id) }
        source
    }

    fun remove(source: Source) = update { copy(own = own.filter { it.id != source.id }, favorites = favorites - source.id, switched = switched - source.id) }
    fun switch(source: Source, on: Boolean) = update { copy(switched = if (on == source.usual) switched - source.id else switched + (source.id to on), muted = if (on) muted - source.name else muted) }
    fun favorite(source: Source, on: Boolean) = update { copy(favorites = if (on) favorites + source.id else favorites - source.id) }.also { if (on) switch(source, true) }
    fun mute(name: String, on: Boolean) = update { copy(muted = if (on) muted + name else muted - name) }

    /** Hides all stories that have every one of [words]; false if they say nothing by themselves, like "the". */
    fun hide(words: String): Boolean {
        val w = words.trim().replace(Regex("\\s+"), " ")
        if (Grouping.words(w).isEmpty()) return false
        update { if (hidden.any { it.equals(w, true) }) this else copy(hidden = hidden + w) }
        return true
    }
    fun unhide(words: String) = update { copy(hidden = hidden - words) }

    fun follow(words: String, place: Boolean = false) = words.trim().takeIf { it.isNotEmpty() }?.let { w -> update { if (follows.any { it.words.equals(w, true) }) this else copy(follows = follows + Follow(w, place, seen = clock())) } } ?: Unit
    fun unfollow(words: String) = update { copy(follows = follows.filterNot { it.words.equals(words, true) }) }
    /** The person looks at everything about [words] now. */
    fun visit(words: String) = refollow(words) { copy(seen = clock()) }
    /** Puts what is followed in the order of [words]; what is not among them comes last. */
    fun arrangeFollows(words: List<String>) = update { copy(follows = follows.sortedBy { f -> words.indexOf(f.words).takeIf { it >= 0 } ?: words.size }) }
    /** Switches notifications about [words] on or off. The first one that is switched on is the only one, until others are too. */
    fun ring(words: String, on: Boolean) = update {
        if (on && !prefs.followAlerts) copy(prefs = prefs.copy(followAlerts = true), follows = follows.map { it.copy(quiet = it.words != words) })
        else copy(follows = follows.map { if (it.words == words) it.copy(quiet = !on) else it })
    }
    private fun refollow(words: String, change: Follow.() -> Follow) = update { if (follows.none { it.words.equals(words.trim(), true) }) this else copy(follows = follows.map { if (it.words.equals(words.trim(), true)) it.change() else it }) }

    fun follows(words: String, s: AppState = _state.value) = s.follows.any { it.words.equals(words.trim(), true) }

    // Stories

    /** Notes that [story] was opened, and learns from it. */
    fun open(story: Story) = update {
        val again = history.firstOrNull { it.story.url == story.url }
        copy(history = (listOf(again?.copy(at = clock()) ?: Opened(story, clock())) + history.filter { it.story.url != story.url }).take(HISTORY), taste = if (again != null) taste else Taste.learned(taste, story, Taste.OPENED))
    }

    /** Notes that [story] was read to its end, which says more than that it was opened. */
    fun finish(story: Story) = update {
        val opened = history.firstOrNull { it.story.url == story.url }
        if (opened == null || opened.finished) this
        else copy(history = history.map { if (it === opened) it.copy(finished = true) else it }, taste = Taste.learned(taste, story, Taste.FINISHED))
    }

    /** Remembers how many paragraphs down [story] was left. */
    fun leave(story: Story, place: Int) = update { if (history.none { it.story.url == story.url && it.place != place }) this else copy(history = history.map { if (it.story.url == story.url) it.copy(place = place) else it }) }
    fun place(story: Story): Int = _state.value.history.firstOrNull { it.story.url == story.url }?.place ?: 0

    /** More or fewer like this one. */
    fun like(story: Story, more: Boolean) = update { copy(taste = Taste.learned(taste, story, if (more) 1f else -1f)) }

    fun isSaved(story: Story, s: AppState = _state.value) = s.saved.any { it.url == story.url }

    /** Saves [story] with its text, or lets go of it. */
    fun save(story: Story, on: Boolean) {
        update { copy(saved = if (on) listOf(story) + saved.filter { it.url != story.url } else saved.filter { it.url != story.url }) }
        if (on) scope.launch { attempt { article(story) } }
    }

    /** The article behind [story], as it was kept or from its page. Fails with an [IOException] that says why. */
    suspend fun article(story: Story): Article {
        withContext(io) { store.article(story.url) }?.let { return it }
        val html = web.page(story.url)
        val article = withContext(compute) { ArticleReader.read(html, story.url) } ?: throw IOException("This page has no text to show")
        keep(story, article)
        return article
    }

    /** Keeps the text of what was saved or read, to be read without a connection and found again. */
    suspend fun keep(story: Story, article: Article) { if (_state.value.let { s -> isSaved(story, s) || s.history.any { it.story.url == story.url } }) withContext(io) { store.save(article, story.url) } }

    /** Everything that was saved or read, with its text. It reads many files, which takes a moment. */
    suspend fun kept(): List<Kept> = withContext(io) {
        val s = _state.value
        val saved = s.saved.map { it.url }.toSet()
        (s.saved + s.history.map { it.story }).distinctBy { it.url }.map { story ->
            ensureActive()
            Kept(story, story.url in saved, store.article(story.url)?.blocks.orEmpty().filter { it.text.isNotEmpty() }.joinToString("\n") { it.text })
        }
    }

    private fun AppState.keeps() = (saved + history.map { it.story }).map { it.url }

    /** Fetches the saved articles and the first [count] stories, to be read without a connection. */
    suspend fun download(count: Int) {
        val s = _state.value
        val wanted = (s.saved + _edition.value.forYou.take(count).map { it.lead }).distinctBy { it.url }
        withContext(io) { store.keepArticles(wanted.map { it.url } + s.keeps()) }
        for (story in wanted) {
            if (withContext(io) { store.hasArticle(story.url) }) continue
            attempt {
                val html = web.page(story.url)
                withContext(compute) { ArticleReader.read(html, story.url) }?.let { a -> withContext(io) { store.save(a, story.url) } }
            }
        }
    }

    // Backup

    fun backup(): String = StateJson.encodeToString(AppState.serializer(), _state.value.copy(history = emptyList()))

    /** False if [text] is no backup. */
    fun restore(text: String): Boolean {
        if (!text.trimStart().startsWith("{")) return false
        val s = runCatching { StateJson.decodeFromString(AppState.serializer(), text) }.getOrNull() ?: return false
        _state.value = s.copy(history = _state.value.history, welcomed = true)
        return true
    }

    companion object {
        private const val SHELF = "stories.json"
        private const val FOUND = "found.json"
        private const val HISTORY = 300

        /** Older stories are not news any more. */
        private const val OLD = 4 * 24 * 3600

        fun arrange(s: AppState, stories: List<Story>, now: Long, same: List<Pair<String, String>> = emptyList()): Edition {
            // Some publishers write little and well; from them older stories are welcome too.
            val fresh = stories.groupBy { it.sourceId }.flatMap { (_, own) -> own.sortedByDescending { it.at }.let { o -> o.filterIndexed { i, it -> now - it.at < OLD || i < 3 && now - it.at < 5 * OLD } } }.filterNot(Taste.unwanted(s))
            // The same story can be in several sections of a publisher; the special one says more than the front page.
            val once = fresh.groupBy { it.url }.map { (_, same) -> same.maxBy { it.topic?.ordinal ?: 0 } }
            val sections = fresh.groupBy({ it.url }, { it.topic })
            val clusters = Grouping.join(Grouping.group(once, now), same, now)
            val weights = clusters.associateWith { Grouping.weight(it, now) }
            val topics = Topic.entries.associateWith { topic ->
                clusters.filter { c -> if (topic == Topic.TOP) c.stories.any { topic in sections.getValue(it.url) } || c.sources >= 3 else c.stories.count { topic in sections.getValue(it.url) } * 2 >= c.stories.size }
                    .sortedByDescending { weights.getValue(it) }
            }
            val read = if (s.prefs.hideRead) s.history.map { it.story.url }.toSet() else emptySet()
            val rated = clusters.filter { it.lead.url !in read }.map { c -> c to weights.getValue(c) * c.stories.maxOf { Taste.factor(it, s) } }
            val knowledge = balanced(rated.filter { (c, _) -> c.lead.topic in KNOWLEDGE && (s.taste["t:${c.lead.topic}"] ?: 0f) > -1f }, s, 6)
            return Edition(balanced(rated, s, 120), topics, clusters, briefing(topics[Topic.TOP].orEmpty()), knowledge)
        }

        private val KNOWLEDGE = setOf(Topic.TECHNOLOGY, Topic.LINUX, Topic.SCIENCE)

        /** The five biggest stories, no more than two of them from one section while there are others. */
        private fun briefing(top: List<Cluster>): List<Cluster> {
            val first = ArrayList<Cluster>()
            for (c in top.take(40)) if (first.size < 5 && first.count { it.lead.topic == c.lead.topic } < 2) first += c
            return (first + top.filter { it !in first }).take(5)
        }

        /**
         * The best of [rated], with room for every section. What everyone writes about would fill the page otherwise, and
         * that is mostly politics: the more a section has had already, the better its next story must be. Sections that are
         * liked get more room, and no more than two in a row come from one section or publisher while there are others.
         */
        private fun balanced(rated: List<Pair<Cluster, Double>>, s: AppState, most: Int): List<Cluster> {
            val left = rated.groupBy { it.first.lead.topic ?: Topic.TOP }.mapValues { (_, all) -> all.sortedByDescending { it.second }.toMutableList() }.toMutableMap()
            val had = HashMap<Topic, Int>()
            val out = ArrayList<Cluster>()
            while (left.isNotEmpty() && out.size < most) {
                val last = out.takeLast(2).takeIf { it.size == 2 }
                val same = last?.map { it.lead.topic ?: Topic.TOP }?.distinct()?.singleOrNull()
                val publisher = last?.map { it.lead.source }?.distinct()?.singleOrNull()
                val (topic, next) = left.entries.filter { it.key != same || left.size == 1 }
                    .map { (topic, own) -> topic to (own.take(12).firstOrNull { it.first.lead.source != publisher } ?: own.first()) }
                    .maxBy { (topic, next) -> next.second / (1 + (had[topic] ?: 0) / Taste.share(topic, s)).pow(2) }
                out += next.first
                had.merge(topic, 1, Int::plus)
                left.getValue(topic).let { own -> own.remove(next); if (own.isEmpty()) left.remove(topic) }
            }
            return out
        }

        /** What to tell about something that failed. */
        fun words(problem: Throwable?): String = when (problem) {
            is WebError -> if (problem.code == 404 || problem.code == 410) "The page is gone" else "The site answered with error ${problem.code}"
            is java.net.UnknownHostException, is java.net.ConnectException, is java.net.NoRouteToHostException -> "No connection"
            is java.net.SocketTimeoutException, is java.io.InterruptedIOException -> "The site takes too long to answer"
            is javax.net.ssl.SSLException -> "No secure connection to the site"
            is IOException -> problem.message?.takeIf { it.length < 60 } ?: "No connection"
            else -> "Something went wrong"
        }
    }
}

/** Like runCatching, but for what can go wrong with a network or a file only, and never for being cancelled. */
inline fun <T> attempt(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: IOException) {
    Result.failure(e)
} catch (e: IllegalArgumentException) {
    // An address that is none.
    Result.failure(e)
}
