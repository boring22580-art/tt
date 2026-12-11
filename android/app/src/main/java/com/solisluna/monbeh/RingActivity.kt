package com.solisluna.monbeh

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class RingActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_MESSAGE = "message"
        private const val EXTRA_SONG = "song"
        private const val EXTRA_MEDIA = "media"

        fun intent(ctx: Context, message: String, song: String?, media: String?): Intent =
            Intent(ctx, RingActivity::class.java).apply {
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_SONG, song)
                putExtra(EXTRA_MEDIA, media)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ring)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        showOverLockScreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "اصحي، عندك ميعاد مهم"
        val song = intent.getStringExtra(EXTRA_SONG)
        val media = intent.getStringExtra(EXTRA_MEDIA)

        findViewById<TextView>(R.id.tvMessage).text = message
        findViewById<TextView>(R.id.tvClock).text = TimeFmt.clock(System.currentTimeMillis())

        findViewById<View>(R.id.btnStop).setOnClickListener {
            try {
                startService(Intent(this, RingService::class.java).setAction(RingService.ACTION_STOP))
            } catch (e: Exception) {
            }
            finishAndRemoveTask()
        }

        showMedia(media ?: Prefs.mediaUri(this))

        try {
            ContextCompat.startForegroundService(this, RingService.startIntent(this, message, song, media))
        } catch (e: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }

    private fun showMedia(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        val uri = try {
            Uri.parse(uriString)
        } catch (e: Exception) {
            return
        }
        if (MediaHelper.isVideo(this, uri)) {
            val video = findViewById<VideoView>(R.id.bgVideo)
            video.visibility = View.VISIBLE
            video.setVideoURI(uri)
            video.setOnPreparedListener { mp: MediaPlayer ->
                mp.isLooping = true
                mp.setVolume(0f, 0f)
                video.start()
            }
            video.setOnErrorListener { _, _, _ -> true }
        } else {
            val bmp = MediaHelper.loadBitmap(this, uri)
            if (bmp != null) {
                val img = findViewById<ImageView>(R.id.bgImage)
                img.setImageBitmap(bmp)
                img.visibility = View.VISIBLE
            }
        }
    }
}
