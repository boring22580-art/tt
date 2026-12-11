package com.solisluna.monbeh

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class QuranActivity : AppCompatActivity() {

    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_page)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        NavBar.bind(this, NavBar.QURAN)
        findViewById<TextView>(R.id.pageTitle).text = "القرآن الكريم"
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        content = findViewById(R.id.pageContent)
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        content.removeAllViews()

        val total = QuranData.totalAyat(this)
        content.addView(
            Ui.text(
                this,
                "١١٤ سورة · " + ArabicDigits.of(total) + " آية · " +
                    ArabicDigits.of(QuranPages.TOTAL) + " صفحة مصحف · النص على التليفون",
                12f,
                Ui.color(this, R.color.muted)
            )
        )

        val savedPage = Prefs.quranPage(this)
        if (savedPage > 0) {
            val name = QuranData.surah(this, Prefs.quranSurah(this))?.name ?: ""
            val card = Ui.card(this)
            card.addView(Ui.text(this, "وقفتك", 13f, Ui.color(this, R.color.muted)))
            card.addView(
                Ui.text(
                    this,
                    name + " · صفحة " + ArabicDigits.of(savedPage),
                    17f,
                    Ui.color(this, R.color.accent),
                    true
                )
            )
            val row = Ui.row(this)
            row.addView(Ui.chip(this, "كمّل القراءة", Ui.color(this, R.color.text)) { openPage(savedPage) })
            card.addView(row)
            content.addView(card)
        }

        val open = Ui.card(this)
        open.addView(Ui.text(this, "اقرأ بالمصحف", 16f, Ui.color(this, R.color.accent), true))
        open.addView(Ui.text(this, "صفحات مصحف بخط عثماني وأرقام الآيات.", 12f, Ui.color(this, R.color.muted)))
        val openRow = Ui.row(this)
        openRow.addView(Ui.chip(this, "افتح المصحف", Ui.color(this, R.color.text)) { openPage(if (savedPage > 0) savedPage else 1) })
        open.addView(openRow)
        content.addView(open)

        val remCard = Ui.card(this)
        remCard.addView(Ui.text(this, "فكرني أكمل القراءة", 16f, Ui.color(this, R.color.accent), true))
        remCard.addView(
            Ui.text(
                this,
                "اكتب الوقت، مثال: بكرة ٧ الصبح، أو بعد ساعتين، أو الجمعة ٩ بالليل",
                12f,
                Ui.color(this, R.color.muted)
            )
        )
        val input = EditText(this)
        input.hint = "بكرة ٧ الصبح"
        input.setTextColor(Ui.color(this, R.color.text))
        input.setHintTextColor(Ui.color(this, R.color.muted))
        input.textSize = 15f
        remCard.addView(input)
        val remRow = Ui.row(this)
        remRow.addView(Ui.chip(this, "ظبط التذكير", Ui.color(this, R.color.text)) {
            scheduleReminder(input.text.toString())
        })
        remCard.addView(remRow)
        content.addView(remCard)

        content.addView(Ui.text(this, "السور", 16f, Ui.color(this, R.color.accent), true))

        for (su in QuranData.surahs(this)) {
            val item = LinearLayout(this)
            item.orientation = LinearLayout.HORIZONTAL
            item.gravity = Gravity.CENTER_VERTICAL
            item.setPadding(Ui.dp(this, 12), Ui.dp(this, 13), Ui.dp(this, 12), Ui.dp(this, 13))
            item.setBackgroundResource(R.drawable.bg_card)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = Ui.dp(this, 6)
            item.layoutParams = lp

            val num = Ui.text(this, ArabicDigits.of(su.n), 14f, Ui.color(this, R.color.muted))
            num.width = Ui.dp(this, 36)
            item.addView(num)

            val name = Ui.text(this, su.name, 17f, Ui.color(this, R.color.text), true)
            name.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            item.addView(name)

            item.addView(
                Ui.text(
                    this,
                    ArabicDigits.of(su.count) + " آية · ص " + ArabicDigits.of(su.page),
                    11f,
                    Ui.color(this, R.color.muted)
                )
            )
            item.isClickable = true
            item.setOnClickListener { openPage(su.page) }
            content.addView(item)
        }
    }

    private fun openPage(page: Int) {
        val i = Intent(this, MushafActivity::class.java)
        i.putExtra("page", page)
        startActivity(i)
        finish()
    }

    private fun readingText(): String {
        val s = Prefs.quranSurah(this)
        val p = Prefs.quranPage(this)
        return if (s > 0 && p > 0) {
            val name = QuranData.surah(this, s)?.name ?: ("سورة " + ArabicDigits.of(s))
            "كمّل قراءتك من $name — صفحة " + ArabicDigits.of(p)
        } else {
            "كمّل قراءتك من القرآن"
        }
    }

    private fun scheduleReminder(text: String) {
        if (text.isBlank()) {
            Toast.makeText(this, "اكتب الوقت الأول، مثال: بكرة ٧ الصبح", Toast.LENGTH_SHORT).show()
            return
        }
        val parsed = CommandParser.parse(text)
        if (!parsed.timeFound) {
            Toast.makeText(this, "مش لاقي وقت واضح، اكتب مثلًا: بكرة ٧ الصبح", Toast.LENGTH_LONG).show()
            return
        }
        confirm(parsed.triggerAt, readingText())
    }

    private fun confirm(at: Long, message: String) {
        AlertDialog.Builder(this)
            .setTitle("تذكير القراءة")
            .setMessage("هفكرك " + TimeFmt.describe(at) + "\n\nالرسالة: " + message)
            .setPositiveButton("تمام") { _, _ ->
                val item = AlarmStore.add(this, at, message, "تذكير قراءة", null, null)
                AlarmScheduler.schedule(this, item)
                Prefs.setLastAlarmId(this, item.id)
                Toast.makeText(this, "تم. هفكرك " + TimeFmt.describe(at), Toast.LENGTH_LONG).show()
            }
            .setNeutralButton("عدّل الوقت") { _, _ ->
                val cal = Calendar.getInstance()
                cal.timeInMillis = at
                android.app.TimePickerDialog(
                    this,
                    { _, h, m ->
                        val c = Calendar.getInstance()
                        c.timeInMillis = at
                        c.set(Calendar.HOUR_OF_DAY, h)
                        c.set(Calendar.MINUTE, m)
                        c.set(Calendar.SECOND, 0)
                        c.set(Calendar.MILLISECOND, 0)
                        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
                        confirm(c.timeInMillis, message)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
