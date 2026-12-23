package com.vanipy.munyuk

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Shown instead of a silent close: the trace, a copy button, and a way out. */
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val trace = intent.getStringExtra(EXTRA_TRACE) ?: CrashLog.read(this)
        val heading = TextView(this).apply {
            text = "munyuk crashed. This is what it said."
            setTextColor(0xFFE8DCC8.toInt())
            textSize = 16f
        }
        val body = TextView(this).apply {
            text = trace
            setTextColor(0xFFC8B79A.toInt())
            textSize = 11f
            setTextIsSelectable(true)
        }
        val copy = Button(this).apply {
            text = "Copy"
            setOnClickListener {
                getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("munyuk crash", trace))
            }
        }
        val close = Button(this).apply {
            text = "Close"
            setOnClickListener { finish() }
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(copy)
            addView(close)
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF14100D.toInt())
            setPadding(32, 48, 32, 32)
            gravity = Gravity.TOP
            addView(heading)
            addView(ScrollView(this@CrashActivity).apply { addView(body) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(buttons)
        }
        setContentView(layout)
    }

    companion object {
        const val EXTRA_TRACE = "trace"
    }
}
