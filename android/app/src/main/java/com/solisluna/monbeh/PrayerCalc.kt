package com.solisluna.monbeh

import android.content.Context
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Prayer times computed on the device (no network), using the Egyptian General
 * Authority of Survey method: Fajr 19.5 degrees, Isha 17.5 degrees, Asr with
 * shadow factor 1 (Shafi'i).
 */
object PrayerCalc {

    const val FAJR = "الفجر"
    const val DHUHR = "الظهر"
    const val ASR = "العصر"
    const val MAGHRIB = "المغرب"
    const val ISHA = "العشاء"

    val ORDER = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)

    data class Times(
        val fajr: Int,
        val dhuhr: Int,
        val asr: Int,
        val maghrib: Int,
        val isha: Int,
        val sunrise: Int
    )

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x))
    private fun darccos(x: Double) = Math.toDegrees(acos(x))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    private fun fixAngle(a0: Double): Double {
        var a = a0 % 360.0
        if (a < 0) a += 360.0
        return a
    }

    private fun fixHour(a0: Double): Double {
        var a = a0 % 24.0
        if (a < 0) a += 24.0
        return a
    }

    private fun julian(y: Int, m: Int, d: Int): Double {
        var year = y
        var month = m
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = Math.floor(year / 100.0)
        val b = 2 - a + Math.floor(a / 4.0)
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + d + b - 1524.5
    }

    fun compute(year: Int, month: Int, day: Int, lat: Double, lon: Double, tzHours: Double): Times {
        val fajrAngle = 19.5
        val ishaAngle = 17.5
        val jd = julian(year, month, day) - lon / (15.0 * 24.0)
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0)
        val eqt = q / 15.0 - ra
        val decl = darcsin(dsin(e) * dsin(l))
        val midDay = fixHour(12.0 - eqt)

        fun sunAngleTime(angle: Double, direction: Int): Double {
            val numerator = -dsin(angle) - dsin(decl) * dsin(lat)
            val denominator = dcos(decl) * dcos(lat)
            var ratio = numerator / denominator
            if (ratio > 1.0) ratio = 1.0
            if (ratio < -1.0) ratio = -1.0
            return midDay + direction * (darccos(ratio) / 15.0)
        }

        fun asrTime(factor: Double): Double {
            val angle = -darccot(factor + dtan(abs(lat - decl)))
            return sunAngleTime(angle, 1)
        }

        fun adjust(t: Double): Int {
            val hours = fixHour(t + tzHours - lon / 15.0)
            return (hours * 60.0).roundToInt() % 1440
        }

        val fajr = adjust(sunAngleTime(fajrAngle, -1))
        val sunrise = adjust(sunAngleTime(0.833, -1))
        val dhuhr = adjust(midDay) + 1
        val asr = adjust(asrTime(1.0)) + 1
        val maghrib = adjust(sunAngleTime(0.833, 1)) + 1
        val isha = adjust(sunAngleTime(ishaAngle, 1))
        return Times(fajr, dhuhr, asr, maghrib, isha, sunrise)
    }

    private fun computeFor(ctx: Context, dayOffset: Int): Times {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, dayOffset)
        val tz = c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)
        return compute(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH),
            Prefs.lat(ctx).toDouble(),
            Prefs.lon(ctx).toDouble(),
            tz / 3600000.0
        )
    }

    fun today(ctx: Context): Times = computeFor(ctx, 0)

    fun tomorrow(ctx: Context): Times = computeFor(ctx, 1)

    fun minutesFor(t: Times, prayer: String): Int = when (prayer) {
        FAJR -> t.fajr
        DHUHR -> t.dhuhr
        ASR -> t.asr
        MAGHRIB -> t.maghrib
        else -> t.isha
    }

    fun format(minutes: Int): String {
        val h24 = (minutes / 60) % 24
        val m = minutes % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        val period = if (h24 < 12) "ص" else "م"
        val ms = if (m < 10) "0$m" else "$m"
        return "$h12:$ms $period"
    }
}
