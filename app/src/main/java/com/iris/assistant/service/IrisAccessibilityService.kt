package com.iris.assistant.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class IrisAccessibilityService : AccessibilityService() {

    companion object {
        var instance: IrisAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun findAndClick(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        return try {
            val nodes = root.findAccessibilityNodeInfosByText(text).orEmpty()
            var clicked = false
            for (node in nodes) {
                var current: AccessibilityNodeInfo? = node
                var depth = 0
                while (current != null && !clicked && depth < 8) {
                    if (current.isClickable) clicked = current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    val parent = if (!clicked) current.parent else null
                    if (current !== node) current.recycle()
                    current = parent
                    depth++
                }
                node.recycle()
                if (clicked) break
            }
            clicked
        } finally {
            root.recycle()
        }
    }

    fun clickAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun scroll(up: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val action = if (up) AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD else AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        return try {
            performScroll(root, action)
        } finally {
            root.recycle()
        }
    }

    private fun performScroll(node: AccessibilityNodeInfo, action: Int): Boolean {
        if (node.isScrollable && node.performAction(action)) return true
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            val scrolled = try {
                performScroll(child, action)
            } finally {
                child.recycle()
            }
            if (scrolled) return true
        }
        return false
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
