package com.solisluna.monbeh

import java.util.Calendar

/**
 * Understands alarm commands in Modern Standard Arabic and Egyptian colloquial:
 *   "صحيني بكرا الساعة ١٠ عشان عندي مذاكرة"
 *   "نبهني بكرة ١٠ الصبح"
 *   "فكرني بعد ساعتين"
 *   "صحيني يوم الجمعة ٧ الصبح"
 *   "اعملي منبه الساعة ٥ إلا ربع بالليل"
 * Nothing is saved before the understood time is shown to the user.
 */
object CommandParser {

    data class Parsed(
        val triggerAt: Long,
        val message: String,
        val timeFound: Boolean,
        val ambiguous: Boolean,
        val hour12: Int,
        val minute: Int
    )

    private const val AR_DIGITS = "٠١٢٣٤٥٦٧٨٩"
    private const val FA_DIGITS = "۰۱۲۳۴۵۶۷۸۹"

    private class Norm(val text: String, val map: IntArray)

    private fun normalize(raw: String): Norm {
        val sb = StringBuilder()
        val idx = ArrayList<Int>(raw.length)
        for (i in raw.indices) {
            val ch = raw[i]
            val a = AR_DIGITS.indexOf(ch)
            val f = FA_DIGITS.indexOf(ch)
            when {
                a >= 0 -> {
                    sb.append(('0' + a)); idx.add(i)
                }
                f >= 0 -> {
                    sb.append(('0' + f)); idx.add(i)
                }
                ch.code in 0x064B..0x0652 || ch.code == 0x0670 || ch == 'ـ' || ch == '\u200f' || ch == '\u200e' -> {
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

    private val MSG_MARKERS = listOf("عشان", "علشان", "عليشان", "علي شان", "لان", "بسبب")

    private val AM_WORDS = setOf("ص", "صباحا", "صباح", "الصبح", "الصبحيه", "الفجر", "الضحى", "am")
    private val PM_WORDS = setOf(
        "م", "مساء", "مساءا", "مسائا", "بالليل", "الليل", "العصر", "بالعصر",
        "الضهر", "الظهر", "بالعشا", "العشا", "pm", "عصرا", "ظهرا", "ليلا"
    )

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

    private val CANCEL_WORDS = listOf(
        "الغي", "الغيه", "الغاء", "الغائها", "الغى", "بلاش", "امسح",
        "شيل المنبه", "كنسل", "الغوا"
    )

    fun isCancelIntent(raw: String): Boolean {
        val norm = normalize(raw).text
        for (w in CANCEL_WORDS) {
            if (norm.contains(w)) return true
        }
        return false
    }

    fun isCorrection(raw: String): Boolean {
        val norm = " " + normalize(raw).text.replace(Regex(" {2,}"), " ") + " "
        val words = listOf(
            "لا خليها", "خليها", "قصدي", "بدلها", "غيرها", "مش كده",
            "بلاش", "الغي", "الغيه", "خلاص غيرها", "لا خلاص"
        )
        for (w in words) {
            if (norm.contains(" " + w)) return true
        }
        return false
    }

    fun parse(raw: String, now: Long = System.currentTimeMillis()): Parsed {
        val n = normalize(raw)
        val flat = n.text.replace('\n', ' ').replace('\t', ' ').replace('\u00a0', ' ')
        val padded = " " + flat + " "

        var msgFlatIndex = -1
        for (m in MSG_MARKERS) {
            val pos = padded.indexOf(" " + m + " ")
            if (pos >= 0) {
                val start = pos + m.length + 1
                if (start in flat.indices) {
                    msgFlatIndex = start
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

        var relMinutes = -1L
        for (k in tokens.indices) {
            val w = tokens[k]
            if (w == "بعد" || w == "كمان" || w == "خلال" || w == "بعدين") {
                val w1 = tokens.getOrNull(k + 1) ?: continue
                val w2 = tokens.getOrNull(k + 2) ?: ""
                val w3 = tokens.getOrNull(k + 3) ?: ""
                val num = w1.toIntOrNull()
                var mins = -1L
                when {
                    w1 == "نص" && w2.startsWith("ساع") -> mins = 30
                    w1 == "ربع" && w2.startsWith("ساع") -> mins = 15
                    w1 == "تلت" && w2.startsWith("ساع") -> mins = 20
                    w1 == "ساعتين" -> mins = 120
                    w1 == "ساعه" && w2 == "ونص" -> mins = 90
                    w1 == "ساعه" && w2 == "الا" && w3.startsWith("ربع") -> mins = 45
                    w1 == "ساعه" -> mins = 60
                    w1 == "ساعات" -> mins = 60
                    w1 == "دقيقتين" -> mins = 2
                    w1 == "دقيقه" -> mins = 1
                    num != null && w2.startsWith("ساع") -> mins = num * 60L
                    num != null && (w2.startsWith("دقيق") || w2.startsWith("دقايق") || w2 == "د") -> mins = num.toLong()
                }
                if (mins > 0) {
                    relMinutes = mins
                    break
                }
            }
        }
        if (relMinutes > 0) {
            return Parsed(now + relMinutes * 60000L, messageOrDefault(message), true, false, -1, 0)
        }

        var dayOffset = -1
        if (headPad.contains(" بعد بكره ") || headPad.contains(" بعد بكرا ") || headPad.contains(" بعد غد ")) {
            dayOffset = 2
        } else if (headPad.contains(" بكره ") || headPad.contains(" بكرا ") || headPad.contains(" غدا ") || headPad.contains(" غد ")) {
            dayOffset = 1
        } else if (headPad.contains(" النهارده ") || headPad.contains(" اليوم ") || headPad.contains(" دلوقتي ") || headPad.contains(" حالا ")) {
            dayOffset = 0
        }

        var weekday = -1
        for ((name, dow) in WEEKDAYS) {
            if (headPad.contains(" $name ")) {
                weekday = dow
                break
            }
        }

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
        if (hour >= 0) {
            val next = tokens.getOrNull(hourToken + 1) ?: ""
            val next2 = tokens.getOrNull(hourToken + 2) ?: ""
            when {
                next == "ونص" || next2 == "ونص" -> minute = 30
                next == "وربع" || next == "والربع" || next2 == "والربع" -> minute = 15
                next == "الا" && next2.startsWith("ربع") -> {
                    minute = 45
                    hour = if (hour == 0) 23 else hour - 1
                }
                next == "الا" && next2.startsWith("تلت") -> {
                    minute = 40
                    hour = if (hour == 0) 23 else hour - 1
                }
            }
        }

        var period = -1
        for (w in tokens) {
            when {
                AM_WORDS.contains(w) || w.startsWith("صباح") -> if (period < 0) period = 0
                PM_WORDS.contains(w) || w.startsWith("مساء") -> if (period < 0) period = 1
            }
        }

        if (hour < 0) {
            return Parsed(0L, messageOrDefault(message), false, false, -1, 0)
        }

        val h12 = if (hour % 12 == 0) 12 else hour % 12
        val ambiguous = period < 0 && hour in 1..11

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
        return Parsed(result, messageOrDefault(message), true, ambiguous, h12, minute)
    }

    /** Re-resolve an ambiguous hour once the user picks morning or evening. */
    fun resolveWithPeriod(p: Parsed, pm: Boolean): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = if (p.triggerAt > 0) p.triggerAt else System.currentTimeMillis()
        val h12 = if (p.hour12 == 0) 12 else p.hour12
        val h = if (pm) (if (h12 == 12) 12 else h12 + 12) else (if (h12 == 12) 0 else h12)
        cal.set(Calendar.HOUR_OF_DAY, h)
        cal.set(Calendar.MINUTE, p.minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        var t = cal.timeInMillis
        if (t <= System.currentTimeMillis() + 5000L) t += 86400000L
        return t
    }

    private fun messageOrDefault(m: String): String =
        if (m.isBlank()) "اصحي، عندك ميعاد مهم" else m
}
