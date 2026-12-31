package com.harshit.replynavigator

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            gravity = Gravity.CENTER_VERTICAL
        }
        layout.addView(TextView(this).apply {
            text = "ChatGPT Reply Navigator"
            textSize = 24f
        }, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        layout.addView(TextView(this).apply {
            text = "This prototype adds a draggable floating panel over ChatGPT. Its arrows scroll the accessible conversation view up or down. Exact assistant-reply boundaries are not yet supported and must be validated against the accessibility tree on your phone."
            textSize = 16f
            setPadding(0, pad, 0, pad)
        })
        layout.addView(Button(this).apply {
            text = "Enable Reply Navigator"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = "Open ChatGPT"
            setOnClickListener {
                packageManager.getLaunchIntentForPackage("com.openai.chatgpt")?.let(::startActivity)
            }
        })
        layout.addView(TextView(this).apply {
            text = "How to use\n1. Enable Reply Navigator in Android Accessibility settings.\n2. Open ChatGPT.\n3. Use the floating up/down buttons to scroll. Drag the NAV label to reposition the panel.\n\nPrivacy: this prototype does not save or send conversation text. Accessibility access is powerful; enable it only if you trust this app."
            textSize = 13f
            setPadding(0, pad, 0, 0)
        })
        setContentView(layout)
    }
}