package com.solisluna.monbeh

import android.content.Context
import org.json.JSONArray

object QuranPages {
    const val TOTAL = 604

    data class Range(val surah: Int, val from: Int, val to: Int)

    private var cache: Map<Int, List<Range>>? = null

    fun all(ctx: Context): Map<Int, List<Range>> {
        cache?.let { return it }
        val map = HashMap<Int, List<Range>>()
        try {
            val txt = ctx.assets.open("quran/pages.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(txt)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val n = o.getInt("n")
                val r = o.getJSONArray("r")
                val list = ArrayList<Range>()
                for (j in 0 until r.length()) {
                    val e = r.getJSONArray(j)
                    list.add(Range(e.getInt(0), e.getInt(1), e.getInt(2)))
                }
                map[n] = list
            }
        } catch (e: Exception) {
        }
        cache = map
        return map
    }

    fun ranges(ctx: Context, page: Int): List<Range> = all(ctx)[page] ?: emptyList()
}
