package com.solisluna.monbeh

import java.util.Calendar

/**
 * Parses Arabic alarm commands such as:
 *   "صحيني بكرا الساعة ١٠ عشان عندي مذاكرة"
 *   "صحيني ١٠ الصبح"
 *   "صحيني بعد ساعتين"
 *   "صحيني يوم الجمعة ٧ الصبح عشان الشغل"
 * The result is always shown to the user before it is saved, and the time can be
 * corrected with a picker, so a parse miss never silently sets a wrong alarm.
 */
object CommandParser {

    data class Parsed(val triggerAt: Long, val message: String, val timeFound: Boolean)

    private const val AR_DIGITS = "٠١٢٣٤٥٦٧٨٩"

    private class Norm(val text: String, val map: IntArray)

    private fun normalize(raw: String): Norm {
        val sb = StringBuilder()
        val idx = ArrayList<Int>(raw.length)
        for (i in raw.indices) {
            val ch = raw[i]
            val d = AR_DIGITS.indexOf(ch)
            when {
                d >= 0 -> {
                    sb.append(('0' + d))
                    idx.add(i)
                }
                ch.code in 0x064B..0x0652 || ch.code == 0x0670 || ch == 'ـ' || ch == '\u200f' || ch == '\u200e' -> {
                    // drop tashkeel and invisible marks
                }
                ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' -> {
                    sb.append('ا'); idx.add(i)
                }
                ch == 'ى' -> {
                    sb.append('ي'); idx.add(i)
                }
                ch == 'ة' -> {
                    sb.append('ه'); idx.add(i)
                }
                ch == 'ؤ' -> {
                    sb.append('و'); idx.add(i)
                }
                ch == 'ئ' -> {
                    sb.append('ي'); idx.add(i)
                }
                else -> {
                    sb.append(ch); idx.add(i)
                }
            }
        }
        return Norm(sb.toString(), idx.toIntArray())
    }

    private val MSG_MARKERS = listOf("عشان", "علشان", "عليشان", "لان")

    private val WEEKDAYS = mapOf(
        "السبت" to Calendar.SATURDAY,
        "الاحد" to Calendar.SUNDAY,
        "الاتنين" to Calendar.MONDAY,
        "الاثنين" to Calendar.MONDAY,
        "الثلاثا" to Calendar.TUESDAY,
        "الثلاثاء" to Calendar.TUESDAY,
        "الاربع" to Calendar.WEDNESDAY,
        "الاربعا" to Calendar.WEDNESDAY,
        "الاربعاء" to Calendar.WEDNESDAY,
        "الخميس" to Calendar.THURSDAY,
        "الجمعه" to Calendar.FRIDAY
    )

    fun parse(raw: String, now: Long = System.currentTimeMillis()): Parsed {
        val n = normalize(raw)
        val flat = n.text.replace('\n', ' ').replace('\t', ' ').replace('\u00a0', ' ')
        val padded = " " + flat + " "

        var msgFlatIndex = -1
        for (m in MSG_MARKERS) {
            val pos = padded.indexOf(" " + m + " ")
            if (pos >= 0) {
                val flatStart = pos + m.length + 1
                if (flatStart in flat.indices) {
                    msgFlatIndex = flatStart
                    break
                }
            }
        }

        var message = ""
        if (msgFlatIndex >= 0 && msgFlatIndex < n.map.size) {
            message = raw.substring(n.map[msgFlatIndex]).trim().trimStart(':', '،', '-', ' ')
        }

        val head = if (msgFlatIndex > 0) flat.substring(0, msgFlatIndex) else flat
        val headPad = " " + head + " "
        val tokens = head.split(' ').filter { it.isNotEmpty() }

        // ---- relative time: بعد ساعتين / بعد ٣٠ دقيقة / بعد نص ساعة ----
        var relMinutes = -1L
        for (k in tokens.indices) {
            val w = tokens[k]
            if (w == "بعد" || w == "كمان" || w == "خلال") {
                val w1 = tokens.getOrNull(k + 1) ?: continue
                val w2 = tokens.getOrNull(k + 2) ?: ""
                val num = w1.toIntOrNull()
                var mins = -1L
                when {
                    w1 == "نص" && w2.startsWith("ساع") -> mins = 30
                    w1 == "ساعتين" -> mins = 120
                    w1 == "ساعه" && w2 == "ونص" -> mins = 90
                    w1 == "ساعه" -> mins = 60
                    w1 == "ساعات" -> mins = 60
                    w1 == "دقيقتين" -> mins = 2
                    w1 == "دقيقه" -> mins = 1
                    num != null && w2.startsWith("ساع") -> mins = num * 60L
                    num != null && (w2.startsWith("دقيق") || w2.startsWith("دقايق")) -> mins = num.toLong()
                }
                if (mins > 0) {
                    relMinutes = mins
                    break
                }
            }
        }
        if (relMinutes > 0) {
            return Parsed(now + relMinutes * 60000L, messageOrDefault(message), true)
        }

        // ---- which day ----
        var dayOffset = -1
        if (headPad.contains(" بعد بكره ") || headPad.contains(" بعد بكرا ") || headPad.contains(" بعد غد ")) {
            dayOffset = 2
        } else if (headPad.contains(" بكره ") || headPad.contains(" بكرا ") || headPad.contains(" غدا ") || headPad.contains(" غد ")) {
            dayOffset = 1
        } else if (headPad.contains(" النهارده ") || headPad.contains(" اليوم ") || headPad.contains(" دلوقتي ")) {
            dayOffset = 0
        }

        var weekday = -1
        for ((name, dow) in WEEKDAYS) {
            if (headPad.contains(" $name ")) {
                weekday = dow
                break
            }
        }

        // ---- clock time ----
        var hour = -1
        var minute = 0
        var hourToken = -1
        val numRe = Regex("^(\\d{1,2})(?::(\\d{2}))?$")
        for ((k, w) in tokens.withIndex()) {
            val m = numRe.matchEntire(w) ?: continue
            val h = m.groupValues[1].toIntOrNull() ?: continue
            val mm = m.groupValues[2].toIntOrNull() ?: 0
            if (h in 0..23 && mm in 0..59) {
                hour = h
                minute = mm
                hourToken = k
                break
            }
        }
        if (hour >= 0 && minute == 0) {
            val next = tokens.getOrNull(hourToken + 1) ?: ""
            val next2 = tokens.getOrNull(hourToken + 2) ?: ""
            when {
                next == "ونص" || next2 == "ونص" -> minute = 30
                next == "وربع" || next == "والربع" || next2 == "والربع" -> minute = 15
            }
        }

        var period = -1
        for (w in tokens) {
            when {
                w.startsWith("صباح") || w == "الصبح" || w == "الفجر" || w == "ص" || w == "am" ->
                    if (period < 0) period = 0
                w.startsWith("مساء") || w == "بالليل" || w == "الليل" || w == "العصر" ||
                    w == "الظهر" || w == "بالعشا" || w == "العشا" || w == "م" || w == "pm" ->
                    if (period < 0) period = 1
            }
        }

        if (hour < 0) {
            val c = Calendar.getInstance()
            c.timeInMillis = now
            c.add(Calendar.DAY_OF_YEAR, 1)
            c.set(Calendar.HOUR_OF_DAY, 8)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            return Parsed(c.timeInMillis, messageOrDefault(message), false)
        }

        val dayOffsets = ArrayList<Int>()
        if (weekday >= 0) {
            var first = -1
            for (d in 0..7) {
                val cc = Calendar.getInstance()
                cc.timeInMillis = now
                cc.add(Calendar.DAY_OF_YEAR, d)
                if (cc.get(Calendar.DAY_OF_WEEK) == weekday) {
                    first = d
                    break
                }
            }
            if (first < 0) first = 7
            dayOffsets.add(first)
            dayOffsets.add(first + 7)
        } else if (dayOffset >= 0) {
            dayOffsets.add(dayOffset)
        } else {
            dayOffsets.add(0)
            dayOffsets.add(1)
        }

        val hours = ArrayList<Int>()
        if (period == 1) {
            hours.add(if (hour == 12) 12 else (hour % 12) + 12)
        } else if (period == 0) {
            hours.add(if (hour == 12) 0 else hour % 12)
        } else {
            hours.add(hour)
            if (hour in 1..11) hours.add(hour + 12)
        }

        val candidates = ArrayList<Long>()
        for (d in dayOffsets) {
            for (h in hours) {
                val c = Calendar.getInstance()
                c.timeInMillis = now
                c.add(Calendar.DAY_OF_YEAR, d)
                c.set(Calendar.HOUR_OF_DAY, h)
                c.set(Calendar.MINUTE, minute)
                c.set(Calendar.SECOND, 0)
                c.set(Calendar.MILLISECOND, 0)
                candidates.add(c.timeInMillis)
            }
        }
        val future = candidates.filter { it > now + 30000L }
        var result = future.minOrNull() ?: (candidates.maxOrNull() ?: (now + 3600000L))
        if (result <= now + 5000L) result += 86400000L
        return Parsed(result, messageOrDefault(message), true)
    }

    private fun messageOrDefault(m: String): String =
        if (m.isBlank()) "اصحي، عندك ميعاد مهم" else m
}
