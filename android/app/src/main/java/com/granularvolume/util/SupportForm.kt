package com.granularvolume.util

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.granularvolume.R

/**
 * 1.8.3: what a message to the developer is about. The person picks one line before their mail
 * app opens, and the line becomes the subject.
 *
 * Why (2026-12-19): messages arrived that carried the device lines and not one word, so there
 * was nothing to answer. A list is answered by people who will not type a sentence.
 */
enum class SupportTopic(val key: String, val label: Int, val fault: Boolean) {
    NOTHING_CHANGES("nothing-changes", R.string.gv_topic_nothing, true),
    GOES_SILENT("goes-silent", R.string.gv_topic_silent, true),
    DIAL("dial", R.string.gv_topic_dial, true),
    ACCESS("access", R.string.gv_topic_access, false),
    OTHER("other", R.string.gv_topic_other, false)
}

object SupportForm {

    /**
     * The list, as a block for either sheet. [onChosen] runs first (the sheet notes that its
     * reader is leaving for the mail app), then the draft opens.
     */
    fun block(context: Context, onChosen: () -> Unit): View {
        val dp = { v: Int -> (v * context.resources.displayMetrics.density).toInt() }
        val block = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        block.addView(TextView(context).apply {
            text = context.getString(R.string.gv_topic_title)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.gv_text_primary))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(2))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        })
        for (topic in SupportTopic.values()) {
            block.addView(TextView(context).apply {
                text = context.getString(topic.label)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(ContextCompat.getColor(context, R.color.gv_accent_text))
                gravity = Gravity.CENTER
                minHeight = dp(48)
                setPadding(dp(10), 0, dp(10), 0)
                isFocusable = true
                accessibilityDelegate = object : View.AccessibilityDelegate() {
                    override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                    }
                }
                setOnClickListener {
                    onChosen()
                    send(context, topic)
                }
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        // The sheet is redrawn to show the list and starts at its top again; the list is near
        // the bottom, so it is brought into view.
        block.post {
            block.requestRectangleOnScreen(android.graphics.Rect(0, 0, block.width, block.height), false)
        }
        return block
    }

    /** A fault the person names here is a fault reported: the review card stays away for a while. */
    fun send(context: Context, topic: SupportTopic) {
        if (topic.fault) Prefs.setQuietSymptomNow(context)
        android.util.Log.i("GranularVolume", "write to us: ${topic.key}")
        Links.writeToUs(context, topic)
    }
}
