package com.granularvolume.audio

import android.content.Context

/** The release twin of the test hook: nothing is ever refused or pretended here. */
object EffectProbe {
    @Suppress("UNUSED_PARAMETER")
    fun refuses(context: Context, way: QuietWay): Boolean = false

    @Suppress("UNUSED_PARAMETER")
    fun pretend(context: Context, what: String): String? = null
}
