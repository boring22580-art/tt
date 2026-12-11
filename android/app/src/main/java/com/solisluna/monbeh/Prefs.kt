package com.solisluna.monbeh

import android.content.Context

object Prefs {
    private const val FILE = "monbeh_prefs"

    const val MODE_TTS = "tts"
    const val MODE_SONG = "song"
    const val MODE_BOTH = "both"

    const val PRAYER_OFF = "off"
    const val PRAYER_NOTIF = "notif"
    const val PRAYER_ALARM = "alarm"

    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun voiceName(ctx: Context): String? = p(ctx).getString("voice", null)

    fun setVoiceName(ctx: Context, v: String?) {
        p(ctx).edit().putString("voice", v).apply()
    }

    fun rate(ctx: Context): Float = p(ctx).getFloat("rate", 0.95f)

    fun setRate(ctx: Context, v: Float) {
        p(ctx).edit().putFloat("rate", v).apply()
    }

    fun mode(ctx: Context): String = p(ctx).getString("mode", MODE_BOTH) ?: MODE_BOTH

    fun setMode(ctx: Context, v: String) {
        p(ctx).edit().putString("mode", v).apply()
    }

    fun songUri(ctx: Context): String? = p(ctx).getString("song", null)

    fun setSongUri(ctx: Context, v: String?) {
        p(ctx).edit().putString("song", v).apply()
    }

    fun songName(ctx: Context): String? = p(ctx).getString("songName", null)

    fun setSongName(ctx: Context, v: String?) {
        p(ctx).edit().putString("songName", v).apply()
    }

    fun mediaUri(ctx: Context): String? = p(ctx).getString("media", null)

    fun setMediaUri(ctx: Context, v: String?) {
        p(ctx).edit().putString("media", v).apply()
    }

    fun mediaName(ctx: Context): String? = p(ctx).getString("mediaName", null)

    fun setMediaName(ctx: Context, v: String?) {
        p(ctx).edit().putString("mediaName", v).apply()
    }

    // ---- notifications master toggle ----
    fun notifications(ctx: Context): Boolean = p(ctx).getBoolean("notifications", true)

    fun setNotifications(ctx: Context, v: Boolean) {
        p(ctx).edit().putBoolean("notifications", v).apply()
    }

    // ---- Quran reading position ----
    fun quranSurah(ctx: Context): Int = p(ctx).getInt("quranSurah", 0)

    fun quranAyah(ctx: Context): Int = p(ctx).getInt("quranAyah", 0)

    fun setQuranPosition(ctx: Context, surah: Int, ayah: Int) {
        p(ctx).edit().putInt("quranSurah", surah).putInt("quranAyah", ayah).apply()
    }

    // ---- prayer location ----
    fun cityName(ctx: Context): String = p(ctx).getString("city", "القاهرة") ?: "القاهرة"

    fun lat(ctx: Context): Float = p(ctx).getFloat("lat", 30.0444f)

    fun lon(ctx: Context): Float = p(ctx).getFloat("lon", 31.2357f)

    fun setLocation(ctx: Context, name: String, lat: Float, lon: Float) {
        p(ctx).edit().putString("city", name).putFloat("lat", lat).putFloat("lon", lon).apply()
    }

    // ---- per-prayer mode: off / notif / alarm ----
    fun prayerMode(ctx: Context, key: String): String =
        p(ctx).getString("prayer_$key", PRAYER_OFF) ?: PRAYER_OFF

    fun setPrayerMode(ctx: Context, key: String, mode: String) {
        p(ctx).edit().putString("prayer_$key", mode).apply()
    }

    fun quranPage(ctx: Context): Int = p(ctx).getInt("quranPage", 0)

    fun setQuranPage(ctx: Context, page: Int) {
        p(ctx).edit().putInt("quranPage", page).apply()
    }

    fun lastAlarmId(ctx: Context): Int = p(ctx).getInt("lastAlarmId", -1)

    fun setLastAlarmId(ctx: Context, id: Int) {
        p(ctx).edit().putInt("lastAlarmId", id).apply()
    }

    fun adhkarMinutes(ctx: Context): Int = p(ctx).getInt("adhkarMinutes", 0)

    fun setAdhkarMinutes(ctx: Context, minutes: Int) {
        p(ctx).edit().putInt("adhkarMinutes", minutes).apply()
    }
}
