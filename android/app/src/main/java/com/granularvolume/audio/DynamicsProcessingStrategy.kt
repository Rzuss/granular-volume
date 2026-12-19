package com.granularvolume.audio

import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.util.Log

/**
 * AudioEffect strategy using DynamicsProcessing (API 28+).
 * Applies clean, flat-spectrum output gain — no tonal coloring.
 *
 * Advantage: The output gain stage is a linear scaler applied after all other
 * processing, giving us precise dB control without EQ artifacts.
 *
 * 1.8.2: one class, three shapes ([QuietWay.STANDARD], [QuietWay.LIMITER], [QuietWay.POST_GAIN]),
 * on the output mix or inside one app's session.
 */
class DynamicsProcessingStrategy(
    override val way: QuietWay = QuietWay.STANDARD,
    private val sessionId: Int = AudioEffectStrategy.GLOBAL_SESSION_ID
) : AudioEffectStrategy {

    private val tag = "GranularVolume:DynProc"
    private var dp: DynamicsProcessing? = null

    override var onControlChanged: ((granted: Boolean) -> Unit)? = null

    override fun channelCount(): Int? = runCatching { dp?.channelCount }.getOrNull()

    override fun initialize(): Boolean {
        var created: DynamicsProcessing? = null
        return try {
            val limiter = way != QuietWay.STANDARD
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                /* channelCount */ CHANNEL_COUNT,
                /* preEqInUse */ false, /* preEqBandCount */ 0,
                /* mbcInUse */ false, /* mbcBandCount */ 0,
                /* postEqInUse */ false, /* postEqBandCount */ 0,
                /* limiterInUse */ limiter
            ).build()

            val effect = DynamicsProcessing(AudioEffectStrategy.EFFECT_PRIORITY, sessionId, config)
            created = effect
            if (limiter) effect.setLimiterAllChannelsTo(limiterWith(0f))
            effect.setEnabled(true)
            // Created and ours, yet it did not switch on: it will never move the sound. Without
            // the control it is another app's to switch, which is a different story (1.8.0).
            if (effect.hasControl() && !effect.enabled) {
                Log.w(tag, "DynamicsProcessing (${way.key}) did not switch on")
                effect.release()
                return false
            }
            effect.setControlStatusListener { _, granted -> onControlChanged?.invoke(granted) }
            dp = effect
            Log.i(tag, "DynamicsProcessing initialized successfully (${way.key}, session $sessionId)")
            true
        } catch (e: RuntimeException) {
            Log.e(tag, "DynamicsProcessing (${way.key}) initialization failed: ${e.message}")
            runCatching { created?.release() }
            false
        }
    }

    /** Catches nothing at or below full scale less a decibel, so it only ever carries the gain. */
    private fun limiterWith(postGainDb: Float) = DynamicsProcessing.Limiter(
        /* inUse */ true, /* enabled */ true, /* linkGroup */ 0,
        LIMITER_ATTACK_MS, LIMITER_RELEASE_MS, LIMITER_RATIO, LIMITER_THRESHOLD_DB, postGainDb
    )

    override fun isAlive(): Boolean {
        val effect = dp ?: return false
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

    override fun hasControl(): Boolean = runCatching { dp?.hasControl() }.getOrNull() ?: true

    override fun setAttenuation(dB: Float) {
        val effect = dp ?: return
        try {
            // DEVIATION FROM SPEC: CLAUDE.md referenced dp.setOutputGain(channel, dB),
            // which is NOT a real Android API. DynamicsProcessing exposes no global
            // output-gain setter. The input-gain stage is the correct equivalent: it is
            // a flat, frequency-independent dB scaler applied across all channels — giving
            // exactly the clean, no-coloring attenuation the design calls for.
            if (way == QuietWay.POST_GAIN) effect.setLimiterAllChannelsTo(limiterWith(dB))
            else effect.setInputGainAllChannelsTo(dB)
        } catch (e: RuntimeException) {
            Log.e(tag, "setAttenuation failed: ${e.message}")
        }
    }

    override fun release() {
        dp?.run {
            runCatching { setEnabled(false) }
            release()
        }
        dp = null
        Log.i(tag, "DynamicsProcessing released")
    }

    private companion object {
        // Stereo output mix — two channels on the global session.
        const val CHANNEL_COUNT = 2

        const val LIMITER_ATTACK_MS = 1f
        const val LIMITER_RELEASE_MS = 60f
        const val LIMITER_RATIO = 10f
        const val LIMITER_THRESHOLD_DB = -1f
    }
}
