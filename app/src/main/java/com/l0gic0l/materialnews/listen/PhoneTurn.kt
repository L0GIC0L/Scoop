package com.l0gic0l.materialnews.listen

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.PowerManager
import androidx.core.content.ContextCompat

/** Asks the phone for the loudspeaker, and goes silent when the headphones are pulled out. */
class PhoneTurn(private val context: Context) : Turn {
    override var lost: (Boolean) -> Unit = {}
    override var back: () -> Unit = {}

    private val sound = context.getSystemService(AudioManager::class.java)
    // The voice comes from another app, so nothing else keeps this one awake between two stories.
    private val awake = context.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "scoop:listen").apply { setReferenceCounted(false) }
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(SPOKEN).setWillPauseWhenDucked(true).setOnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> back()
            AudioManager.AUDIOFOCUS_LOSS -> { lost(true); leave() }
            else -> { lost(false); rest() }
        }
    }.build()
    private val unplugged = object : BroadcastReceiver() { override fun onReceive(context: Context, intent: Intent) { lost(true); leave() } }
    private var listening = false

    @SuppressLint("WakelockTimeout") // It is given back when the stories end, and with the process at the latest.
    override fun take(): Boolean {
        if (sound.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        awake.acquire()
        beHeard()
        if (!listening) { listening = true; ContextCompat.registerReceiver(context, unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED) }
        return true
    }

    private var silence: AudioTrack? = null

    /**
     * Android gives the buttons of a headset to the app that was last heard itself. The voice belongs to another app,
     * so without this moment of silence of our own the buttons would do nothing, or start the music from before.
     */
    private fun beHeard() {
        runCatching {
            silence?.release()
            val format = AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
            silence = AudioTrack.Builder().setAudioAttributes(SPOKEN).setAudioFormat(format).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(RATE).build().apply { write(ShortArray(RATE / 2), 0, RATE / 2); play() }
        }
    }

    private fun rest() { if (awake.isHeld) awake.release() }

    override fun leave() {
        rest()
        silence?.release(); silence = null
        if (listening) { listening = false; context.unregisterReceiver(unplugged) }
        sound.abandonAudioFocusRequest(request)
    }

    companion object {
        private const val RATE = 16_000
        val SPOKEN: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    }
}
