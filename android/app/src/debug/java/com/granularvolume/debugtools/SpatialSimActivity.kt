package com.granularvolume.debugtools

import android.app.Activity
import android.os.Bundle
import com.granularvolume.util.ControlLive

/**
 * Debug builds only: says "spatial audio may have changed", exactly as Android's own listener
 * does, so the harness can read what the control does about it. The emulator has no spatializer,
 * and the state itself comes from the `pretend` file (see EffectProbe).
 */
class SpatialSimActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ControlLive.onSpatialChange?.invoke()
        finish()
    }
}
