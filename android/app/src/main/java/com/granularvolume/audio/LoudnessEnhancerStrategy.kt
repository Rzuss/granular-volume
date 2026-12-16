package com.granularvolume.audio

import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.util.Log

/**
 * Fallback AudioEffect strategy using LoudnessEnhancer.
 * NOTE: Negative gain support is OEM-dependent. This is a best-effort fallback.
 * Target gain is in millibels (mB): 1 dB = 100 mB, -10 dB = -1000 mB
 */
class LoudnessEnhancerStrategy(
    private val sessionId: Int = AudioEffectStrategy.GLOBAL_SESSION_ID
) : AudioEffectStrategy {

    override val way = QuietWay.LOUDNESS

    private val tag = "GranularVolume:LE"
    private var enhancer: LoudnessEnhancer? = null

    override var onControlChanged: ((granted: Boolean) -> Unit)? = null

    override fun initialize(): Boolean {
        return try {
            enhancer = LoudnessEnhancer(sessionId).also { le ->
                le.setTargetGain(0) // Start neutral
                le.enabled = true
                le.setControlStatusListener { _, granted -> onControlChanged?.invoke(granted) }
                Log.i(tag, "LoudnessEnhancer initialized (fallback mode)")
            }
            true
        } catch (e: RuntimeException) {
            Log.e(tag, "LoudnessEnhancer initialization failed: ${e.message}")
            false
        }
    }

    override fun hasControl(): Boolean = runCatching { enhancer?.hasControl() }.getOrNull() ?: true

    override fun isAlive(): Boolean {
        val effect = enhancer ?: return false
        // `enabled` is a local flag that stays true after the audio service died. Switching on
        // an effect that is already on costs nothing and answers with the real state.
        return runCatching {
            when (effect.setEnabled(true)) {
                AudioEffect.SUCCESS -> effect.enabled
                AudioEffect.ERROR_DEAD_OBJECT, AudioEffect.ERROR_NO_INIT -> false
                else -> true   // another app holds the control, or the device does not say
            }
        }.getOrDefault(true)
    }

    override fun setAttenuation(dB: Float) {
        val le = enhancer ?: return
        try {
            // Convert dB to millibels: 1 dB = 100 mB
            val mB = (dB * MILLIBELS_PER_DB).toInt()
            le.setTargetGain(mB)
        } catch (e: RuntimeException) {
            Log.e(tag, "setTargetGain failed: ${e.message}")
        }
    }

    override fun release() {
        enhancer?.run {
            runCatching { setEnabled(false) }
            release()
        }
        enhancer = null
        Log.i(tag, "LoudnessEnhancer released")
    }

    private companion object {
        const val MILLIBELS_PER_DB = 100
    }
}
