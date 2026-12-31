package com.l0gic0l.materialnews.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.l0gic0l.materialnews.NewsApp
import com.l0gic0l.materialnews.block.Blocker
import com.l0gic0l.materialnews.brief.Briefer
import com.l0gic0l.materialnews.data.Store
import com.l0gic0l.materialnews.data.UiPrefs
import com.l0gic0l.materialnews.news.News
import com.l0gic0l.materialnews.widget.Widgets
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** What happens while nobody is looking: the news and the filter lists are brought up to date, and what was asked for is told. */
class Background(private val context: Context, private val news: News, private val blocker: Blocker, private val briefer: Briefer, private val store: Store, private val io: CoroutineDispatcher = Dispatchers.IO, private val clock: () -> ZonedDateTime = ZonedDateTime::now) {
    private val notifier = Notifier(context)
    private val telling = Mutex()

    /** False if the news could not be fetched. */
    suspend fun update(): Boolean {
        val s = news.state.value
        // A little less than was set, for the phone is never on the dot.
        news.refresh(every = (s.prefs.refreshMinutes.coerceAtLeast(30) - 5) * 60)
        if (s.prefs.followAlerts) for (f in s.follows.filterNot { it.quiet }) news.search(f.words, every = 50 * 60)
        blocker.update(clock().toEpochSecond())
        news.download(s.prefs.offline)
        tell()
        // What is not done by then is done the next time.
        withTimeoutOrNull(PATIENCE / 2) { briefer.weekly() }
        Widgets.refresh(context)
        return news.status.value.problem == null
    }

    private suspend fun tell() = telling.withLock {
        // Without permission nothing would be seen, and it must not count as told.
        if (!notifier.allowed) return@withLock
        val before = withContext(io) { store.read(SENT, Sent.serializer()) } ?: Sent()
        // The briefing is told with what a model writes about it, or without if that takes too long for Android's patience.
        if (Notices.briefingDue(news.state.value.prefs, before, clock())) withTimeoutOrNull(PATIENCE) { briefer.forNotice() }
        val due = Notices.due(news.state.value, news.edition.value, news.found.value, before, clock(), briefer.digest.value)
        // First written down, then sent: rather once too few than again and again.
        if (due.sent != before) withContext(io) { store.write(SENT, Sent.serializer(), due.sent) }
        due.notices.forEach(notifier::show)
    }

    private companion object { const val SENT = "sent.json"; const val PATIENCE = 5 * 60_000L }
}

/** The phone wakes the app for this every now and then. */
class Updates(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = if (NewsApp.of(applicationContext).background.update() || runAttemptCount >= TRIES) Result.success() else Result.retry()

    private companion object { const val TRIES = 2 }
}

/** When the phone is to wake the app. */
object Schedule {
    const val NAME = "updates"

    /** Minutes between two updates, or 0 for none. Notifications have to look often to come in time. */
    fun every(p: UiPrefs): Int = if (p.briefing || p.bigNews || p.followAlerts) minOf(30, p.refreshMinutes.takeIf { it > 0 } ?: 30) else p.refreshMinutes

    fun set(context: Context, minutes: Int, wifiOnly: Boolean) {
        val phone = WorkManager.getInstance(context)
        if (minutes == 0) { phone.cancelUniqueWork(NAME); return }
        val work = PeriodicWorkRequestBuilder<Updates>(minutes.toLong(), TimeUnit.MINUTES).setConstraints(Constraints.Builder().setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED).build()).build()
        phone.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, work)
    }
}
