package com.granularvolume.audio

import android.util.Log

/**
 * 1.8.2: the quiet steps inside each app that announces its sound session ([AnnouncedSessions]).
 *
 * The last way on purpose. It reaches music players, not ringtones, alarms or apps that keep
 * their session to themselves, and "Your access" says so while it is in use. It exists for phones
 * that refuse every effect on the output mix, where the alternative is no quiet steps at all.
 */
class PerAppStrategy : AudioEffectStrategy {

    private val tag = "GranularVolume:PerApp"
    override val way = QuietWay.PER_APP
    private val effects = HashMap<Int, AudioEffectStrategy>()
    private var level = 0f
    private var released = false

    override var onControlChanged: ((granted: Boolean) -> Unit)? = null

    override fun initialize(): Boolean {
        AnnouncedSessions.listener = { session, opened -> if (opened) attach(session) else detach(session) }
        AnnouncedSessions.current().forEach(::attach)
        Log.i(tag, "Per-app mode, ${effects.size} session(s)")
        return true
    }

    @Synchronized
    private fun attach(session: Int) {
        if (released || effects.containsKey(session)) return
        val effect = sequenceOf(
            DynamicsProcessingStrategy(QuietWay.LIMITER, session),
            LoudnessEnhancerStrategy(session)
        ).firstOrNull { it.initialize() }
        if (effect == null) {
            Log.w(tag, "session $session refused the effect")
            return
        }
        effect.setAttenuation(level)
        effects[session] = effect
        Log.i(tag, "session $session attached at ${level}dB")
    }

    @Synchronized
    private fun detach(session: Int) {
        effects.remove(session)?.release()
    }

    /** Whether any app is being held right now. */
    @Synchronized
    override fun isAlive(): Boolean = effects.values.all { it.isAlive() }

    override fun hasControl(): Boolean = true

    @Synchronized
    override fun setAttenuation(dB: Float) {
        level = dB
        effects.values.forEach { it.setAttenuation(dB) }
    }

    @Synchronized
    override fun release() {
        released = true
        AnnouncedSessions.listener = null
        effects.values.forEach { it.release() }
        effects.clear()
    }
}
