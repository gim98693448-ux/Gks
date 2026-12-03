package com.example.eggfish

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*

class CaptureService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var bot: FishingBot? = null
    private val thread = HandlerThread("capture").apply { start() }
    private var last = 0L

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { shutdown(); return START_NOT_STICKY }
        startForegroundNotif()
        val code = intent?.getIntExtra("code", 0) ?: return START_NOT_STICKY
        val data: Intent = intent.getParcelableExtra("data") ?: return START_NOT_STICKY
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(code, data).also {
            it.registerCallback(object : MediaProjection.Callback() { override fun onStop() { shutdown() } }, Handler(thread.looper))
        }
        val m = resources.displayMetrics
        val land = Config.forceLandscape
        val w = if (land) maxOf(m.widthPixels, m.heightPixels) else m.widthPixels
        val h = if (land) minOf(m.widthPixels, m.heightPixels) else m.heightPixels
        val sw = w / 2; val sh = h / 2                  // 절반 해상도로 처리 (속도)
        bot = FishingBot(w, h)
        reader = ImageReader.newInstance(sw, sh, PixelFormat.RGBA_8888, 2)
        projection!!.createVirtualDisplay("cap", sw, sh, m.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, null)
        reader!!.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val now = SystemClock.uptimeMillis()
                if (now - last < 100) return@setOnImageAvailableListener
                last = now
                val pl = img.planes[0]
                val rowPad = (pl.rowStride - pl.pixelStride * sw) / pl.pixelStride
                val bmp = Bitmap.createBitmap(sw + rowPad, sh, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(pl.buffer)
                bot?.onFrame(Bitmap.createBitmap(bmp, 0, 0, sw, sh))
            } finally { img.close() }
        }, Handler(thread.looper))
        return START_NOT_STICKY
    }

    private fun startForegroundNotif() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("bot", "Bot", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, CaptureService::class.java).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "bot").setContentTitle("자동낚시 실행 중")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(Notification.Action.Builder(null, "정지", stop).build()).build()
        startForeground(1, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
    }

    private fun shutdown() {
        bot?.stop(); reader?.close(); projection?.stop(); stopSelf()
    }
}
