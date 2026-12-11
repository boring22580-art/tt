package com.solisluna.monbeh

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AdhkarActivity : AppCompatActivity() {

    private lateinit var content: LinearLayout
    private var selected = 0
    private var minutesField: EditText? = null
    private var countField: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_page)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        findViewById<TextView>(R.id.pageTitle).text = "الأذكار"
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        content = findViewById(R.id.pageContent)
        render()
    }

    private fun render() {
        content.removeAllViews()

        content.addView(
            Ui.text(
                this,
                "اختار الذكر، حدد المدة والعدد، والتطبيق هيمشي معاك بالعد.",
                13f,
                Ui.color(this, R.color.muted)
            )
        )

        for ((i, item) in Adhkar.items.withIndex()) {
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setBackgroundResource(R.drawable.bg_card)
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = Ui.dp(this, 8)
            card.layoutParams = lp

            val color = if (i == selected) Ui.color(this, R.color.accent) else Ui.color(this, R.color.text)
            card.addView(Ui.text(this, item.text, 20f, color, true))
            card.addView(Ui.text(this, item.title, 12f, Ui.color(this, R.color.muted)))
            card.isClickable = true
            card.setOnClickListener {
                selected = i
                val m = minutesField?.text?.toString()?.toIntOrNull() ?: 5
                val c = countField?.text?.toString()?.toIntOrNull() ?: Adhkar.items[selected].defaultCount
                minutesField = null
                countField = null
                render()
                minutesField?.setText(m.toString())
                countField?.setText(c.toString())
            }
            content.addView(card)
        }

        val settingsCard = Ui.card(this)
        settingsCard.addView(Ui.text(this, "المدة والعدد", 16f, Ui.color(this, R.color.accent), true))

        settingsCard.addView(Ui.text(this, "المدة بالدقايق", 12f, Ui.color(this, R.color.muted)))
        val mf = EditText(this)
        mf.inputType = InputType.TYPE_CLASS_NUMBER
        mf.setText("5")
        mf.setTextColor(Ui.color(this, R.color.text))
        mf.textSize = 15f
        minutesField = mf
        settingsCard.addView(mf)

        settingsCard.addView(Ui.text(this, "العدد المطلوب (اختياري)", 12f, Ui.color(this, R.color.muted)))
        val cf = EditText(this)
        cf.inputType = InputType.TYPE_CLASS_NUMBER
        cf.setText(Adhkar.items[selected].defaultCount.toString())
        cf.setTextColor(Ui.color(this, R.color.text))
        cf.textSize = 15f
        countField = cf
        settingsCard.addView(cf)

        val row = Ui.row(this)
        row.addView(Ui.chip(this, "ابدأ", Ui.color(this, R.color.text)) { start() })
        settingsCard.addView(row)
        content.addView(settingsCard)
    }

    private fun start() {
        val minutes = minutesField?.text?.toString()?.toIntOrNull() ?: 0
        val target = countField?.text?.toString()?.toIntOrNull() ?: 0
        if (minutes <= 0 && target <= 0) {
            Toast.makeText(this, "حدد مدة أو عدد الأول", Toast.LENGTH_SHORT).show()
            return
        }
        val item = Adhkar.items[selected]
        val i = Intent(this, AdhkarSessionActivity::class.java)
        i.putExtra("title", item.title)
        i.putExtra("text", item.text)
        i.putExtra("minutes", minutes)
        i.putExtra("target", target)
        startActivity(i)
    }
}
