package com.l0gic0l.materialnews.brief

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.l0gic0l.tritomite.client.Jobs
import com.l0gic0l.tritomite.client.Tritomite
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Whether there is a language model to ask: the app that holds it may be missing, or the model in it. */
enum class There { NO_APP, NO_MODEL, READY }

/** A language model that can be asked to write. */
interface Pen {
    /** As of the last [look]. */
    val there: StateFlow<There>
    /** What the model is called. */
    val name: String?

    /** Looks whether there is a model now. */
    suspend fun look(): There

    /** What the model answers, in no more than [most] tokens. With [later] nobody is waiting, so all others go first. Fails with an [IOException] that says why. */
    suspend fun ask(system: String, prompt: String, most: Int, later: Boolean = false): String

    /** Lets the model leave the memory. */
    suspend fun rest()

    /** Opens the place where the model comes from. */
    fun opening(): Intent
}

/** The model in Tritomite, the app that keeps one copy for all apps with its signature. It runs on the phone. */
class TritomitePen(context: Context) : Pen {
    private val line = Tritomite(context)
    private val now = MutableStateFlow(line.state.value.there())
    override val there: StateFlow<There> = now
    override val name: String? get() = line.state.value.model

    private fun Tritomite.State.there() = if (!here) There.NO_APP else if (!writes) There.NO_MODEL else There.READY

    override suspend fun look(): There = line.refresh().there().also { now.value = it }

    override suspend fun ask(system: String, prompt: String, most: Int, later: Boolean): String =
        line.work(Jobs.WRITE, Bundle().apply { putString(Jobs.SYSTEM, system); putString(Jobs.PROMPT, prompt); putDouble(Jobs.TEMPERATURE, 0.1); putInt(Jobs.MOST, most); putBoolean(Jobs.LATER, later) }).getString(Jobs.TEXT).orEmpty()

    override suspend fun rest() = line.rest()

    override fun opening(): Intent = (line.opening(Jobs.PART_TEXT) ?: line.getting()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
