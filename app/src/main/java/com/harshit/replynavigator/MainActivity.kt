package com.harshit.replynavigator

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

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
            text = "The current build is a diagnostic step toward exact reply navigation. Open a ChatGPT conversation with several visible messages, tap the i button on the floating panel, then return here and copy the accessibility structure report. The report contains layout metadata only; it does not include message text."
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
        layout.addView(Button(this).apply {
            text = "Copy accessibility structure report"
            setOnClickListener {
                val report = getSharedPreferences(NavigatorAccessibilityService.PREFS, Context.MODE_PRIVATE)
                    .getString(NavigatorAccessibilityService.KEY_REPORT, null)
                if (report.isNullOrBlank()) {
                    Toast.makeText(this@MainActivity, "Open ChatGPT and tap the i button first.", Toast.LENGTH_LONG).show()
                } else {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Reply Navigator layout report", report))
                    Toast.makeText(this@MainActivity, "Report copied. Paste it into this chat.", Toast.LENGTH_LONG).show()
                }
            }
        })
        layout.addView(TextView(this).apply {
            text = "Privacy: the diagnostic report records view classes, resource IDs, screen bounds and node structure only. It does not record message text or send data anywhere."
            textSize = 13f
            setPadding(0, pad, 0, 0)
        })
        setContentView(layout)
    }
}
