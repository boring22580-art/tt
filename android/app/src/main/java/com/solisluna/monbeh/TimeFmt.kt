package com.solisluna.monbeh

import java.util.Calendar

object TimeFmt {
    private val days = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val months = arrayOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")

    fun clock(millis: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        val h24 = c.get(Calendar.HOUR_OF_DAY)
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        val m = c.get(Calendar.MINUTE)
        val ms = if (m < 10) "0$m" else "$m"
        val period = if (h24 < 12) "ص" else "م"
        return "$h12:$ms $period"
    }

    fun describe(millis: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        val day = days[c.get(Calendar.DAY_OF_WEEK) - 1]
        val d = c.get(Calendar.DAY_OF_MONTH)
        val mo = months[c.get(Calendar.MONTH)]
        return "$day $d $mo - ${clock(millis)}"
    }

    fun relative(millis: Long, now: Long = System.currentTimeMillis()): String {
        var diff = millis - now
        if (diff < 0) diff = 0
        val totalMin = diff / 60000L
        if (totalMin < 1) return "بعد أقل من دقيقة"
        val h = totalMin / 60
        val m = totalMin % 60
        val hours = when {
            h == 0L -> ""
            h == 1L -> "ساعة"
            h == 2L -> "ساعتين"
            h in 3L..10L -> "$h ساعات"
            else -> "$h ساعة"
        }
        val mins = when {
            m == 0L -> ""
            m == 1L -> "دقيقة"
            m == 2L -> "دقيقتين"
            m in 3L..10L -> "$m دقايق"
            else -> "$m دقيقة"
        }
        return when {
            hours.isEmpty() -> "بعد $mins"
            mins.isEmpty() -> "بعد $hours"
            else -> "بعد $hours و$mins"
        }
    }
}
