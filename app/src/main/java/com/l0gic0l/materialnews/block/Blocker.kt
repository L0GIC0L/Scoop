package com.l0gic0l.materialnews.block

import android.content.Context
import com.l0gic0l.materialnews.data.Web
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/** Keeps the filter lists: those that came with the app until newer ones have been fetched. */
class Blocker(private val folder: File, private val web: Web, scope: CoroutineScope, io: CoroutineDispatcher = Dispatchers.IO, private val packed: () -> Sequence<String>) {
    constructor(context: Context, web: Web, scope: CoroutineScope) : this(
        File(context.filesDir, "filters"), web, scope, packed = { context.assets.open("filters.txt").bufferedReader().readLines().asSequence() },
    )

    private val dispatcher = io
    private val files = LISTS.map { File(folder, it.first) }

    /** When the lists were last fetched, in seconds; 0 while those that came with the app are in use. */
    private val _fetchedAt = MutableStateFlow(age())
    val fetchedAt: StateFlow<Long> = _fetchedAt

    /** Null until the lists have been read, which takes a moment. */
    @Volatile var filters: Filters? = null
        private set

    private val first: Deferred<Unit> = scope.async(io) { filters = read() }

    /** Waits until pages can be opened without ads. */
    suspend fun ready(): Filters { first.await(); return filters!! }

    private fun age(): Long = if (files.all { it.exists() }) files.minOf { it.lastModified() } / 1000 else 0

    private fun read(): Filters = runCatching { if (files.all { it.exists() }) Filters(files.asSequence().flatMap { it.readLines() }) else null }.getOrNull()?.takeIf { it.size > LEAST } ?: Filters(packed())

    /** Fetches the lists if they are a few days old, or now with [force]. False if that failed. */
    suspend fun update(now: Long, force: Boolean = false): Boolean {
        if (!force && now - _fetchedAt.value < MAX_AGE) return true
        return try {
            val texts = LISTS.map { web.text(it.second) }
            withContext(dispatcher) {
                // A page that says "try later" must not take the place of a list.
                if (texts.any { !it.startsWith("[Adblock") }) return@withContext false
                val new = Filters(texts.asSequence().flatMap { it.lineSequence() })
                if (new.size <= LEAST) return@withContext false
                folder.mkdirs()
                files.zip(texts).forEach { (file, text) ->
                    val draft = File(file.path + ".new")
                    draft.writeText(text)
                    Files.move(draft.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
                filters = new
                _fetchedAt.value = now
                true
            }
        } catch (e: IOException) {
            false
        }
    }

    companion object {
        val LISTS = listOf("easylist.txt" to "https://easylist.to/easylist/easylist.txt", "easyprivacy.txt" to "https://easylist.to/easylist/easyprivacy.txt")
        private const val MAX_AGE = 4 * 24 * 3600L

        /** Fewer rules than this are no list worth having. */
        private const val LEAST = 1000
    }
}
