package com.solisluna.monbeh

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

object MediaHelper {

    fun isVideo(ctx: Context, uri: Uri): Boolean {
        val type = try {
            ctx.contentResolver.getType(uri)
        } catch (e: Exception) {
            null
        }
        return type != null && type.startsWith("video")
    }

    fun loadBitmap(ctx: Context, uri: Uri, maxSide: Int = 1600): Bitmap? {
        return try {
            val opts = BitmapFactory.Options()
            opts.inJustDecodeBounds = true
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            var longest = maxOf(opts.outWidth, opts.outHeight)
            while (longest / sample > maxSide) sample *= 2
            val opts2 = BitmapFactory.Options()
            opts2.inSampleSize = sample
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts2) }
        } catch (e: Exception) {
            null
        }
    }

    fun displayName(ctx: Context, uri: Uri): String {
        var name = uri.lastPathSegment ?: "ملف"
        try {
            ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (i >= 0) {
                        val v = c.getString(i)
                        if (!v.isNullOrBlank()) name = v
                    }
                }
            }
        } catch (e: Exception) {
        }
        return name
    }
}
