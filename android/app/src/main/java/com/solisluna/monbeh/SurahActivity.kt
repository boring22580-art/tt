package com.solisluna.monbeh

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SurahActivity : AppCompatActivity() {

    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private var surah = 1
    private var startAyah = 0
    private val views = ArrayList<TextView>()
    private var marked: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_page)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        surah = intent.getIntExtra("surah", 1)
        startAyah = intent.getIntExtra("ayah", 0)
        val name = QuranData.surah(this, surah)?.name ?: ("سورة " + ArabicDigits.of(surah))
        findViewById<TextView>(R.id.pageTitle).text = name
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        content = findViewById(R.id.pageContent)
        scroll = findViewById(R.id.pageScroll)
        render()
        if (startAyah > 1) {
            scroll.post { scrollToAyah(startAyah) }
        }
    }

    private fun render() {
        content.removeAllViews()
        views.clear()

        if (surah != 1 && surah != 9) {
            val b = Ui.text(this, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 21f, Ui.color(this, R.color.accent))
            b.gravity = Gravity.CENTER
            b.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 12))
            content.addView(b)
        }

        val ayat = QuranData.ayat(this, surah)
        val savedAyah = if (Prefs.quranSurah(this) == surah) Prefs.quranAyah(this) else 0

        for ((i, t) in ayat.withIndex()) {
            val tv = TextView(this)
            tv.text = t + " ﴿" + ArabicDigits.of(i + 1) + "﴾"
            tv.textSize = 23f
            tv.setTextColor(Ui.color(this, R.color.text))
            tv.gravity = Gravity.RIGHT
            tv.textDirection = View.TEXT_DIRECTION_RTL
            tv.setLineSpacing(Ui.dp(this, 12).toFloat(), 1f)
            tv.setPadding(Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = Ui.dp(this, 4)
            tv.layoutParams = lp
            val ayahNo = i + 1
            tv.setOnClickListener { mark(ayahNo, tv) }
            if (ayahNo == savedAyah) {
                tv.setBackgroundResource(R.drawable.bg_card)
                marked = tv
            }
            content.addView(tv)
            views.add(tv)
        }

        content.addView(
            Ui.text(
                this,
                "دوس على أي آية عشان تحفظ وقفتك عندها.",
                12f,
                Ui.color(this, R.color.muted)
            )
        )
    }

    private fun mark(ayah: Int, tv: TextView) {
        Prefs.setQuranPosition(this, surah, ayah)
        marked?.setBackgroundColor(Color.TRANSPARENT)
        tv.setBackgroundResource(R.drawable.bg_card)
        marked = tv
        val name = QuranData.surah(this, surah)?.name ?: ("سورة " + ArabicDigits.of(surah))
        Toast.makeText(this, "وقفتك: $name · آية " + ArabicDigits.of(ayah), Toast.LENGTH_SHORT).show()
    }

    private fun scrollToAyah(ayah: Int) {
        val v = views.getOrNull(ayah - 1) ?: return
        scroll.smoothScrollTo(0, v.top)
    }
}
