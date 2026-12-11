package com.solisluna.monbeh

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class PrayerReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_PRAYER = "monbeh_prayer"

        fun ensureChannel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
                if (nm.getNotificationChannel(CHANNEL_PRAYER) == null) {
                    val ch = NotificationChannel(CHANNEL_PRAYER, "احتياجاتي — تنبيه الصلاة", NotificationManager.IMPORTANCE_HIGH)
                    ch.description = "تنبيه بمواعيد الصلاة"
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun notifyPrayer(ctx: Context, prayer: String) {
            if (!Prefs.notifications(ctx)) return
            try {
                ensureChannel(ctx)
                val open = PendingIntent.getActivity(
                    ctx,
                    3100,
                    Intent(ctx, PrayerActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val n = NotificationCompat.Builder(ctx, CHANNEL_PRAYER)
                    .setSmallIcon(R.drawable.ic_stat_bell)
                    .setContentTitle("حان الآن موعد أذان " + prayer)
                    .setContentText("حان الآن موعد أذان " + prayer)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(open)
                    .build()
                NotificationManagerCompat.from(ctx).notify(3200 + PrayerCalc.ORDER.indexOf(prayer), n)
            } catch (e: Exception) {
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER) ?: return
        val mode = intent.getStringExtra(PrayerScheduler.EXTRA_MODE) ?: Prefs.prayerMode(context, prayer)
        if (mode == Prefs.PRAYER_ALARM) {
            val message = "حان الآن موعد أذان " + prayer
            try {
                ContextCompat.startForegroundService(context, RingService.startIntent(context, message, null, null))
            } catch (e: Exception) {
                RingService.postFullScreenNotification(context, message, null, null)
            }
        } else {
            notifyPrayer(context, prayer)
        }
        PrayerScheduler.rescheduleAll(context)
    }
}
