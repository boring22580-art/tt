package com.solisluna.monbeh

import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class PrayerActivity : AppCompatActivity() {

    private lateinit var content: LinearLayout

    private data class City(val name: String, val lat: Double, val lon: Double)

    private val cities = listOf(
        City("القاهرة", 30.0444, 31.2357),
        City("الجيزة", 30.0131, 31.2089),
        City("الإسكندرية", 31.2001, 29.9187),
        City("المنصورة", 31.0409, 31.3785),
        City("طنطا", 30.7865, 31.0004),
        City("بورسعيد", 31.2653, 32.3019),
        City("الإسماعيلية", 30.5965, 32.2715),
        City("السويس", 29.9668, 32.5498),
        City("الزقازيق", 30.5877, 31.5020),
        City("دمياط", 31.4165, 31.8133),
        City("بني سويف", 29.0661, 31.0994),
        City("الفيوم", 29.3084, 30.8428),
        City("المنيا", 28.1099, 30.7503),
        City("أسيوط", 27.1809, 31.1837),
        City("سوهاج", 26.5591, 31.6957),
        City("الأقصر", 25.6872, 32.6396),
        City("أسوان", 24.0889, 32.8998),
        City("الغردقة", 27.2579, 33.8116),
        City("شرم الشيخ", 27.9158, 34.3300),
        City("مرسى مطروح", 31.3543, 27.2373),
        City("مكة المكرمة", 21.4225, 39.8262),
        City("المدينة المنورة", 24.4672, 39.6111),
        City("جدة", 21.4858, 39.1925),
        City("الرياض", 24.7136, 46.6753),
        City("عمّان", 31.9454, 35.9284),
        City("دبي", 25.2048, 55.2708)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_page)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        NavBar.bind(this, NavBar.PRAYER)
        findViewById<TextView>(R.id.pageTitle).text = "مواعيد الصلاة"
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        content = findViewById(R.id.pageContent)
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
        PrayerScheduler.rescheduleAll(this)
    }

    private fun render() {
        content.removeAllViews()

        val times = PrayerCalc.today(this)
        content.addView(
            Ui.text(
                this,
                "طريقة الهيئة المصرية العامة للمساحة · محسوبة على التليفون من غير إنترنت",
                12f,
                Ui.color(this, R.color.muted)
            )
        )

        val cityCard = Ui.card(this)
        cityCard.addView(Ui.text(this, "المدينة: " + Prefs.cityName(this), 16f, Ui.color(this, R.color.accent), true))
        val cityRow = Ui.row(this)
        cityRow.addView(Ui.chip(this, "تغيير المدينة", Ui.color(this, R.color.text)) { pickCity() })
        cityCard.addView(cityRow)
        content.addView(cityCard)

        for (p in PrayerCalc.ORDER) {
            val minutes = PrayerCalc.minutesFor(times, p)
            val mode = Prefs.prayerMode(this, p)

            val card = Ui.card(this)
            val top = LinearLayout(this)
            top.orientation = LinearLayout.HORIZONTAL
            top.gravity = Gravity.CENTER_VERTICAL
            val name = Ui.text(this, p, 18f, Ui.color(this, R.color.text), true)
            name.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            top.addView(name)
            top.addView(Ui.text(this, PrayerCalc.format(minutes), 18f, Ui.color(this, R.color.accent), true))
            card.addView(top)

            val row = Ui.row(this)
            val label = when (mode) {
                Prefs.PRAYER_ALARM -> "منبه"
                Prefs.PRAYER_NOTIF -> "إشعار"
                else -> "مقفول"
            }
            row.addView(Ui.chip(this, label, Ui.color(this, R.color.text)) { cycle(p) })
            row.addView(Ui.text(this, "  مقفول / إشعار / منبه", 11f, Ui.color(this, R.color.muted)))
            card.addView(row)
            content.addView(card)
        }

        content.addView(
            Ui.text(
                this,
                "المواعيد محسوبة فلكيًا. لو لقيت فرق دقيقة أو دقيقتين عن مسجدك، اتبع المسجد.",
                12f,
                Ui.color(this, R.color.muted)
            )
        )
    }

    private fun cycle(prayer: String) {
        val current = Prefs.prayerMode(this, prayer)
        val next = when (current) {
            Prefs.PRAYER_OFF -> Prefs.PRAYER_NOTIF
            Prefs.PRAYER_NOTIF -> Prefs.PRAYER_ALARM
            else -> Prefs.PRAYER_OFF
        }
        Prefs.setPrayerMode(this, prayer, next)
        PrayerScheduler.rescheduleAll(this)
        render()
    }

    private fun pickCity() {
        val names = cities.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("اختار المدينة")
            .setItems(names) { _, which ->
                val c = cities[which]
                Prefs.setLocation(this, c.name, c.lat.toFloat(), c.lon.toFloat())
                PrayerScheduler.rescheduleAll(this)
                render()
            }
            .setNeutralButton("إحداثيات يدوية") { _, _ -> manualLocation() }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun manualLocation() {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8))

        val nameField = EditText(this)
        nameField.hint = "اسم المكان"
        nameField.setText(Prefs.cityName(this))
        nameField.setTextColor(Ui.color(this, R.color.text))
        box.addView(nameField)

        val latField = EditText(this)
        latField.hint = "خط العرض (مثال 30.0444)"
        latField.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        latField.setText(Prefs.lat(this).toString())
        latField.setTextColor(Ui.color(this, R.color.text))
        box.addView(latField)

        val lonField = EditText(this)
        lonField.hint = "خط الطول (مثال 31.2357)"
        lonField.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        lonField.setText(Prefs.lon(this).toString())
        lonField.setTextColor(Ui.color(this, R.color.text))
        box.addView(lonField)

        AlertDialog.Builder(this)
            .setTitle("إحداثيات يدوية")
            .setView(box)
            .setPositiveButton("حفظ") { _, _ ->
                val lat = latField.text.toString().toDoubleOrNull() ?: Prefs.lat(this).toDouble()
                val lon = lonField.text.toString().toDoubleOrNull() ?: Prefs.lon(this).toDouble()
                val name = nameField.text.toString().ifBlank { "مكان مخصص" }
                Prefs.setLocation(this, name, lat.toFloat(), lon.toFloat())
                PrayerScheduler.rescheduleAll(this)
                render()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
