package com.granularvolume.util

import com.granularvolume.audio.QuietFix
import com.granularvolume.audio.QuietWay
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Type-safe SharedPreferences wrapper.
 * All keys are constants — no magic strings outside this class.
 */
object Prefs {

    private const val FILE_NAME = "gv_prefs"

    private const val KEY_ATTENUATION_DB   = "attenuation_db"
    private const val KEY_LEVEL_IN_QUIET_ZONE = "level_in_quiet_zone"
    private const val KEY_OVERLAY_X        = "overlay_x"
    private const val KEY_OVERLAY_Y        = "overlay_y"
    private const val KEY_OVERLAY_LANDSCAPE = "overlay_saved_landscape"
    private const val KEY_SERVICE_WAS_RUNNING = "service_was_running"
    private const val KEY_COLLAPSED        = "overlay_collapsed"
    private const val KEY_BLADE_Y          = "blade_y"
    private const val KEY_BLADE_RIGHT      = "blade_right"
    private const val KEY_BLADE_TIP_SHOWN  = "blade_tip_shown"
    private const val KEY_TOUR_SHOWN_VERSION = "tour_shown_version"
    private const val KEY_QS_TILE_OFFERED  = "qs_tile_offered"
    private const val KEY_LAUNCH_COUNT     = "launch_count"
    private const val KEY_TILE_ACTIVATIONS = "tile_activations"
    private const val KEY_REVIEW_REQUESTED = "review_flow_requested"
    private const val KEY_REVIEW_ASK_COUNT = "review_ask_count"
    private const val KEY_REVIEW_LAST_ASK_MS = "review_last_ask_ms"
    private const val KEY_REVIEW_PURCHASE_PENDING = "review_purchase_pending"
    private const val KEY_USE_DAY_COUNT    = "use_day_count"
    private const val KEY_USE_LAST_DAY     = "use_last_day"
    // 1.8.3: the review card goes to people the quiet steps work for
    private const val KEY_LAUNCH_DAY_COUNT = "launch_day_count"
    private const val KEY_LAUNCH_LAST_DAY  = "launch_last_day"
    private const val KEY_TILE_DAY_COUNT   = "tile_day_count"
    private const val KEY_TILE_LAST_DAY    = "tile_last_day"
    private const val KEY_QUIET_TOUCHED    = "quiet_touched"
    private const val KEY_QUIET_HELD_DAYS  = "quiet_held_days"
    private const val KEY_QUIET_HELD_LAST_DAY = "quiet_held_last_day"
    private const val KEY_QUIET_SYMPTOM_MS = "quiet_symptom_ms"
    private const val KEY_LAST_EFFECT_WAY  = "last_effect_way"
    private const val KEY_QUIET_CHECK      = "quiet_check"
    private const val KEY_LINE_TOOLTIP_SHOWN = "line_tooltip_shown"
    private const val KEY_TERMS_ACCEPTED_VERSION = "terms_accepted_version"

    // ── Pro / full-range gate (1.5.0) ───────────────────────────────
    private const val KEY_GRANDFATHERED_PRO      = "grandfathered_pro"
    private const val KEY_GRANDFATHER_EVALUATED  = "grandfather_evaluated"
    private const val KEY_TIPJAR_CARD_SHOWN      = "tipjar_card_shown"
    private const val KEY_UNLOCK_ACKNOWLEDGED    = "unlock_acknowledged"
    private const val KEY_TRIAL_CARD_DAY         = "trial_card_shown_for_day"
    private const val KEY_LAST_DAY_NUDGE_SHOWN   = "last_day_nudge_shown"
    private const val KEY_MIDWEEK_NUDGE_SHOWN    = "midweek_nudge_shown"
    // 1.6.2: the two one-time notices of the free week (see TrialNotices)
    private const val KEY_LAST_DAY_NOTICE_POSTED = "last_day_notice_posted"
    private const val KEY_ENDED_NOTICE_POSTED    = "ended_notice_posted"
    // 1.8.0
    private const val KEY_HELD_REMINDER_DONE     = "held_reminder_done"
    // 1.7.0
    private const val KEY_SESSION_OPEN           = "session_open"
    private const val KEY_SESSION_OPEN_BOOT      = "session_open_boot_count"
    private const val KEY_SESSION_CARRY_UNTIL    = "session_carry_until"
    private const val KEY_NO_EFFECT_TOLD         = "no_effect_told"
    private const val KEY_QUIET_WAY            = "quiet_way"
    private const val KEY_QUIET_WAY_FIRST      = "quiet_way_first"
    private const val KEY_QUIET_LIFT           = "quiet_lift"
    private const val KEY_QUIET_TRIED          = "quiet_tried"
    private const val KEY_QUIET_LIFT_WIRELESS  = "quiet_lift_wireless"
    private const val KEY_QUIET_FIX_DEVICE     = "quiet_fix_device"
    private const val KEY_SUPPORT_CARD_DONE      = "support_card_done"
    private const val KEY_UPDATE_CHECKED_AT      = "update_checked_at"
    private const val KEY_UPDATE_AVAILABLE_FOR   = "update_available_for_vc"
    private const val KEY_GRACE_UNTIL            = "grace_until"

