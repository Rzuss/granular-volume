package com.granularvolume.audio

/**
 * Abstraction over different AudioEffect implementations.
 * Allows runtime strategy selection based on device capability.
 */
interface AudioEffectStrategy {
    /** 1.8.2: which of the ways this is. */
    val way: QuietWay

    /** @return true if the effect was successfully initialized */
    fun initialize(): Boolean

    /**
     * Sets the attenuation level.
     * @param dB value in decibels, range [ATTENUATION_MIN, 0.0]
     *            0.0 = no attenuation (pass-through)
     *            -30.0 = near-silent
     */
    fun setAttenuation(dB: Float)

    /**
     * 1.8.0: whether this app's effect instance is the one setting the sound. Android gives the
     * control of an effect on a session to its newest owner of the highest priority, so another
     * app opening the same effect on the output mix at the same or a higher priority takes it (read
     * on GV_API36, 2026-10-31: priority 0 takes it from us, -1 does not), and our writes do nothing.
     */
    fun hasControl(): Boolean

    /** 1.8.0: told when [hasControl] changes. Called on the main thread by the audio framework. */
    var onControlChanged: ((granted: Boolean) -> Unit)?

    /**
     * 1.8.2: false when the effect behind this instance is gone (the system's audio service
     * restarted, or the maker's stack switched it off), so every write would go nowhere. A
     * device that does not answer the question counts as alive: nothing is rebuilt on a guess.
     */
    fun isAlive(): Boolean = true

    /**
     * 1.8.3: how many channels the effect itself says it works on, for the support message.
     * Android builds the effect for the output's real channel count whatever was asked for, so
     * this is a reading, not a setting. Null where the effect has no such number.
     */
    fun channelCount(): Int? = null

    /** Release all audio resources. Must be called on Service destroy. */
    fun release()

    companion object {
        const val GLOBAL_SESSION_ID = 0
        const val EFFECT_PRIORITY   = 0
    }
}
