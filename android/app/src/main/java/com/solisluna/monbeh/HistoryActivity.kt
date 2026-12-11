package com.solisluna.monbeh

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class HistoryActivity : AppCompatActivity() {

    private lateinit var box: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        box = findViewById(R.id.historyContainer)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        box.removeAllViews()
        val all = AlarmStore.load(this).sortedByDescending { it.triggerAt }
        if (all.isEmpty()) {
            box.addView(Ui.text(this, "مفيش أوامر محفوظة لسه.", 15f, Ui.color(this, R.color.muted)))
            return
        }
        for (a in all) {
            val c = Ui.card(this)
            val status = when (a.status) {
                AlarmItem.STATUS_PENDING -> "منتظر"
                AlarmItem.STATUS_FIRED -> "رن"
                else -> "اتلغى"
            }
            val color = when (a.status) {
                AlarmItem.STATUS_PENDING -> Ui.color(this, R.color.accent)
                else -> Ui.color(this, R.color.muted)
            }
            c.addView(Ui.text(this, TimeFmt.describe(a.triggerAt) + "  ·  " + status, 15f, color, true))
            c.addView(Ui.text(this, "الرسالة: " + a.message, 14f, Ui.color(this, R.color.text)))
            if (a.raw.isNotBlank()) {
                c.addView(Ui.text(this, "الأمر: " + a.raw, 13f, Ui.color(this, R.color.muted)))
            }
            if (a.status == AlarmItem.STATUS_PENDING) {
                val r = Ui.row(this)
                r.addView(Ui.chip(this, "إلغاء", Ui.color(this, R.color.muted)) {
                    AlarmScheduler.cancel(this, a.id)
                    AlarmStore.setStatus(this, a.id, AlarmItem.STATUS_CANCELED)
                    render()
                })
                c.addView(r)
            }
            box.addView(c)
        }
    }
}