    /** How long the receiver's "carry this session" note stays valid (1.7.0). */
    private const val SESSION_CARRY_WINDOW_MS = 60_000L

    /** Current attenuation in dB (0.0 = none, -30.0 = near-silent) */
    const val ATTENUATION_DEFAULT = 0f
    const val ATTENUATION_MIN     = -30f
    const val ATTENUATION_MAX     = 0f

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun getAttenuation(context: Context): Float =
        prefs(context).getFloat(KEY_ATTENUATION_DB, ATTENUATION_DEFAULT)

    fun setAttenuation(context: Context, dB: Float) {
        prefs(context).edit { putFloat(KEY_ATTENUATION_DB, dB.coerceIn(ATTENUATION_MIN, ATTENUATION_MAX)) }
    }

    /**
     * Which zone the stored level belongs to (1.7.1). The level alone cannot say: a negative
     * value is either a quiet step or the small correction an upper rung carries. Absent on
     * an install that has not changed zone since updating; the caller then infers it.
     */
    fun hasLevelZone(context: Context): Boolean = prefs(context).contains(KEY_LEVEL_IN_QUIET_ZONE)

    fun isLevelInQuietZone(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LEVEL_IN_QUIET_ZONE, false)

    fun setLevelInQuietZone(context: Context, quiet: Boolean) {
        prefs(context).edit { putBoolean(KEY_LEVEL_IN_QUIET_ZONE, quiet) }
    }

    fun getOverlayX(context: Context, default: Int): Int =
        prefs(context).getInt(KEY_OVERLAY_X, default)

    fun getOverlayY(context: Context, default: Int): Int =
        prefs(context).getInt(KEY_OVERLAY_Y, default)

    fun setOverlayPosition(context: Context, x: Int, y: Int, landscape: Boolean = false) {
        prefs(context).edit {
            putInt(KEY_OVERLAY_X, x)
            putInt(KEY_OVERLAY_Y, y)
            putBoolean(KEY_OVERLAY_LANDSCAPE, landscape)
        }
    }

    /**
     * 1.7.0: which way up the screen was when the dial's position was last chosen. Absent on
     * every earlier install, which reads as portrait: where nearly every dial was placed.
     */
    fun wasOverlaySavedInLandscape(context: Context): Boolean =
        prefs(context).getBoolean(KEY_OVERLAY_LANDSCAPE, false)

    fun setServiceWasRunning(context: Context, running: Boolean) {
        prefs(context).edit { putBoolean(KEY_SERVICE_WAS_RUNNING, running) }
    }

    fun wasServiceRunning(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SERVICE_WAS_RUNNING, false)

    fun isCollapsed(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COLLAPSED, false)

    fun setCollapsed(context: Context, collapsed: Boolean) {
        prefs(context).edit { putBoolean(KEY_COLLAPSED, collapsed) }
    }

    // 1.5.1 Quiet Blade. The dial's own (x, y) above is deliberately NOT overwritten while
    // collapsed: it is the "home" the blade returns to, exactly as the user left it. The blade
    // keeps its own vertical position and the edge it hugs.
    fun getBladeY(context: Context, default: Int): Int =
        prefs(context).getInt(KEY_BLADE_Y, default)

    /** True = right edge, false = left edge. */
    fun isBladeOnRight(context: Context, default: Boolean): Boolean =
        prefs(context).getBoolean(KEY_BLADE_RIGHT, default)

