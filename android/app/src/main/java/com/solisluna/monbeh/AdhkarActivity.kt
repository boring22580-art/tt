package com.solisluna.monbeh

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray

class AdhkarActivity : AppCompatActivity() {

    data class Item(val text: String, val count: Int)

    data class Category(val title: String, val source: String, val items: List<Item>)

    private lateinit var content: LinearLayout
    private var categories: List<Category> = emptyList()
    private var openCategory = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_page)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        NavBar.bind(this, NavBar.ADHKAR)
        findViewById<TextView>(R.id.pageTitle).text = "الأذكار"
        findViewById<View>(R.id.btnBack).setOnClickListener { back() }
        content = findViewById(R.id.pageContent)
        categories = load()
        render()
    }

    override fun onBackPressed() {
        back()
    }

    private fun back() {
        if (openCategory >= 0) {
            openCategory = -1
            render()
        } else {
            finish()
        }
    }

    private fun load(): List<Category> {
        val out = ArrayList<Category>()
        try {
            val txt = assets.open("adhkar.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(txt)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val items = ArrayList<Item>()
                val ia = o.getJSONArray("items")
                for (j in 0 until ia.length()) {
                    val io = ia.getJSONObject(j)
                    items.add(Item(io.getString("text"), io.optInt("count", 1)))
                }
                out.add(Category(o.getString("title"), o.optString("source", ""), items))
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun render() {
        content.removeAllViews()

        if (openCategory < 0) {
            val total = categories.sumOf { it.items.size }
            content.addView(
                Ui.text(
                    this,
                    ArabicDigits.of(categories.size) + " باب · " + ArabicDigits.of(total) + " ذكر",
                    13f,
                    Ui.color(this, R.color.muted)
                )
            )
            content.addView(
                Ui.text(
                    this,
                    "المصدر: حصن المسلم من أذكار الكتاب والسنة — سعيد بن علي بن وهف القحطاني",
                    12f,
                    Ui.color(this, R.color.muted)
                )
            )

            val durCard = Ui.card(this)
            durCard.addView(Ui.text(this, "مدة الجلسة", 15f, Ui.color(this, R.color.accent), true))
            val durRow = Ui.row(this)
            val minutes = Prefs.adhkarMinutes(this)
            for (m in listOf(0, 5, 10, 15)) {
                val label = if (m == 0) "بدون وقت" else ArabicDigits.of(m) + " دقيقة"
                val color = if (m == minutes) Ui.color(this, R.color.accent) else Ui.color(this, R.color.text)
                durRow.addView(Ui.chip(this, label, color) {
                    Prefs.setAdhkarMinutes(this, m)
                    render()
                })
            }
            durCard.addView(durRow)
            content.addView(durCard)

            for ((i, c) in categories.withIndex()) {
                val card = LinearLayout(this)
                card.orientation = LinearLayout.VERTICAL
                card.setBackgroundResource(R.drawable.bg_card)
                card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14))
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.topMargin = Ui.dp(this, 8)
                card.layoutParams = lp
                card.addView(Ui.text(this, c.title, 17f, Ui.color(this, R.color.text), true))
                card.addView(
                    Ui.text(
                        this,
                        ArabicDigits.of(c.items.size) + " ذكر · دوس تفتح",
                        12f,
                        Ui.color(this, R.color.muted)
                    )
                )
                card.isClickable = true
                card.setOnClickListener {
                    openCategory = i
                    render()
                }
                content.addView(card)
            }
            return
        }

        val cat = categories[openCategory]
        content.addView(Ui.text(this, cat.title, 18f, Ui.color(this, R.color.accent), true))
        if (cat.source.isNotBlank()) {
            content.addView(Ui.text(this, cat.source, 11f, Ui.color(this, R.color.muted)))
        }
        val backRow = Ui.row(this)
        backRow.addView(Ui.chip(this, "رجوع للأبواب", Ui.color(this, R.color.text)) {
            openCategory = -1
            render()
        })
        content.addView(backRow)

        for (item in cat.items) {
            val card = Ui.card(this)
            card.addView(Ui.text(this, item.text, 17f, Ui.color(this, R.color.text)))
            val row = Ui.row(this)
            row.addView(Ui.chip(this, "ابدأ العدّ · " + ArabicDigits.of(item.count), Ui.color(this, R.color.accent)) {
                start(item, cat.title)
            })
            card.addView(row)
            content.addView(card)
        }
    }

    private fun start(item: Item, title: String) {
        val i = Intent(this, AdhkarSessionActivity::class.java)
        i.putExtra("title", title)
        i.putExtra("text", item.text)
        i.putExtra("target", item.count)
        i.putExtra("minutes", Prefs.adhkarMinutes(this))
        startActivity(i)
    }
}
