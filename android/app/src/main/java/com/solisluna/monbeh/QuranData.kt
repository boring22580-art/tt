package com.solisluna.monbeh

import android.content.Context
import org.json.JSONArray
import java.util.Locale

object QuranData {

    data class Surah(val n: Int, val name: String, val count: Int, val place: String, val page: Int)

    private var cached: List<Surah>? = null

    fun surahs(ctx: Context): List<Surah> {
        cached?.let { return it }
        val list = ArrayList<Surah>()
        try {
            val txt = ctx.assets.open("quran/surahs.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(txt)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Surah(
                        o.getInt("n"),
                        o.getString("name"),
                        o.getInt("count"),
                        o.optString("place", ""),
                        o.optInt("page", 1)
                    )
                )
            }
        } catch (e: Exception) {
        }
        cached = list
        return list
    }

    fun surah(ctx: Context, n: Int): Surah? = surahs(ctx).firstOrNull { it.n == n }

    fun ayat(ctx: Context, surah: Int): List<String> {
        return try {
            val name = String.format(Locale.US, "quran/s%03d.txt", surah)
            val txt = ctx.assets.open(name).bufferedReader().use { it.readText() }
            txt.split("\n").filter { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun totalAyat(ctx: Context): Int = surahs(ctx).sumOf { it.count }
}
