package com.solisluna.monbeh

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object PrayerScheduler {
    const val ACTION_PRAYER = "com.solisluna.monbeh.PRAYER_FIRE"
    const val EXTRA_PRAYER = "prayer_name"
    const val EXTRA_MODE = "prayer_mode"

    private fun requestCode(prayer: String): Int = 2000 + PrayerCalc.ORDER.indexOf(prayer)

    private fun intent(ctx: Context, prayer: String, mode: String): Intent =
        Intent(ctx, PrayerReceiver::class.java)
            .setAction(ACTION_PRAYER)
            .putExtra(EXTRA_PRAYER, prayer)
            .putExtra(EXTRA_MODE, mode)

    fun nextTime(ctx: Context, prayer: String): Long? {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val todayMinutes = PrayerCalc.minutesFor(PrayerCalc.today(ctx), prayer)
        cal.set(Calendar.HOUR_OF_DAY, todayMinutes / 60)
        cal.set(Calendar.MINUTE, todayMinutes % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis > now) return cal.timeInMillis

        val c2 = Calendar.getInstance()
        c2.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowMinutes = PrayerCalc.minutesFor(PrayerCalc.tomorrow(ctx), prayer)
        c2.set(Calendar.HOUR_OF_DAY, tomorrowMinutes / 60)
        c2.set(Calendar.MINUTE, tomorrowMinutes % 60)
        c2.set(Calendar.SECOND, 0)
        c2.set(Calendar.MILLISECOND, 0)
        return c2.timeInMillis
    }

    fun schedule(ctx: Context, prayer: String, at: Long, mode: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val show = PendingIntent.getActivity(
            ctx,
            requestCode(prayer) + 500,
            Intent(ctx, PrayerActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pi = PendingIntent.getBroadcast(
            ctx,
            requestCode(prayer),
            intent(ctx, prayer, mode),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
        } catch (e: Exception) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } catch (e2: Exception) {
            }
        }
    }

    fun cancel(ctx: Context, prayer: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            ctx,
            requestCode(prayer),
            Intent(ctx, PrayerReceiver::class.java).setAction(ACTION_PRAYER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun rescheduleAll(ctx: Context) {
        for (p in PrayerCalc.ORDER) {
            cancel(ctx, p)
            val mode = Prefs.prayerMode(ctx, p)
            if (mode == Prefs.PRAYER_OFF) continue
            val at = nextTime(ctx, p) ?: continue
            schedule(ctx, p, at, mode)
        }
    }
}
