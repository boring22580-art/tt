package com.solisluna.monbeh

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat

object Ui {

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun color(ctx: Context, id: Int): Int = ContextCompat.getColor(ctx, id)

    fun text(ctx: Context, s: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val tv = TextView(ctx)
        tv.text = s
        tv.textSize = size
        tv.setTextColor(color)
        if (bold) tv.setTypeface(tv.typeface, Typeface.BOLD)
        return tv
    }

    fun bubble(ctx: Context, s: String, mine: Boolean): TextView {
        val tv = text(ctx, s, 16f, color(ctx, R.color.text))
        tv.setBackgroundResource(if (mine) R.drawable.bg_bubble_me else R.drawable.bg_bubble_app)
        val p = dp(ctx, 14)
        tv.setPadding(p, dp(ctx, 11), p, dp(ctx, 11))
        tv.setLineSpacing(dp(ctx, 4).toFloat(), 1f)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(ctx, 8)
        lp.gravity = if (mine) Gravity.START else Gravity.END
        if (mine) lp.leftMargin = dp(ctx, 30) else lp.rightMargin = dp(ctx, 30)
        tv.layoutParams = lp
        return tv
    }

    fun card(ctx: Context): LinearLayout {
        val ll = LinearLayout(ctx)
        ll.orientation = LinearLayout.VERTICAL
        ll.setBackgroundResource(R.drawable.bg_card)
        val p = dp(ctx, 14)
        ll.setPadding(p, p, p, p)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(ctx, 8)
        ll.layoutParams = lp
        return ll
    }

    fun row(ctx: Context): LinearLayout {
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(ctx, 12)
        r.layoutParams = lp
        return r
    }

    fun chip(ctx: Context, s: String, color: Int, onClick: () -> Unit): TextView {
        val tv = text(ctx, s, 14f, color)
        tv.setBackgroundResource(R.drawable.bg_chip)
        tv.setPadding(dp(ctx, 14), dp(ctx, 9), dp(ctx, 14), dp(ctx, 9))
        tv.gravity = Gravity.CENTER
        tv.isClickable = true
        tv.isFocusable = true
        tv.setOnClickListener { onClick() }
        return tv
    }
}
