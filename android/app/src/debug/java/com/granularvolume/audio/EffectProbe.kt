package com.granularvolume.audio

import android.content.Context
import java.io.File

/**
 * Test builds only: makes the next attach attempts fail the way a refusing phone does, so the
 * harness can prove the recovery. The file `files/refuse_effects` holds way keys, one per line.
 * The release build has a twin that always answers false.
 */
object EffectProbe {
    fun refuses(context: Context, way: QuietWay): Boolean = runCatching {
        File(context.filesDir, "refuse_effects").takeIf { it.exists() }
            ?.readLines()?.any { it.trim() == way.key } == true
    }.getOrDefault(false)

    /** Lets the harness play a Pixel with Android 17, or a 150 step phone on Bluetooth. */
    fun pretend(context: Context, what: String): String? = runCatching {
        File(context.filesDir, "pretend").takeIf { it.exists() }
            ?.readLines()?.firstOrNull { it.startsWith("$what=") }?.substringAfter('=')?.trim()
    }.getOrNull()
}
