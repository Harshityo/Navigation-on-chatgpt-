package com.harshit.replynavigator

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class NavigatorAccessibilityService : AccessibilityService() {
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null
    private var attached = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        // Window-change events are also emitted when accessibility overlays are added.
        // Reacting to those events made the panel repeatedly remove and re-add itself.
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == CHATGPT_PACKAGE) showPanel() else hidePanel()
    }

    override fun onInterrupt() = hidePanel()

    override fun onDestroy() {
        hidePanel()
        super.onDestroy()
    }

    private fun showPanel() {
        if (attached || windowManager == null) return
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(7), dp(5), dp(7))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xEE20242C.toInt())
                cornerRadius = dp(22).toFloat()
            }
            isClickable = true
        }
        val label = TextView(this).apply {
            text = "NAV"
            textSize = 10f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(2), dp(5), dp(2), dp(5))
            contentDescription = "Drag Reply Navigator"
        }
        label.setOnTouchListener(DragTouchListener(wrap))
        wrap.addView(makeButton("↑", "Scroll conversation up", AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))
        wrap.addView(label)
        wrap.addView(makeButton("↓", "Scroll conversation down", AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
        val params = WindowManager.LayoutParams(
            dp(58), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL; x = dp(8) }
        try {
            windowManager?.addView(wrap, params)
            panel = wrap
            attached = true
        } catch (_: Exception) {
            panel = null
            attached = false
        }
    }

    private fun makeButton(symbol: String, description: String, action: Int): TextView = TextView(this).apply {
        text = symbol
        contentDescription = description
        textSize = 27f
        gravity = Gravity.CENTER
        setTextColor(0xFFFFFFFF.toInt())
        setPadding(0, dp(5), 0, dp(5))
        minHeight = dp(46)
        isClickable = true
        isFocusable = true
        setOnClickListener { scroll(action) }
    }

    private fun hidePanel() {
        if (!attached) return
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        panel = null
        attached = false
    }

    private fun scroll(action: Int) {
        val root = rootInActiveWindow ?: return
        try {
            val target = findScrollable(root)
            try { (target ?: root).performAction(action) } finally { target?.recycle() }
        } finally { root.recycle() }
    }

    private fun findScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return AccessibilityNodeInfo.obtain(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findScrollable(child)
            child.recycle()
            if (found != null) return found
        }
        return null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inner class DragTouchListener(private val view: LinearLayout) : android.view.View.OnTouchListener {
        private var startX = 0f
        private var startY = 0f
        private var initialX = 0
        private var initialY = 0
        override fun onTouch(v: android.view.View, event: MotionEvent): Boolean {
            val params = view.layoutParams as? WindowManager.LayoutParams ?: return false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX; startY = event.rawY
                    initialX = params.x; initialY = params.y
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startX
                    val dy = event.rawY - startY
                    if (abs(dx) + abs(dy) > dp(3)) {
                        params.x = (initialX - dx.toInt()).coerceAtLeast(0)
                        params.y = initialY + dy.toInt()
                        try { windowManager?.updateViewLayout(view, params) } catch (_: Exception) { }
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true
            }
            return false
        }
    }

    companion object { private const val CHATGPT_PACKAGE = "com.openai.chatgpt" }
}
