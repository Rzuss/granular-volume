package com.granularvolume.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.audiofx.AudioEffect
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * 1.8.2: the sound sessions other apps announce to equalizers, as most music players do.
 *
 * Only the numbers are kept, in memory, while the control runs. They are what [QuietWay.PER_APP]
 * attaches to on a phone that refuses an effect on the whole output. Listening from the start of
 * the control means that way finds the player that is already open.
 */
object AnnouncedSessions {

    private const val TAG = "GranularVolume:Sessions"

    /** Any app may send this broadcast, so the list is bounded and only valid numbers enter. */
    private const val MAX_SESSIONS = 16

    private val sessions = LinkedHashSet<Int>()

    /** Told on the main thread: the session, and whether it opened (true) or closed. */
    @Volatile
    var listener: ((session: Int, opened: Boolean) -> Unit)? = null

    @Synchronized
    fun current(): List<Int> = sessions.toList()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val id = intent?.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1) ?: return
            if (id <= 0) return
            when (intent.action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> open(id)
                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> close(id)
            }
        }
    }

    private fun open(id: Int) {
        val dropped = synchronized(this) {
            sessions.remove(id)
            sessions.add(id)
            if (sessions.size > MAX_SESSIONS) sessions.first().also { sessions.remove(it) } else null
        }
        Log.i(TAG, "session $id announced")
        if (dropped != null) listener?.invoke(dropped, false)
        listener?.invoke(id, true)
    }

    private fun close(id: Int) {
        val known = synchronized(this) { sessions.remove(id) }
        if (known) listener?.invoke(id, false)
    }

    fun start(context: Context) {
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter().apply {
                addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
                addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
            },
            // Other apps send it, so it has to be open to them.
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    fun stop(context: Context) {
        runCatching { context.unregisterReceiver(receiver) }
        listener = null
        synchronized(this) { sessions.clear() }
    }
}
