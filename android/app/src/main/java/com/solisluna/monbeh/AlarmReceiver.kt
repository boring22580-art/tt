package com.solisluna.monbeh

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1)
        val item = if (id > 0) AlarmStore.find(context, id) else null
        val message = intent.getStringExtra(AlarmScheduler.EXTRA_MESSAGE)
            ?: item?.message
            ?: "اصحي، عندك ميعاد مهم"
        val song = item?.songUri
        val media = item?.mediaUri
        if (id > 0) AlarmStore.setStatus(context, id, AlarmItem.STATUS_FIRED)
        val svc = RingService.startIntent(context, message, song, media)
        try {
            ContextCompat.startForegroundService(context, svc)
        } catch (e: Exception) {
            RingService.postFullScreenNotification(context, message, song, media)
        }
    }
}
