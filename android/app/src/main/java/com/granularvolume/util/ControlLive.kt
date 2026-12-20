package com.granularvolume.util

/**
 * What the running control looks like RIGHT NOW, for every surface outside the service (1.7.0).
 *
 * Process memory on purpose, never a pref. [Prefs.wasServiceRunning] answers a different
 * question ("should the control come back after a restart") and stays true after the system
 * kills the service, so the launcher icon, the tile and the free-week notice were reading a
 * control that was not there. These fields are written only by the service's own onCreate and
 * onDestroy, and a dead process reads as "not running" by construction.
 */
object ControlLive {

    /** True between the service's onCreate and onDestroy, and only when the dial could be shown. */
    @Volatile
    var running = false

    /**
     * True while this session's audio gate is open: decided at service start, and afterwards
     * only ever opened (a purchase). A session that was open when the free week ended keeps
     * its level until it is next stopped; that is the "week ended, still running" state.
     */
    @Volatile
    var sessionOpen = false

    /** How the quiet steps are attached on this device, as far as the service has seen. */
    enum class Effect { UNKNOWN, PREFERRED, FALLBACK, PER_APP, NONE }

    /** 1.8.2: the way in use, by name, for the first lines of a message to the developer. */
    @Volatile
    var effectWay = ""

    /**
     * 1.8.2: "what do you hear?" answered on the access sheet. The running service tries the next
     * thing and answers whether there was one. Null while no control runs.
     */
    @Volatile
    var onSymptom: ((com.granularvolume.audio.QuietSymptom) -> Boolean)? = null

    /** 1.8.2: back to the way this phone starts with. */
    @Volatile
    var onFixReset: (() -> Unit)? = null

    @Volatile
    var effect = Effect.UNKNOWN

    /** 1.8.0: another app holds the control of the effect right now, so the steps may do nothing. */
    @Volatile
    var effectTaken = false

    /** 1.8.3: the channel count the attached effect reports (0: none attached, or it has none). */
    @Volatile
    var effectChannels = 0

    /**
     * 1.8.3: what Android says about spatial audio, as a [com.granularvolume.audio.SpatialAudio.State]
     * key ("" until a control has read it). Read by the sheets and the support message.
     */
    @Volatile
    var spatial = ""

    /** 1.8.3: the running control's "spatial audio may have changed, look after the effect". */
    @Volatile
    var onSpatialChange: (() -> Unit)? = null

    /**
     * 1.8.0: Google's review card may not have anything drawn over or around it. Whoever shows the
     * card says so here, true before and false after; the running service hides the dial meanwhile.
     */
    @Volatile
    var onReviewCard: ((showing: Boolean) -> Unit)? = null

    fun reset() {
        running = false
        sessionOpen = false
        effect = Effect.UNKNOWN
        effectTaken = false
        effectWay = ""
        effectChannels = 0
        spatial = ""
        onSpatialChange = null
        onSymptom = null
        onFixReset = null
        onReviewCard = null
    }
}
