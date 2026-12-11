package com.solisluna.monbeh

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object AlarmScheduler {
    const val ACTION_FIRE = "com.solisluna.monbeh.ALARM_FIRE"
    const val EXTRA_ID = "alarm_id"
    const val EXTRA_MESSAGE = "alarm_message"

    fun canScheduleExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun schedule(ctx: Context, item: AlarmItem) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val fire = PendingIntent.getBroadcast(
            ctx,
            item.id,
            fireIntent(ctx, item),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val show = PendingIntent.getActivity(
            ctx,
            item.id + 10000,
            RingActivity.intent(ctx, item.message, item.songUri, item.mediaUri),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(item.triggerAt, show), fire)
        } catch (e: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.triggerAt, fire)
            } catch (e2: Exception) {
            }
        } catch (e: Exception) {
        }
    }

    fun cancel(ctx: Context, id: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            ctx,
            id,
            Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun rescheduleAll(ctx: Context) {
        val now = System.currentTimeMillis()
        for (a in AlarmStore.load(ctx)) {
            if (a.status == AlarmItem.STATUS_PENDING && a.triggerAt > now) schedule(ctx, a)
        }
    }

    private fun fireIntent(ctx: Context, item: AlarmItem): Intent =
        Intent(ctx, AlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_ID, item.id)
            .putExtra(EXTRA_MESSAGE, item.message)
}
