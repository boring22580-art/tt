package com.solisluna.monbeh

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AlarmItem(
    val id: Int,
    val triggerAt: Long,
    val message: String,
    val raw: String,
    val songUri: String?,
    val mediaUri: String?,
    val created: Long,
    val status: String
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_FIRED = "fired"
        const val STATUS_CANCELED = "canceled"
    }
}

object AlarmStore {
    private const val FILE = "monbeh_alarms_v1"
    private const val KEY = "alarms"

    fun load(ctx: Context): MutableList<AlarmItem> {
        val raw = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return mutableListOf()
        val out = mutableListOf<AlarmItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    AlarmItem(
                        o.optInt("id"),
                        o.optLong("at"),
                        o.optString("msg"),
                        o.optString("raw"),
                        if (o.isNull("song")) null else o.optString("song"),
                        if (o.isNull("media")) null else o.optString("media"),
                        o.optLong("created"),
                        o.optString("status", AlarmItem.STATUS_PENDING)
                    )
                )
            }
        } catch (e: Exception) {
        }
        out.sortBy { it.triggerAt }
        return out
    }

    fun save(ctx: Context, items: List<AlarmItem>) {
        val arr = JSONArray()
        for (a in items) {
            val o = JSONObject()
            o.put("id", a.id)
            o.put("at", a.triggerAt)
            o.put("msg", a.message)
            o.put("raw", a.raw)
            o.put("song", a.songUri ?: JSONObject.NULL)
            o.put("media", a.mediaUri ?: JSONObject.NULL)
            o.put("created", a.created)
            o.put("status", a.status)
            arr.put(o)
        }
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun add(ctx: Context, at: Long, message: String, raw: String, songUri: String?, mediaUri: String?): AlarmItem {
        val list = load(ctx)
        val id = (list.maxOfOrNull { it.id } ?: 0) + 1
        val item = AlarmItem(id, at, message, raw, songUri, mediaUri, System.currentTimeMillis(), AlarmItem.STATUS_PENDING)
        list.add(item)
        save(ctx, list)
        return item
    }

    fun find(ctx: Context, id: Int): AlarmItem? = load(ctx).firstOrNull { it.id == id }

    fun setStatus(ctx: Context, id: Int, status: String) {
        save(ctx, load(ctx).map { if (it.id == id) it.copy(status = status) else it })
    }

    fun pending(ctx: Context): List<AlarmItem> =
        load(ctx).filter { it.status == AlarmItem.STATUS_PENDING }
}
