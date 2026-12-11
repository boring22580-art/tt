package com.solisluna.monbeh

import android.content.Context

object Prefs {
    private const val FILE = "monbeh_prefs"

    const val MODE_TTS = "tts"
    const val MODE_SONG = "song"
    const val MODE_BOTH = "both"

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
}
