package com.solisluna.monbeh

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.util.Locale

class RingService : Service(), TextToSpeech.OnInitListener {

    companion object {
        const val ACTION_START = "com.solisluna.monbeh.START_RING"
        const val ACTION_STOP = "com.solisluna.monbeh.STOP_RING"
        const val CHANNEL_ID = "monbeh_ring"
        const val NOTIF_ID = 4201
        private const val UTTERANCE_ID = "monbeh_message"

        fun startIntent(ctx: Context, message: String, song: String?, media: String?): Intent =
            Intent(ctx, RingService::class.java)
                .setAction(ACTION_START)
                .putExtra("message", message)
                .putExtra("song", song)
                .putExtra("media", media)

        fun ensureChannel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(CHANNEL_ID, "احتياجاتي — رنين المنبه", NotificationManager.IMPORTANCE_HIGH)
                    ch.description = "شاشة الرنين وتكرار الرسالة"
                    ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    ch.setSound(null, null)
                    ch.enableVibration(false)
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun buildNotification(ctx: Context, message: String, song: String?, media: String?): Notification {
            ensureChannel(ctx)
            val open = PendingIntent.getActivity(
                ctx,
                0,
                RingActivity.intent(ctx, message, song, media),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stop = PendingIntent.getService(
                ctx,
                1,
                Intent(ctx, RingService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_bell)
                .setContentTitle("احتياجاتي — المنبه بيرن")
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(open, true)
                .setContentIntent(open)
                .setOngoing(true)
                .setAutoCancel(false)
                .addAction(0, "إيقاف", stop)
                .build()
        }

        fun postFullScreenNotification(ctx: Context, message: String, song: String?, media: String?) {
            try {
                ensureChannel(ctx)
                NotificationManagerCompat.from(ctx).notify(NOTIF_ID, buildNotification(ctx, message, song, media))
            } catch (e: Exception) {
            }
        }
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var player: MediaPlayer? = null
    private var message = "اصحي، عندك ميعاد مهم"
    private var songUri: String? = null
    private var mediaUri: String? = null
    private var stopping = false
    private var ringing = false
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null

    private val tick = object : Runnable {
        override fun run() {
            speakNow()
            if (!stopping) handler.postDelayed(this, 2500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        val newMessage = intent?.getStringExtra("message") ?: message
        val newSong = intent?.getStringExtra("song")
        val newMedia = intent?.getStringExtra("media")
        if (ringing && newMessage == message && newSong == songUri) {
            startForeground(NOTIF_ID, buildNotification(this, message, songUri, mediaUri))
            return START_STICKY
        }
        message = newMessage
        songUri = newSong
        mediaUri = newMedia
        startForeground(NOTIF_ID, buildNotification(this, message, songUri, mediaUri))
        stopping = false
        ringing = true
        acquireWakeLock()
        maxVolume()
        startVibration()
        val mode = Prefs.mode(this)
        val hasSong = !songUri.isNullOrBlank()
        val useSong = hasSong && mode != Prefs.MODE_TTS
        val useTts = mode != Prefs.MODE_SONG || !hasSong
        if (useSong) startSong(songUri!!)
        if (useTts) startTts()
        return START_STICKY
    }

    private fun startTts() {
        if (tts == null) {
            ttsReady = false
            tts = TextToSpeech(this, this)
        } else if (ttsReady) {
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
    }

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            handler.postDelayed({
                if (!stopping) {
                    try {
                        t.shutdown()
                    } catch (e: Exception) {
                    }
                    tts = null
                    startTts()
                }
            }, 2000)
            return
        }
        var ok = false
        val saved = Prefs.voiceName(this)
        if (!saved.isNullOrBlank()) {
            val v = t.voices?.firstOrNull { it.name == saved }
            if (v != null) ok = t.setVoice(v) == TextToSpeech.SUCCESS
        }
        if (!ok) {
            val r = t.setLanguage(Locale("ar", "EG"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                t.setLanguage(Locale("ar"))
            }
        }
        t.setSpeechRate(Prefs.rate(this))
        t.setPitch(1.0f)
        t.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
            }

            override fun onDone(utteranceId: String?) {
                if (!stopping) handler.postDelayed({ speakNow() }, 700)
            }

            override fun onError(utteranceId: String?) {
                if (!stopping) handler.postDelayed({ speakNow() }, 1500)
            }
        })
        ttsReady = true
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    private fun speakNow() {
        if (stopping || !ttsReady) return
        val t = tts ?: return
        try {
            if (t.isSpeaking) return
            t.speak(message, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        } catch (e: Exception) {
        }
    }

    private fun startSong(uriStr: String) {
        try {
            stopSong()
            val p = MediaPlayer()
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            p.setDataSource(this, Uri.parse(uriStr))
            p.isLooping = true
            p.setOnPreparedListener { it.start() }
            p.setOnErrorListener { _, _, _ ->
                if (Prefs.mode(this) == Prefs.MODE_SONG) startTts()
                true
            }
            p.prepareAsync()
            player = p
        } catch (e: Exception) {
            if (Prefs.mode(this) == Prefs.MODE_SONG) startTts()
        }
    }

    private fun stopSong() {
        try {
            player?.stop()
        } catch (e: Exception) {
        }
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
    }

    private fun maxVolume() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0)
        } catch (e: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun startVibration() {
        try {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator = v
            val pattern = longArrayOf(0, 900, 700)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                v.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "monbeh:ring")
            wakeLock?.acquire(10 * 60 * 1000L)
        } catch (e: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun stopEverything() {
        stopping = true
        ringing = false
        handler.removeCallbacksAndMessages(null)
        try {
            tts?.stop()
        } catch (e: Exception) {
        }
        try {
            tts?.shutdown()
        } catch (e: Exception) {
        }
        tts = null
        ttsReady = false
        stopSong()
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
        }
        vibrator = null
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) {
        }
        wakeLock = null
        try {
            NotificationManagerCompat.from(this).cancel(NOTIF_ID)
        } catch (e: Exception) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        stopping = true
        handler.removeCallbacksAndMessages(null)
        try {
            tts?.shutdown()
        } catch (e: Exception) {
        }
        stopSong()
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }
}