    fun setBladePlacement(context: Context, y: Int, onRight: Boolean) {
        prefs(context).edit {
            putInt(KEY_BLADE_Y, y)
            putBoolean(KEY_BLADE_RIGHT, onRight)
        }
    }

    /**
     * 1.5.1: the versionCode whose feature tour has been shown. The tour runs once per
     * install AND once per update (the owner's call: every installer and updater sees it),
     * so the gate is a version number, not a boolean.
     */
    fun getTourShownVersion(context: Context): Int =
        prefs(context).getInt(KEY_TOUR_SHOWN_VERSION, 0)

    fun setTourShownVersion(context: Context, versionCode: Int) {
        prefs(context).edit { putInt(KEY_TOUR_SHOWN_VERSION, versionCode) }
    }

    fun wasBladeTipShown(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLADE_TIP_SHOWN, false)

    fun setBladeTipShown(context: Context) {
        prefs(context).edit { putBoolean(KEY_BLADE_TIP_SHOWN, true) }
    }

    fun wasQsTileOffered(context: Context): Boolean =
        prefs(context).getBoolean(KEY_QS_TILE_OFFERED, false)

    fun setQsTileOffered(context: Context, offered: Boolean) {
        prefs(context).edit { putBoolean(KEY_QS_TILE_OFFERED, offered) }
    }

    /** Counts MainActivity opens where the app was already fully set up (a "return visit"). */
    fun incrementAndGetLaunchCount(context: Context): Int {
        val next = prefs(context).getInt(KEY_LAUNCH_COUNT, 0) + 1
        prefs(context).edit { putInt(KEY_LAUNCH_COUNT, next) }
        return next
    }

    /**
     * Counts Quick Settings tile "turn on" taps. This is the real usage signal for
     * tile-driven users who rarely reopen [com.granularvolume.MainActivity], and is
     * used to decide when to (once ever) offer the in-app review prompt.
     */
    fun incrementAndGetTileActivations(context: Context): Int {
        val next = prefs(context).getInt(KEY_TILE_ACTIVATIONS, 0) + 1
        prefs(context).edit { putInt(KEY_TILE_ACTIVATIONS, next) }
        return next
    }

    fun wasReviewFlowRequested(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REVIEW_REQUESTED, false)

    fun setReviewFlowRequested(context: Context, requested: Boolean) {
        prefs(context).edit { putBoolean(KEY_REVIEW_REQUESTED, requested) }
    }

    /**
     * 1.7.6: how many times the in-app review flow has been started on this install, and when
     * the last one was. An install that asked before 1.7.6 only has [KEY_REVIEW_REQUESTED]; it
     * is counted as one ask made now, the cautious reading of an unknown date.
     */
    fun reviewAskCount(context: Context): Int {
        val p = prefs(context)
        val n = p.getInt(KEY_REVIEW_ASK_COUNT, 0)
        if (n == 0 && p.getBoolean(KEY_REVIEW_REQUESTED, false)) {
            p.edit {
                putInt(KEY_REVIEW_ASK_COUNT, 1)
                putLong(KEY_REVIEW_LAST_ASK_MS, System.currentTimeMillis())
            }
            return 1
        }
        return n
    }

    fun reviewLastAskMs(context: Context): Long =
        prefs(context).getLong(KEY_REVIEW_LAST_ASK_MS, 0L)

    fun recordReviewAsk(context: Context) {
        val n = reviewAskCount(context) + 1
        prefs(context).edit {
            putInt(KEY_REVIEW_ASK_COUNT, n)
            putLong(KEY_REVIEW_LAST_ASK_MS, System.currentTimeMillis())
            putBoolean(KEY_REVIEW_REQUESTED, true)
            // Any ask that actually runs settles the one owed for a purchase.
            putBoolean(KEY_REVIEW_PURCHASE_PENDING, false)
        }
    }

    /**
     * 1.7.8: a purchase has completed and its review ask has not run yet. Set at the purchase,
     * cleared by [recordReviewAsk]. Until 1.7.8 a purchase that came within 14 days of a trial
     * ask was simply skipped and nothing remembered it, so the people most pleased with the app
     * were the ones least often asked.
     */
    fun isReviewPurchasePending(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REVIEW_PURCHASE_PENDING, false)

    fun setReviewPurchasePending(context: Context) {
        prefs(context).edit { putBoolean(KEY_REVIEW_PURCHASE_PENDING, true) }
    }

