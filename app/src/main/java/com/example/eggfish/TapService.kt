package com.example.eggfish

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class TapService : AccessibilityService() {
    companion object { @Volatile var instance: TapService? = null }

    private var holding = false
    private var releasing = false
    private var hx = 0f
    private var hy = 0f

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun tap(x: Float, y: Float) {
        val p = Path().apply { moveTo(x, y) }
        dispatchGesture(GestureDescription.Builder().addStroke(StrokeDescription(p, 0, 40)).build(), null, null)
    }

    /** 이어지는 스트로크로 '계속 누르고 있기'를 구현 */
    fun holdStart(x: Float, y: Float) {
        hx = x; hy = y; holding = true; releasing = false
        send(StrokeDescription(path(), 0, 150, true))
    }

    fun holdEnd() { if (holding) releasing = true }

    private fun path() = Path().apply { moveTo(hx, hy) }

    private fun send(s: StrokeDescription) {
        dispatchGesture(GestureDescription.Builder().addStroke(s).build(),
            object : GestureResultCallback() {
                override fun onCompleted(g: GestureDescription?) {
                    if (!holding) return
                    val last = releasing
                    val next = s.continueStroke(path(), 0, 50, !last)
                    if (last) holding = false
                    send(next)
                }
            }, null)
    }
}
