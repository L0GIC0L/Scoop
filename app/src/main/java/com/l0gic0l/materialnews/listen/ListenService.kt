@file:OptIn(UnstableApi::class)

package com.l0gic0l.materialnews.listen

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.l0gic0l.materialnews.MainActivity
import com.l0gic0l.materialnews.NewsApp
import com.l0gic0l.materialnews.R
import com.l0gic0l.materialnews.data.Pictures
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Keeps the app alive while it reads aloud, and gives the phone its notification with buttons. */
class ListenService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val app = NewsApp.of(this)
        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).setChannelName(R.string.listening).build().apply { setSmallIcon(R.drawable.ic_news) })
        val open = PendingIntent.getActivity(this, 0, MainActivity.intent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session = MediaSession.Builder(this, RadioPlayer(app.radio, { app.news.state.value.prefs.pictures == Pictures.ALWAYS })).setSessionActivity(open).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }

    companion object {
        /** Has the service there as long as the [radio] is on. */
        suspend fun follow(context: Context, radio: Radio) {
            var link: ListenableFuture<MediaController>? = null
            radio.air.map { it != null }.distinctUntilChanged().collect { on ->
                if (on) link = MediaController.Builder(context, SessionToken(context, ComponentName(context, ListenService::class.java))).buildAsync()
                else { link?.let(MediaController::releaseFuture); link = null }
            }
        }
    }
}
