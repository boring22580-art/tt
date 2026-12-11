package com.solisluna.monbeh

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AdhkarSessionActivity : AppCompatActivity() {

    private var count = 0
    private var target = 0
    private var totalSeconds = 0
    private var remaining = 0
    private var done = false
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var tvCount: TextView
    private lateinit var tvTime: TextView
    private lateinit var tvHint: TextView
    private lateinit var btnTap: TextView

    private val tick = object : Runnable {
        override fun run() {
            if (done) return
            remaining -= 1
            updateTime()
            if (remaining <= 0) {
                finishSession()
            } else {
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_page)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val text = intent.getStringExtra("text") ?: "سُبْحَانَ الله"
        val title = intent.getStringExtra("title") ?: "ذكر"
        target = intent.getIntExtra("target", 0)
        val minutes = intent.getIntExtra("minutes", 0)
        totalSeconds = minutes * 60
        remaining = totalSeconds

        findViewById<TextView>(R.id.pageTitle).text = title
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val content = findViewById<LinearLayout>(R.id.pageContent)
        content.addView(
            Ui.text(
                this,
                if (target > 0) "الهدف: " + ArabicDigits.of(target) else "من غير عدد محدد",
                13f,
                Ui.color(this, R.color.muted)
            )
        )

        tvTime = Ui.text(this, "", 15f, Ui.color(this, R.color.accent), true)
        tvTime.gravity = Gravity.CENTER
        tvTime.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8))
        content.addView(tvTime)

        val dhikr = Ui.text(this, text, 30f, Ui.color(this, R.color.text), true)
        dhikr.gravity = Gravity.CENTER
        dhikr.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 24))
        content.addView(dhikr)

        tvCount = Ui.text(this, ArabicDigits.of(0), 48f, Ui.color(this, R.color.accent), true)
        tvCount.gravity = Gravity.CENTER
        content.addView(tvCount)

        btnTap = Ui.text(this, "دوس هنا", 22f, Ui.color(this, R.color.text), true)
        btnTap.gravity = Gravity.CENTER
        btnTap.setBackgroundResource(R.drawable.bg_card)
        btnTap.setPadding(0, Ui.dp(this, 34), 0, Ui.dp(this, 34))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = Ui.dp(this, 18)
        btnTap.layoutParams = lp
        btnTap.isClickable = true
        btnTap.setOnClickListener { onTap() }
        content.addView(btnTap)

        tvHint = Ui.text(this, "", 13f, Ui.color(this, R.color.muted))
        tvHint.gravity = Gravity.CENTER
        tvHint.setPadding(0, Ui.dp(this, 16), 0, 0)
        content.addView(tvHint)

        updateTime()
        if (totalSeconds > 0) handler.postDelayed(tick, 1000)
        if (totalSeconds == 0 && target == 0) tvHint.text = "من غير وقت ولا عدد."
    }

    private fun onTap() {
        if (done) {
            finish()
            return
        }
        count += 1
        tvCount.text = ArabicDigits.of(count)
        try {
            btnTap.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        } catch (e: Exception) {
        }
        if (target > 0 && count >= target) {
            finishSession()
        }
    }

    private fun updateTime() {
        if (totalSeconds <= 0) {
            tvTime.text = "من غير وقت محدد"
            return
        }
        val r = if (remaining < 0) 0 else remaining
        val m = r / 60
        val s = r % 60
        val ss = if (s < 10) "0$s" else "$s"
        tvTime.text = "فاضل " + ArabicDigits.of(m) + ":" + ArabicDigits.of(ss)
    }

    private fun finishSession() {
        if (done) return
        done = true
        handler.removeCallbacksAndMessages(null)
        btnTap.text = "خلصت"
        tvHint.text = "تم. عددك: " + ArabicDigits.of(count)
        tvTime.text = "خلصت المدة"
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
