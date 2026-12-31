package com.harshit.replynavigator

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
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
    private var lastEventPackage: String = "none"

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        lastEventPackage = pkg
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (pkg == packageName) return
        if (pkg == CHATGPT_PACKAGE) showPanel() else hidePanel()
    }

    override fun onInterrupt() = Unit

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
        wrap.addView(makeButton("i", "Inspect ChatGPT layout", null))
        val params = WindowManager.LayoutParams(
            dp(64), WindowManager.LayoutParams.WRAP_CONTENT,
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

    private fun makeButton(symbol: String, description: String, action: Int?): TextView = TextView(this).apply {
        text = symbol
        contentDescription = description
        textSize = 25f
        gravity = Gravity.CENTER
        setTextColor(0xFFFFFFFF.toInt())
        setPadding(0, dp(7), 0, dp(7))
        minHeight = dp(48)
        isClickable = true
        isFocusable = true
        setOnClickListener { if (action == null) saveHierarchyReport() else scroll(action) }
    }

    private fun hidePanel() {
        if (!attached) return
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        panel = null
        attached = false
    }

    private fun rootsForChatGPT(): List<Pair<String, AccessibilityNodeInfo>> {
        val found = mutableListOf<Pair<String, AccessibilityNodeInfo>>()
        val seen = mutableSetOf<String>()
        val active = try { rootInActiveWindow } catch (_: Exception) { null }
        if (active != null) {
            val pkg = active.packageName?.toString() ?: "unknown"
            if (pkg == CHATGPT_PACKAGE) {
                found.add("active:$pkg" to active)
                seen.add("active")
            } else active.recycle()
        }
        for (win in windows) {
            val root = try { win.root } catch (_: Exception) { null } ?: continue
            val pkg = root.packageName?.toString() ?: "unknown"
            if (pkg == CHATGPT_PACKAGE && seen.add("window:${win.id}")) {
                found.add("window:${win.id}:$pkg" to root)
            } else root.recycle()
        }
        return found
    }

    private fun scroll(action: Int) {
        for ((_, root) in rootsForChatGPT()) {
            try {
                val target = findScrollable(root, action)
                if (target != null) {
                    val worked = try { target.performAction(action) } finally { target.recycle() }
                    if (worked) return
                }
            } finally { root.recycle() }
        }
        val dm = resources.displayMetrics
        val x = dm.widthPixels * 0.5f
        val fromY = dm.heightPixels * if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) 0.72f else 0.32f
        val toY = dm.heightPixels * if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) 0.32f else 0.72f
        val path = Path().apply { moveTo(x, fromY); lineTo(x, toY) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 280)).build()
        dispatchGesture(gesture, null, null)
    }

    private fun saveHierarchyReport() {
        val report = StringBuilder("Reply Navigator accessibility structure report\n")
        report.append("Last accessibility event package: ").append(lastEventPackage).append('\n')
        val allWindows = try { windows } catch (_: Exception) { emptyList() }
        report.append("Visible accessibility windows: ").append(allWindows.size).append('\n')
        for (win in allWindows) {
            val root = try { win.root } catch (_: Exception) { null } ?: continue
            try {
                report.append("WINDOW id=").append(win.id)
                    .append(" type=").append(win.type)
                    .append(" package=").append(root.packageName ?: "unknown")
                    .append(" class=").append(root.className ?: "unknown")
                    .append(" bounds=").append(bounds(root)).append('\n')
            } finally { root.recycle() }
        }
        var count = 0
        for ((source, root) in rootsForChatGPT()) {
            try {
                report.append("CHATGPT ROOT ").append(source).append(" bounds=").append(bounds(root)).append('\n')
                count += appendNodeReport(root, report, 0, 280 - count)
            } finally { root.recycle() }
            if (count >= 280) break
        }
        if (count == 0) report.append("No ChatGPT root available. Keep a ChatGPT conversation in the foreground and tap i again.\n")
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_REPORT, report.toString()).apply()
    }

    private fun appendNodeReport(node: AccessibilityNodeInfo, out: StringBuilder, depth: Int, remaining: Int): Int {
        if (remaining <= 0) return 0
        out.append("  ".repeat(depth.coerceAtMost(12)))
            .append(node.className ?: "?")
            .append(" id=").append(node.viewIdResourceName ?: "-")
            .append(" bounds=").append(bounds(node))
            .append(" click=").append(node.isClickable)
            .append(" scroll=").append(node.isScrollable)
            .append(" children=").append(node.childCount)
            .append(" textLen=").append(node.text?.length ?: 0)
            .append(" descLen=").append(node.contentDescription?.length ?: 0)
            .append('\n')
        var count = 1
        for (i in 0 until node.childCount) {
            if (count >= remaining) break
            val child = node.getChild(i) ?: continue
            count += appendNodeReport(child, out, depth + 1, remaining - count)
            child.recycle()
        }
        return count
    }

    private fun bounds(node: AccessibilityNodeInfo): String {
        val r = Rect()
        node.getBoundsInScreen(r)
        return "${r.left},${r.top},${r.right},${r.bottom}"
    }

    private fun findScrollable(node: AccessibilityNodeInfo, action: Int): AccessibilityNodeInfo? {
        if (node.isScrollable && node.actionList.any { it.id == action }) return AccessibilityNodeInfo.obtain(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findScrollable(child, action)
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

    companion object {
        private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
        const val PREFS = "reply_navigator_diagnostics"
        const val KEY_REPORT = "last_hierarchy_report"
    }
}
