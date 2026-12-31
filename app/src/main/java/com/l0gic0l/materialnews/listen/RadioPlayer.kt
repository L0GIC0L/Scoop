@file:OptIn(UnstableApi::class)

package com.l0gic0l.materialnews.listen

import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.MainScope

/** The [radio] as the phone knows players: for its notification, the lock screen, headsets and watches. */
class RadioPlayer(private val radio: Radio, private val pictures: () -> Boolean, private val scope: CoroutineScope = MainScope()) : SimpleBasePlayer(Looper.getMainLooper()) {
    init { scope.launch { radio.air.collect { invalidateState() } } }

    override fun getState(): State {
        val a = radio.air.value
        val can = Player.Commands.Builder().addAll(
            Player.COMMAND_PLAY_PAUSE, Player.COMMAND_PREPARE, Player.COMMAND_STOP, Player.COMMAND_RELEASE, Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA,
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, Player.COMMAND_SEEK_TO_MEDIA_ITEM,
        ).build()
        val state = State.Builder().setAvailableCommands(can).setAudioAttributes(SPOKEN)
        if (a == null) return state.setPlaybackState(STATE_IDLE).build()
        return state.setPlaylist(a.items.mapIndexed { i, item ->
            val s = item.story
            val about = MediaMetadata.Builder().setTitle(s.title).setArtist(s.source).setTrackNumber(i + 1).setTotalTrackCount(a.items.size)
            if (pictures()) s.image?.let { about.setArtworkUri(Uri.parse(it)) }
            MediaItemData.Builder("$i ${s.url}").setMediaItem(MediaItem.Builder().setMediaId(s.url).setMediaMetadata(about.build()).build()).build()
        }).setCurrentMediaItemIndex(a.at).setPlaybackState(if (a.loading) STATE_BUFFERING else STATE_READY).setPlayWhenReady(a.playing, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST).build()
    }

    private fun done(): ListenableFuture<*> = Futures.immediateVoidFuture()
    override fun handleSetPlayWhenReady(playWhenReady: Boolean) = done().also { if (playWhenReady) radio.play() else radio.pause() }
    override fun handlePrepare() = done()
    override fun handleStop() = done().also { radio.stop() }
    override fun handleRelease() = done().also { scope.cancel() }
    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int) = done().also {
        when (seekCommand) {
            COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> radio.next()
            COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> radio.previous()
            else -> radio.skip(mediaItemIndex)
        }
    }

    private companion object { val SPOKEN: androidx.media3.common.AudioAttributes = androidx.media3.common.AudioAttributes.Builder().setUsage(androidx.media3.common.C.USAGE_MEDIA).setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_SPEECH).build() }
}
