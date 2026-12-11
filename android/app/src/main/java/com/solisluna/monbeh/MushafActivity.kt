package com.solisluna.monbeh

import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.Layout
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MushafActivity : AppCompatActivity() {

    private var page = 1
    private lateinit var pageText: TextView
    private lateinit var pageNumber: TextView
    private lateinit var titleView: TextView
    private lateinit var scroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mushaf)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        NavBar.bind(this, NavBar.QURAN)

        pageText = findViewById(R.id.pageText)
        pageNumber = findViewById(R.id.pageNumber)
        titleView = findViewById(R.id.mushafTitle)
        scroll = findViewById(R.id.pageScroll)

        page = intent.getIntExtra("page", Prefs.quranPage(this)).coerceIn(1, QuranPages.TOTAL)
        if (page <= 0) page = 1

        findViewById<View>(R.id.btnSurahIndex).setOnClickListener {
            startActivity(Intent(this, QuranActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.btnPrevPage).setOnClickListener {
            if (page > 1) {
                page -= 1
                render()
            } else {
                Toast.makeText(this, "دي أول صفحة", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.btnNextPage).setOnClickListener {
            if (page < QuranPages.TOTAL) {
                page += 1
                render()
            } else {
                Toast.makeText(this, "دي آخر صفحة", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.btnMarkHere).setOnClickListener { markHere() }

        render()
    }

    private fun render() {
        val accent = Ui.color(this, R.color.accent)
        val sb = SpannableStringBuilder()
        val ranges = QuranPages.ranges(this, page)
        var heading = ""

        for (r in ranges) {
            val surah = QuranData.surah(this, r.surah)
            if (r.from == 1) {
                heading = surah?.name ?: ("سورة " + ArabicDigits.of(r.surah))
                sb.append("\n")
                val header = SpannableString(heading + "\n")
                header.setSpan(StyleSpan(Typeface.BOLD), 0, header.length, 0)
                header.setSpan(ForegroundColorSpan(accent), 0, header.length, 0)
                sb.append(header)
                if (r.surah != 1 && r.surah != 9) {
                    val b = SpannableString("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\n")
                    b.setSpan(ForegroundColorSpan(accent), 0, b.length, 0)
                    sb.append(b)
                }
            }
            val ayat = QuranData.ayat(this, r.surah)
            for (i in r.from..r.to) {
                val text = ayat.getOrNull(i - 1) ?: continue
                sb.append(text)
                val marker = " ۝" + ArabicDigits.of(i) + " "
                val ms = SpannableString(marker)
                ms.setSpan(ForegroundColorSpan(accent), 0, ms.length, 0)
                ms.setSpan(StyleSpan(Typeface.BOLD), 0, ms.length, 0)
                sb.append(ms)
            }
        }

        pageText.text = sb
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pageText.justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
        }
        titleView.text = heading.ifEmpty { "القرآن الكريم" }
        pageNumber.text = "صفحة " + ArabicDigits.of(page) + " من " + ArabicDigits.of(QuranPages.TOTAL)
        scroll.post { scroll.scrollTo(0, 0) }
    }

    private fun markHere() {
        val ranges = QuranPages.ranges(this, page)
        val first = ranges.firstOrNull()
        val surah = first?.surah ?: 1
        val ayah = first?.from ?: 1
        Prefs.setQuranPosition(this, surah, ayah)
        Prefs.setQuranPage(this, page)
        val name = QuranData.surah(this, surah)?.name ?: ("سورة " + ArabicDigits.of(surah))
        Toast.makeText(this, "حفظت وقفتك: $name · صفحة " + ArabicDigits.of(page), Toast.LENGTH_LONG).show()
    }
}
