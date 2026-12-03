package com.example.eggfish

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.os.SystemClock

class FishingBot(private val screenW: Int, private val screenH: Int) {
    private enum class S { IDLE, HOLDING, WAIT_TAP, TAPPING, COOLDOWN }
    private var state = S.IDLE
    private var t0 = 0L
    private var lastSeenTap = 0L
    private var lastTap = 0L

    private fun x(f: Float) = f * screenW
    private fun y(f: Float) = f * screenH

    fun onFrame(bmp: Bitmap) {
        val tap = TapService.instance ?: return
        val now = SystemClock.uptimeMillis()
        when (state) {
            S.IDLE -> {
                tap.holdStart(x(Config.holdX), y(Config.holdY))
                state = S.HOLDING; t0 = now
            }
            S.HOLDING -> {
                val green = ratio(bmp, Config.gaugeRoi) { r, g, b -> g > 150 && g > r + 40 && g > b + 25 }
                if (green >= Config.greenRatioToRelease || now - t0 > Config.holdTimeoutMs) {
                    tap.holdEnd()
                    state = S.WAIT_TAP; t0 = now
                }
            }
            S.WAIT_TAP -> {
                if (hasTapGauge(bmp)) { state = S.TAPPING; lastSeenTap = now }
                else if (now - t0 > Config.waitTapGaugeMs) { state = S.COOLDOWN; t0 = now }
            }
            S.TAPPING -> {
                if (hasTapGauge(bmp)) lastSeenTap = now
                if (now - lastTap >= Config.tapIntervalMs) {
                    tap.tap(x(Config.tapX), y(Config.tapY)); lastTap = now
                }
                if (now - lastSeenTap > Config.tapGaugeLostMs) { state = S.COOLDOWN; t0 = now }
            }
            S.COOLDOWN -> if (now - t0 > Config.cooldownMs) state = S.IDLE
        }
    }

    fun stop() { TapService.instance?.holdEnd() }

    private fun hasTapGauge(b: Bitmap) =
        ratio(b, Config.tapRoi) { r, g, bl -> g > 150 && g > r + 30 && g > bl + 80 } >= Config.tapGaugeRatio

    private inline fun ratio(b: Bitmap, roi: RectF, test: (Int, Int, Int) -> Boolean): Float {
        val x0 = (roi.left * b.width).toInt(); val x1 = (roi.right * b.width).toInt()
        val y0 = (roi.top * b.height).toInt(); val y1 = (roi.bottom * b.height).toInt()
        var hit = 0; var total = 0
        for (yy in y0 until y1 step 2) for (xx in x0 until x1 step 2) {
            val p = b.getPixel(xx, yy); total++
            if (test(Color.red(p), Color.green(p), Color.blue(p))) hit++
        }
        return if (total == 0) 0f else hit.toFloat() / total
    }

    private inline fun ratioHsv(b: Bitmap, roi: RectF, test: (Float, Float) -> Boolean): Float {
        val hsv = FloatArray(3)
        val x0 = (roi.left * b.width).toInt(); val x1 = (roi.right * b.width).toInt()
        val y0 = (roi.top * b.height).toInt(); val y1 = (roi.bottom * b.height).toInt()
        var hit = 0; var total = 0
        for (yy in y0 until y1 step 2) for (xx in x0 until x1 step 2) {
            Color.colorToHSV(b.getPixel(xx, yy), hsv); total++
            if (test(hsv[1], hsv[2])) hit++
        }
        return if (total == 0) 0f else hit.toFloat() / total
    }
}
