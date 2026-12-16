package com.granularvolume.audio

import android.os.Build
import kotlin.math.ceil

/**
 * 1.8.2: the ways this app can hold the sound below the device's own lowest level.
 *
 * Until 1.8.1 there was one way and one fallback, both tried once, at start. Android 17 reached
 * phones whose makers changed the audio stack, and three different failures came back from the
 * field: the steps went silent, the steps did nothing, and the phone refused the effect. One way
 * cannot answer all three, so the controller now walks a list, and the person can move along it
 * from "Your access" by saying what they hear ([QuietFix]).
 */
enum class QuietWay(val key: String) {
    /** DynamicsProcessing on the output mix, every stage off, gain at the input. The default. */
    STANDARD("standard"),

    /**
     * The same effect with its limiter stage in use. The chain is then never empty, which is the
     * shape that was measured step by step on a Pixel with Android 17 by an open source project
     * (2.5 to 3.5 dB for every 3 dB asked, down to -30). Our own emulator measures it equal to
     * [STANDARD], so it costs nothing where both work.
     */
    LIMITER("limiter"),

    /** The limiter stage again, with the gain at its output and nothing at the input. */
    POST_GAIN("postgain"),

    /** LoudnessEnhancer with a negative target. How it treats one is up to the maker. */
    LOUDNESS("loudness"),

    /**
     * No effect on the whole output: one effect inside each app that announces its sound session,
     * as most music players do. For phones that refuse the output mix altogether.
     */
    PER_APP("per app");

    val isDynamics: Boolean get() = this == STANDARD || this == LIMITER || this == POST_GAIN

    companion object {
        fun of(key: String?): QuietWay? = values().firstOrNull { it.key == key }

        /** What a device starts with before anyone asked for anything else. */
        fun defaultFor(manufacturer: String, sdk: Int): QuietWay =
            if (isPixelWithNewStack(manufacturer, sdk)) LIMITER else STANDARD

        fun deviceDefault(): QuietWay = defaultFor(Build.MANUFACTURER ?: "", Build.VERSION.SDK_INT)

        fun isPixelWithNewStack(manufacturer: String, sdk: Int): Boolean =
            sdk >= 37 && manufacturer.equals("Google", ignoreCase = true)

        /**
         * The order in which a start (or a repair) looks for a way that attaches: the wanted one,
         * then the others that can fail or succeed independently of it. [PER_APP] is last because
         * it always attaches and reaches the least.
         */
        fun attachOrder(wanted: QuietWay): List<QuietWay> =
            (listOf(wanted) + listOf(STANDARD, LIMITER, LOUDNESS, PER_APP)).distinct()
    }
}

/** What the person hears when a quiet step does not do its job. */
enum class QuietSymptom { GOES_SILENT, NOTHING_CHANGES }

/**
 * The remembered answer to "what do you hear", and the rule that picks the next thing to try.
 * Pure on purpose: every path through it is covered by a plain unit test.
 *
 * @property way the way in use, or null for the device default
 * @property lift how many hardware steps above the device's lowest one the quiet zone rests on.
 *   The lowest step of many phones is silence on some earphones: the phone sends a number and the
 *   earphones decide what it sounds like. Attenuating silence gives silence, at every quiet step.
 * @property tried how many answers were given since the last reset
 * @property first the way that was running at the first answer. The list is built around it, so
 *   it stays the same list while the person walks it.
 */
data class QuietFix(
    val way: QuietWay? = null,
    val lift: Int = 0,
    val tried: Int = 0,
    val first: QuietWay? = null
) {

    val isDefault: Boolean get() = way == null && lift == 0

    /**
     * The next thing to try, or null when everything this app can do for [symptom] was tried.
     * @param wireless whether the sound is on Bluetooth right now
     * @param running the way that is really attached, which may differ from [way]
     */
    fun next(symptom: QuietSymptom, wireless: Boolean, running: QuietWay): QuietFix? {
        val origin = first ?: running
        val order = when (symptom) {
            // Silence on Bluetooth is the lowest hardware step far more often than the effect.
            QuietSymptom.GOES_SILENT ->
                if (wireless) lifts(origin) + ways(origin) else ways(origin) + lifts(origin)
            QuietSymptom.NOTHING_CHANGES -> ways(origin) + QuietFix(QuietWay.PER_APP)
        }
        if (tried >= MAX_TRIES) return null
        // The position in the list is where the current pair sits, so the same answer goes on
        // from there. An answer that changes sides ("now it is silent") starts the other list.
        val at = if (tried == 0) 0 else order.indexOfFirst { it.way == way && it.lift == lift } + 1
        return order.getOrNull(at)?.copy(tried = tried + 1, first = origin)
    }

    private companion object {
        const val MAX_LIFT = 2

        /** Both lists together are shorter than this; it only stops someone going round in circles. */
        const val MAX_TRIES = 9

        fun lifts(running: QuietWay): List<QuietFix> = (1..MAX_LIFT).map { QuietFix(running, it) }

        /** Every whole-output way except the one that just failed, most promising first. */
        fun ways(running: QuietWay): List<QuietFix> =
            listOf(QuietWay.LIMITER, QuietWay.POST_GAIN, QuietWay.LOUDNESS, QuietWay.STANDARD)
                .filter { it != running }.map { QuietFix(it, 0) }
    }
}

/**
 * The lowest hardware step that is worth attenuating on a wireless output.
 *
 * Bluetooth volume is a number from 0 to 127. A phone with 15 media steps sends 8 for its lowest
 * one, a phone with 25 sends 5 and a phone with 150 sends 1. Earphones that know 16 levels play
 * the last one as nothing, and some play 5 as nothing too.
 */
object WirelessFloor {
    /** The finest scale whose lowest step is left alone: 25 steps is common and usually heard. */
    private const val STEPS = 25.0

    /** Pixel phones with Android 17 were reported silent at 25, so they get the 15 step floor. */
    private const val STEPS_PIXEL = 16.0

    fun liftFor(maxIndex: Int, lowest: Int, pixelNewStack: Boolean): Int {
        val floor = ceil(maxIndex / (if (pixelNewStack) STEPS_PIXEL else STEPS)).toInt()
        return (floor - lowest).coerceAtLeast(0)
    }

    /** How many hardware steps one [QuietFix.lift] is worth, so it is heard on a fine scale too. */
    fun unit(maxIndex: Int): Int = ceil(maxIndex / STEPS).toInt().coerceAtLeast(1)
}
