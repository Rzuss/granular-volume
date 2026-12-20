package com.granularvolume.audio

import android.content.Context
import android.media.AudioManager
import android.media.Spatializer
import android.os.Build
import android.util.Log
import java.util.concurrent.Executor

/**
 * 1.8.3: what Android says about spatial audio on this phone, right now.
 *
 * Read only. Nothing here changes a setting or touches the sound; it answers two questions the
 * app could not answer before: "is spatial audio the reason this phone refuses the quiet steps"
 * (one phone on Android 17 refused them only while spatial audio was on) and "did that
 * just change", so the effect is looked after at that moment too.
 *
 * Android's own spatializer exists from Android 12L. A phone whose maker does the same thing
 * inside the earphones or in its own sound chip says nothing here, and then this class says
 * [State.NONE]: the app claims nothing it cannot see.
 */
object SpatialAudio {

    enum class State(val key: String) {
        /** No spatializer on this phone, or an Android version without one. */
        NONE("none"),
        OFF("off"),
        /** Switched on and usable on the output in use. */
        ON("on")
    }

    private const val TAG = "GranularVolume:Spatial"

    fun state(context: Context): State {
        EffectProbe.pretend(context, "spatial")?.let { asked ->
            return State.values().firstOrNull { it.key == asked } ?: State.NONE
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2) return State.NONE
        return runCatching {
            val sp = context.getSystemService(AudioManager::class.java).spatializer
            when {
                sp.immersiveAudioLevel == Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE -> State.NONE
                sp.isEnabled && sp.isAvailable -> State.ON
                else -> State.OFF
            }
        }.getOrElse {
            Log.w(TAG, "Spatializer not readable: ${it.message}")
            State.NONE
        }
    }

    /**
     * Calls [onChange] whenever spatial audio is switched on or off, or becomes usable or
     * unusable on the current output. Returns the way to stop listening, or null where there is
     * nothing to listen to.
     */
    fun watch(context: Context, executor: Executor, onChange: () -> Unit): (() -> Unit)? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2) return null
        return runCatching {
            val sp = context.getSystemService(AudioManager::class.java).spatializer
            if (sp.immersiveAudioLevel == Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE) return null
            val listener = object : Spatializer.OnSpatializerStateChangedListener {
                override fun onSpatializerEnabledChanged(spat: Spatializer, enabled: Boolean) = onChange()
                override fun onSpatializerAvailableChanged(spat: Spatializer, available: Boolean) = onChange()
            }
            sp.addOnSpatializerStateChangedListener(executor, listener)
            val stop: () -> Unit = { runCatching { sp.removeOnSpatializerStateChangedListener(listener) } }
            stop
        }.getOrElse {
            Log.w(TAG, "Spatializer not watchable: ${it.message}")
            null
        }
    }
}
