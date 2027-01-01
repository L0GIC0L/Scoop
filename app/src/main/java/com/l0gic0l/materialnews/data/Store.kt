package com.l0gic0l.materialnews.data

import com.l0gic0l.materialnews.news.Source
import com.l0gic0l.materialnews.news.Story
import com.l0gic0l.materialnews.reader.Article
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/** Something followed by its words: a topic, a person, a team or a town. */
@Serializable
data class Follow(
    val words: String, val place: Boolean = false,
    /** No notifications about this one. */
    val quiet: Boolean = false,
    /** When the person last looked at all of it, in seconds; 0 for never. */
    val seen: Long = 0,
)

/** A story that was opened, and when. */
@Serializable
data class Opened(val story: Story, val at: Long, /** Read to its end. */ val finished: Boolean = false, /** How many paragraphs down it was left, or 0. */ val place: Int = 0)

/** Everything the person set up and did. */
@Serializable
data class AppState(
    val prefs: UiPrefs = UiPrefs(),
    /** False until the first page was filled in or passed over. */
    val welcomed: Boolean = false,
    val follows: List<Follow> = emptyList(),
    /** Publishers whose stories come first and have a page of their own under Following. */
    val favorites: Set<String> = emptySet(),
    /** Publishers switched on or off, where that differs from the catalog. */
    val switched: Map<String, Boolean> = emptyMap(),
    /** Publishers never to be shown, by name, wherever their stories come from. */
    val muted: Set<String> = emptySet(),
    /** Stories with these words are never shown. Each entry can have several, all of which a story must have. */
    val hidden: List<String> = emptyList(),
    val own: List<Source> = emptyList(),
    /** The newest first. */
    val saved: List<Story> = emptyList(),
    val history: List<Opened> = emptyList(),
    /** How much is liked or not, by topic ("t:SCIENCE"), publisher ("s:NPR") and word ("w:volcano"). */
    val taste: Map<String, Float> = emptyMap(),
    val searches: List<String> = emptyList(),
)

/** The files: what was set up, the last stories and the articles kept to read without a connection. */
class Store(private val dir: File) {
    private val state = File(dir, "state.json")
    private val articles = File(dir, "articles")

    fun load(): AppState = read(state, AppState.serializer()) ?: AppState()
    fun save(value: AppState) = write(state, AppState.serializer(), value)

    fun article(url: String): Article? = read(file(url), Article.serializer())
    fun save(article: Article, url: String) = write(file(url), Article.serializer(), article)
    fun hasArticle(url: String): Boolean = file(url).exists()

    /** Deletes the articles of all other addresses. */
    fun keepArticles(urls: Collection<String>) {
        val names = urls.map { file(it).name }.toSet()
        articles.listFiles()?.forEach { if (it.name !in names) it.delete() }
    }

    private fun file(url: String) = File(articles, MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).take(16).joinToString("") { "%02x".format(it) } + ".json")

    /** A file that cannot be read counts as none: starting fresh beats not starting. */
    fun <T> read(file: File, of: KSerializer<T>): T? = runCatching { StateJson.decodeFromString(of, file.readText()) }.getOrNull()

    /** Replaces the file in one step, so that a crash leaves the old one or the new one. */
    fun <T> write(file: File, of: KSerializer<T>, value: T) {
        file.parentFile?.mkdirs()
        val draft = File(file.path + ".new")
        draft.writeText(StateJson.encodeToString(of, value))
        Files.move(draft.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    fun <T> read(name: String, of: KSerializer<T>): T? = read(File(dir, name), of)
    fun <T> write(name: String, of: KSerializer<T>, value: T) = write(File(dir, name), of, value)
}