    /**
     * 1.7.6: distinct calendar days on which the person changed the level on the dial. The
     * dial-only path of the review prompt waits for a few such days, so it asks someone who
     * has actually lived with the app rather than someone who just installed it.
     */
    fun recordUseDay(context: Context, epochDay: Long) {
        val p = prefs(context)
        if (p.getLong(KEY_USE_LAST_DAY, -1L) == epochDay) return
        p.edit {
            putLong(KEY_USE_LAST_DAY, epochDay)
            putInt(KEY_USE_DAY_COUNT, p.getInt(KEY_USE_DAY_COUNT, 0) + 1)
        }
    }

    fun useDayCount(context: Context): Int = prefs(context).getInt(KEY_USE_DAY_COUNT, 0)

    // ── 1.8.3: the review card is offered to people the quiet steps work for ────────

    private fun recordDay(context: Context, countKey: String, lastKey: String, epochDay: Long): Int {
        val p = prefs(context)
        val n = p.getInt(countKey, 0)
        if (p.getLong(lastKey, -1L) == epochDay) return n
        p.edit {
            putLong(lastKey, epochDay)
            putInt(countKey, n + 1)
        }
        return n + 1
    }

    /**
     * Distinct calendar days with a return visit to the app. Three visits in one afternoon are
     * what someone does while trying to make the app work; three days are what someone does who
     * uses it. [KEY_LAUNCH_COUNT] is left exactly as it was: it is also a prior-use trace for
     * [hasAnyPriorUse], and nothing that decides access may change with this.
     */
    fun recordLaunchDay(context: Context, epochDay: Long): Int =
        recordDay(context, KEY_LAUNCH_DAY_COUNT, KEY_LAUNCH_LAST_DAY, epochDay)

    /** The same for starts from the Quick Settings tile; [KEY_TILE_ACTIVATIONS] is untouched. */
    fun recordTileDay(context: Context, epochDay: Long): Int =
        recordDay(context, KEY_TILE_DAY_COUNT, KEY_TILE_LAST_DAY, epochDay)

    /** The person picked a step below the line at least once on this install. */
    fun wasQuietTouched(context: Context): Boolean = prefs(context).getBoolean(KEY_QUIET_TOUCHED, false)

    fun setQuietTouched(context: Context) {
        if (!wasQuietTouched(context)) prefs(context).edit { putBoolean(KEY_QUIET_TOUCHED, true) }
    }

    /**
     * Days on which a quiet step was left alone for a while with the control running. Someone
     * whose steps go silent moves off them at once; someone they work for stays.
     */
    fun recordQuietHeldDay(context: Context, epochDay: Long): Int =
        recordDay(context, KEY_QUIET_HELD_DAYS, KEY_QUIET_HELD_LAST_DAY, epochDay)

    fun quietHeldDayCount(context: Context): Int = prefs(context).getInt(KEY_QUIET_HELD_DAYS, 0)

    /** When the person last said the quiet steps do not sound right (0: never). */
    fun quietSymptomMs(context: Context): Long = prefs(context).getLong(KEY_QUIET_SYMPTOM_MS, 0L)

    fun setQuietSymptomNow(context: Context) {
        prefs(context).edit { putLong(KEY_QUIET_SYMPTOM_MS, System.currentTimeMillis()) }
    }

    /**
     * The way the quiet steps were attached when the control last said so ("" : none attached,
     * null: never said). The launcher can reach the review decision before any control runs.
     */
    fun lastEffectWay(context: Context): String? = prefs(context).getString(KEY_LAST_EFFECT_WAY, null)

    fun setLastEffectWay(context: Context, key: String) {
        if (lastEffectWay(context) != key) prefs(context).edit { putString(KEY_LAST_EFFECT_WAY, key) }
    }

    /**
     * 1.8.3: the one-time "is it quieter now?" check. Decided once, the first time a control
     * starts under 1.8.3 or later: only an install that began there is asked. Someone who
     * updated has been using the app; the question would be a stranger in their evening.
     */
    const val QUIET_CHECK_NEVER = 0
    const val QUIET_CHECK_DUE = 1
    const val QUIET_CHECK_ASKED = 2

    fun quietCheck(context: Context): Int = prefs(context).getInt(KEY_QUIET_CHECK, -1)

