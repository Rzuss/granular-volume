package com.granularvolume.util

import android.content.Context
import com.granularvolume.audio.QuietWay

/**
 * 1.8.3: whether, as far as the app itself can tell, the quiet steps are doing their job on this
 * phone. The review card is offered only when they are.
 *
 * Why this exists (2026-12-19): the card was offered on the third return to the app, the fourth
 * tile start or the third day of dial use, and none of those looked at whether anything worked.
 * What was counted as "use" is also what a person does while trying to make the app work, so
 * someone the quiet steps did nothing for could be shown the card in the middle of that.
 *
 * Only facts the app measures decide this: how the effect is attached, whether another app holds
 * it, whether the person reported a fault, whether a quiet step was ever left alone. Nobody is
 * asked what they think first; Google's rules for the card forbid that, and rightly.
 */
object QuietHealth {

    /** A reported fault keeps the card away this long, fixed or not: the person was in trouble. */
    const val SYMPTOM_QUIET_MS = 30L * 24 * 60 * 60 * 1000

    /**
     * The rule, free of Android so that every branch has a plain test.
     *
     * @param live how the running control is attached; [ControlLive.Effect.UNKNOWN] when none runs
     * @param taken another app holds the effect
     * @param lastWay the way the control last reported ("" none, null never reported)
     * @param quietTouched the person has picked a step below the line on this install
     * @param heldDays days on which a quiet step was left alone for a while
     * @param symptomMs when a fault was last reported, 0 for never
     */
    fun fair(
        live: ControlLive.Effect,
        taken: Boolean,
        lastWay: String?,
        quietTouched: Boolean,
        heldDays: Int,
        symptomMs: Long,
        nowMs: Long
    ): Boolean {
        if (taken) return false
        val attached = when (live) {
            ControlLive.Effect.PREFERRED -> true
            ControlLive.Effect.UNKNOWN -> lastWay == null || QuietWay.of(lastWay)?.isDynamics == true
            else -> false   // a fallback effect, single apps only, or nothing at all
        }
        if (!attached) return false
        if (symptomMs > 0 && nowMs - symptomMs < SYMPTOM_QUIET_MS) return false
        // Someone who only uses the normal range never depends on the effect, and is fair to ask.
        if (quietTouched && heldDays < 1) return false
        return true
    }

    fun fairToAsk(context: Context): Boolean = fair(
        live = ControlLive.effect,
        taken = ControlLive.effectTaken,
        lastWay = Prefs.lastEffectWay(context),
        quietTouched = Prefs.wasQuietTouched(context),
        heldDays = Prefs.quietHeldDayCount(context),
        symptomMs = Prefs.quietSymptomMs(context),
        nowMs = System.currentTimeMillis()
    )
}