    fun decideQuietCheck(context: Context, freshInstall: Boolean) {
        if (prefs(context).contains(KEY_QUIET_CHECK)) return
        prefs(context).edit { putInt(KEY_QUIET_CHECK, if (freshInstall) QUIET_CHECK_DUE else QUIET_CHECK_NEVER) }
    }

    fun setQuietCheckAsked(context: Context) {
        prefs(context).edit { putInt(KEY_QUIET_CHECK, QUIET_CHECK_ASKED) }
    }

    /** One-time "drag below the line" tooltip on the first overlay display (full-range spec). */
    fun wasLineTooltipShown(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LINE_TOOLTIP_SHOWN, false)

    fun setLineTooltipShown(context: Context) {
        prefs(context).edit { putBoolean(KEY_LINE_TOOLTIP_SHOWN, true) }
    }

    /**
     * Version number of the Terms the user actively accepted via the consent gate (clickwrap).
     * 0 = never accepted. Versioned (not boolean) so a future material Terms change can
     * re-prompt — locked design, see the Pro plan's A2b item.
     */
    fun getTermsAcceptedVersion(context: Context): Int =
        prefs(context).getInt(KEY_TERMS_ACCEPTED_VERSION, 0)

    fun setTermsAcceptedVersion(context: Context, version: Int) {
        prefs(context).edit { putInt(KEY_TERMS_ACCEPTED_VERSION, version) }
    }

    // ── Pro / full-range gate (1.5.0) ───────────────────────────────

    /**
     * True iff any trace of pre-gate use exists. Several independent keys are
     * checked because no single one covers every user: tile-driven users never
     * increment the launch count, dial-only users may never touch the tile, and
     * a user who granted overlay but never moved the dial still placed it once.
     * Consulted exactly once, by ProAccess.evaluateGrandfather.
     */
    fun hasAnyPriorUse(context: Context): Boolean {
        val p = prefs(context)
        return p.getInt(KEY_LAUNCH_COUNT, 0) > 0 ||
            p.getInt(KEY_TILE_ACTIVATIONS, 0) > 0 ||
            p.getFloat(KEY_ATTENUATION_DB, ATTENUATION_DEFAULT) != ATTENUATION_DEFAULT ||
            p.contains(KEY_OVERLAY_X) || p.contains(KEY_OVERLAY_Y) ||
            p.getInt(KEY_TERMS_ACCEPTED_VERSION, 0) > 0 ||
            // Every key below is written by ordinary 1.4.x use and by nothing else. Presence
            // is the proof, not the value: service_was_running is false after a user stop,
            // and that user still used the app. Added 2026-09-09 after an audit found a
            // tile-driven user who never returned to MainActivity, never moved the dial and
            // predates the consent gate would fail every check above and be locked on day
            // one with no trial. Note attenuation_db is written as 0.0 on every service
            // start, and 0.0 == ATTENUATION_DEFAULT, so that clause alone never covered them.
            p.contains(KEY_SERVICE_WAS_RUNNING) ||
            p.contains(KEY_QS_TILE_OFFERED) ||
            p.contains(KEY_LINE_TOOLTIP_SHOWN) ||
            p.contains(KEY_REVIEW_REQUESTED) ||
            p.contains(KEY_COLLAPSED)
    }

    /** Sticky grandfather verdict. Written once; never flips back to false. */
    fun isGrandfathered(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GRANDFATHERED_PRO, false)

    fun setGrandfathered(context: Context, grandfathered: Boolean) {
        prefs(context).edit { putBoolean(KEY_GRANDFATHERED_PRO, grandfathered) }
    }

    fun wasGrandfatherEvaluated(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GRANDFATHER_EVALUATED, false)

    fun setGrandfatherEvaluated(context: Context) {
        prefs(context).edit { putBoolean(KEY_GRANDFATHER_EVALUATED, true) }
    }

    /**
     * The one 24-hours-left warning. A boolean, not a day key: a trial has exactly one
     * final day per install, and the flag lives in gv_prefs on purpose, OUTSIDE the
     * backup, so it can never travel to a device it does not describe.
     */
    fun wasLastDayNudgeShown(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LAST_DAY_NUDGE_SHOWN, false)

    fun setLastDayNudgeShown(context: Context) {
        prefs(context).edit { putBoolean(KEY_LAST_DAY_NUDGE_SHOWN, true) }
    }

    /**
     * 1.7.5: the "Your access" sheet was opened once in the middle of the free week (day 5),
     * so the price is seen before the last day. Once per install, outside the backup like the
     * last-day flag.
     */
    fun wasMidweekNudgeShown(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MIDWEEK_NUDGE_SHOWN, false)

    fun setMidweekNudgeShown(context: Context) {
        prefs(context).edit { putBoolean(KEY_MIDWEEK_NUDGE_SHOWN, true) }
    }

    /** 1.6.2: the last-day notice went to the shade (once per install, never re-armed). */
    fun wasLastDayNoticePosted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LAST_DAY_NOTICE_POSTED, false)

    fun setLastDayNoticePosted(context: Context) {
        prefs(context).edit { putBoolean(KEY_LAST_DAY_NOTICE_POSTED, true) }
    }

    /** 1.6.2: the ended notice was posted, or made redundant by the locked sheet (once per install). */
    fun wasEndedNoticePosted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENDED_NOTICE_POSTED, false)

    fun wasHeldReminderDone(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HELD_REMINDER_DONE, false)

    fun setHeldReminderDone(context: Context) {
        prefs(context).edit { putBoolean(KEY_HELD_REMINDER_DONE, true) }
    }

    fun setEndedNoticePosted(context: Context) {
        prefs(context).edit { putBoolean(KEY_ENDED_NOTICE_POSTED, true) }
    }

    // ── 1.7.0: the session across our own update ────────────────────────────

    /**
     * Whether the running session's audio gate is open, written by the service whenever it
     * decides or changes it. Read by exactly one caller: the update receiver, to bring a
     * control back as it was. The boot count is stored beside it, so a note left before a
     * restart of the DEVICE can never be read as a session that is still alive.
     */
    fun setSessionOpen(context: Context, open: Boolean) {
        prefs(context).edit {
            putBoolean(KEY_SESSION_OPEN, open)
            putInt(KEY_SESSION_OPEN_BOOT, bootCount(context))
        }
    }

    fun wasSessionOpenThisBoot(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_SESSION_OPEN, false) &&
            p.getInt(KEY_SESSION_OPEN_BOOT, -1) == bootCount(context)
    }

    /** -2 when the system will not say, which never equals a stored count (-1 or a real one). */
    private fun bootCount(context: Context): Int = try {
        android.provider.Settings.Global.getInt(
            context.contentResolver, android.provider.Settings.Global.BOOT_COUNT
        )
    } catch (_: Exception) {
        -2
    }

    /**
     * Left by the update receiver just before it restarts a control whose free week is over
     * but whose session was open: "open this one session as it was". Valid for a minute and
     * consumed by the first service start, so it can never open a later, unrelated start.
     */
    fun setSessionCarry(context: Context, carry: Boolean) {
        prefs(context).edit {
            putLong(KEY_SESSION_CARRY_UNTIL, if (carry) System.currentTimeMillis() + SESSION_CARRY_WINDOW_MS else 0L)
        }
    }

    fun consumeSessionCarry(context: Context): Boolean {
        val until = prefs(context).getLong(KEY_SESSION_CARRY_UNTIL, 0L)
        if (until == 0L) return false
        prefs(context).edit { putLong(KEY_SESSION_CARRY_UNTIL, 0L) }
        val now = System.currentTimeMillis()
        // Inside the window, and not a clock that jumped far back to stretch it.
        return now <= until && until - now <= SESSION_CARRY_WINDOW_MS
    }

    /**
     * 1.7.0: until when a late first open keeps everything open (see Entitlement.trialStart).
     * Here, in the settings file, and not in the backed-up entitlement file, whose contents
     * the Privacy Policy lists exactly. 0 = no allowance.
     */
    fun getGraceUntil(context: Context): Long =
        prefs(context).getLong(KEY_GRACE_UNTIL, 0L)

    fun setGraceUntil(context: Context, untilMs: Long) {
        prefs(context).edit { putLong(KEY_GRACE_UNTIL, untilMs) }
    }

    /** 1.7.0: the one-time "this device did not attach the quiet steps" message was shown. */
    fun wasNoEffectTold(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NO_EFFECT_TOLD, false)

    fun setNoEffectTold(context: Context) {
        prefs(context).edit { putBoolean(KEY_NO_EFFECT_TOLD, true) }
    }

    /**
     * 1.8.2: what the person told us about the quiet steps on this phone, see [QuietFix].
     *
     * Preferences travel to a new phone with Android's backup, and this one must not: it
     * describes the old phone's hardware. It is stored with the model and ignored on another.
     */
    fun quietFix(context: Context): QuietFix {
        val p = prefs(context)
        if (p.getString(KEY_QUIET_FIX_DEVICE, null) != android.os.Build.MODEL) return QuietFix()
        return QuietFix(
            way = QuietWay.of(p.getString(KEY_QUIET_WAY, null)),
            lift = p.getInt(KEY_QUIET_LIFT, 0),
            tried = p.getInt(KEY_QUIET_TRIED, 0),
            first = QuietWay.of(p.getString(KEY_QUIET_WAY_FIRST, null))
        )
    }

    /** Whether the lift of [quietFix] was asked for on Bluetooth: it applies only where it was. */
    fun isQuietLiftWireless(context: Context): Boolean =
        prefs(context).getBoolean(KEY_QUIET_LIFT_WIRELESS, false)

    fun setQuietFix(context: Context, fix: QuietFix, wireless: Boolean) {
        prefs(context).edit {
            putString(KEY_QUIET_FIX_DEVICE, android.os.Build.MODEL)
            putString(KEY_QUIET_WAY, fix.way?.key)
            putString(KEY_QUIET_WAY_FIRST, fix.first?.key)
            putInt(KEY_QUIET_LIFT, fix.lift)
            putInt(KEY_QUIET_TRIED, fix.tried)
            putBoolean(KEY_QUIET_LIFT_WIRELESS, wireless)
        }
    }

    /**
     * 1.7.0: the support card in "Your access" (free-for-good users) was answered: dismissed,
     * or followed to Google Play. Either way it never comes back.
     */
    fun wasSupportCardDone(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SUPPORT_CARD_DONE, false)

    fun setSupportCardDone(context: Context) {
        prefs(context).edit { putBoolean(KEY_SUPPORT_CARD_DONE, true) }
    }

    // ── 1.7.0: "a newer version is ready" ───────────────────────────────────

    fun getUpdateCheckedAt(context: Context): Long =
        prefs(context).getLong(KEY_UPDATE_CHECKED_AT, 0L)

    fun setUpdateCheckedAt(context: Context, atMs: Long) {
        prefs(context).edit { putLong(KEY_UPDATE_CHECKED_AT, atMs) }
    }

    /** The versionCode Play offered at the last check, or 0 when it offered none. */
    fun getUpdateAvailableVersion(context: Context): Int =
        prefs(context).getInt(KEY_UPDATE_AVAILABLE_FOR, 0)

    fun setUpdateAvailableVersion(context: Context, versionCode: Int) {
        prefs(context).edit { putInt(KEY_UPDATE_AVAILABLE_FOR, versionCode) }
    }

    /** One-time grandfather tip-jar card in MainActivity: shown once, never again. */
    fun wasTipjarCardShown(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TIPJAR_CARD_SHOWN, false)

    fun setTipjarCardShown(context: Context) {
        prefs(context).edit { putBoolean(KEY_TIPJAR_CARD_SHOWN, true) }
    }

    /**
     * Which "days left" value the trial card was last shown for, so the countdown appears
     * once a day rather than on every launch. Deliberately keyed on the number and not on a
     * date: the number is what the card says, so it is exactly what must not repeat. -1 means
     * never shown.
     *
     * Lives here, in the settings file, and is therefore NOT part of the backup set. A
     * restored device re-showing one countdown card is the right side of that trade.
     */
    fun getTrialCardShownForDay(context: Context): Int =
        prefs(context).getInt(KEY_TRIAL_CARD_DAY, -1)

    fun setTrialCardShownForDay(context: Context, daysLeft: Int) {
        prefs(context).edit { putInt(KEY_TRIAL_CARD_DAY, daysLeft) }
    }

    /**
     * One-time purchase confirmation. A buyer can return from the store by several paths,
     * and only one of them keeps the paywall alive to say thank you. This makes the
     * acknowledgement independent of the path taken.
     */
    fun wasUnlockAcknowledged(context: Context): Boolean =
        prefs(context).getBoolean(KEY_UNLOCK_ACKNOWLEDGED, false)

    fun setUnlockAcknowledged(context: Context) {
        prefs(context).edit { putBoolean(KEY_UNLOCK_ACKNOWLEDGED, true) }
    }
}
