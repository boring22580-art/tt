package com.solisluna.monbeh

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var chat: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var alarmsBox: LinearLayout

    private class Pending(
        var triggerAt: Long,
        var message: String,
        var raw: String,
        var songUri: String?,
        var mediaUri: String?,
        val whenView: TextView,
        val songView: TextView,
        val mediaView: TextView,
        val card: LinearLayout
    )

    private var songTarget: Pending? = null
    private var mediaTarget: Pending? = null

    private val pickSong = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val t = songTarget
        songTarget = null
        if (uri != null && t != null) {
            takePermission(uri)
            t.songUri = uri.toString()
            t.songView.text = "الأغنية: " + MediaHelper.displayName(this, uri)
        }
    }

    private val pickMedia = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val t = mediaTarget
        mediaTarget = null
        if (uri != null && t != null) {
            takePermission(uri)
            t.mediaUri = uri.toString()
            t.mediaView.text = "شاشة الرنين: " + MediaHelper.displayName(this, uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL

        chat = findViewById(R.id.chatContainer)
        scroll = findViewById(R.id.chatScroll)
        input = findViewById(R.id.input)

        alarmsBox = LinearLayout(this)
        alarmsBox.orientation = LinearLayout.VERTICAL
        alarmsBox.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        chat.addView(alarmsBox)

        findViewById<View>(R.id.btnSend).setOnClickListener { onSend() }
        findViewById<View>(R.id.btnHistory).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnNavQuran).setOnClickListener {
            startActivity(Intent(this, QuranActivity::class.java))
        }
        findViewById<View>(R.id.btnNavAdhkar).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java))
        }
        findViewById<View>(R.id.btnNavPrayer).setOnClickListener {
            startActivity(Intent(this, PrayerActivity::class.java))
        }

        RingService.ensureChannel(this)
        refreshAlarms()

        if (savedInstanceState == null) {
            addBubble("اكتب أمرك زي: «صحيني بكرا الساعة ١٠ عشان عندي مذاكرة» أو «صحيني بعد ساعتين» أو «صحيني يوم الجمعة ٧ الصبح».", false)
            addBubble("هقرا الرسالة بصوت عالي وأكررها لحد ما تقفل المنبه.", false)
        }

        Handler(Looper.getMainLooper()).postDelayed({ askPermissions() }, 700)
    }

    override fun onResume() {
        super.onResume()
        refreshAlarms()
    }

    private fun onSend() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")
        addBubble(text, true)
        showParsed(CommandParser.parse(text), text)
    }

    private fun showParsed(parsed: CommandParser.Parsed, raw: String) {
        val card = Ui.card(this)

        val whenView = Ui.text(
            this,
            "هصحيك " + TimeFmt.describe(parsed.triggerAt),
            17f,
            Ui.color(this, R.color.text),
            true
        )
        card.addView(whenView)

        val relView = Ui.text(this, TimeFmt.relative(parsed.triggerAt), 13f, Ui.color(this, R.color.muted))
        card.addView(relView)

        if (!parsed.timeFound) {
            card.addView(
                Ui.text(
                    this,
                    "مش لاقي وقت في كلامك، حطيت ٨ الصبح بكرة. عدّله من «الوقت».",
                    13f,
                    Ui.color(this, R.color.accent)
                )
            )
        }

        card.addView(Ui.text(this, "هقولك: " + parsed.message, 15f, Ui.color(this, R.color.text)))

        val songView = Ui.text(this, "الأغنية: حسب الإعدادات", 13f, Ui.color(this, R.color.muted))
        card.addView(songView)
        val mediaView = Ui.text(this, "شاشة الرنين: حسب الإعدادات", 13f, Ui.color(this, R.color.muted))
        card.addView(mediaView)

        val state = Pending(parsed.triggerAt, parsed.message, raw, null, null, whenView, songView, mediaView, card)

        val row = Ui.row(this)
        val confirm = Ui.chip(this, "ثبّت المنبه", Ui.color(this, R.color.accent)) { confirmAlarm(state) }
        confirm.setTypeface(confirm.typeface, Typeface.BOLD)
        val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        confirm.layoutParams = lp
        row.addView(confirm)
        row.addView(Ui.chip(this, "الوقت", Ui.color(this, R.color.text)) { pickTime(state) })
        row.addView(Ui.chip(this, "التاريخ", Ui.color(this, R.color.text)) { pickDate(state) })
        card.addView(row)

        val row2 = Ui.row(this)
        row2.addView(Ui.chip(this, "أغنية", Ui.color(this, R.color.text)) {
            songTarget = state
            pickSong.launch(arrayOf("audio/*"))
        })
        row2.addView(Ui.chip(this, "صورة/فيديو", Ui.color(this, R.color.text)) {
            mediaTarget = state
            pickMedia.launch(arrayOf("image/*", "video/*"))
        })
        card.addView(row2)

        chat.addView(card)
        scrollDown()
    }

    private fun confirmAlarm(state: Pending) {
        if (state.triggerAt <= System.currentTimeMillis() + 5000L) {
            addBubble("الوقت ده عدّى، اختار وقت جديد الأول.", false)
            pickTime(state)
            return
        }
        val item = AlarmStore.add(this, state.triggerAt, state.message, state.raw, state.songUri, state.mediaUri)
        AlarmScheduler.schedule(this, item)
        state.card.alpha = 0.55f
        addBubble("تم. هصحيك " + TimeFmt.describe(item.triggerAt) + "\n" + TimeFmt.relative(item.triggerAt), false)
        refreshAlarms()
        if (!AlarmScheduler.canScheduleExact(this)) {
            addBubble("محتاج إذن «المنبهات الدقيقة» من الإعدادات عشان المنبه يرن في الميعاد بالظبط.", false)
        }
    }

    private fun pickTime(state: Pending) {
        val cal = Calendar.getInstance()
        cal.timeInMillis = state.triggerAt
        TimePickerDialog(
            this,
            { _, h, m ->
                val c = Calendar.getInstance()
                c.timeInMillis = state.triggerAt
                c.set(Calendar.HOUR_OF_DAY, h)
                c.set(Calendar.MINUTE, m)
                c.set(Calendar.SECOND, 0)
                c.set(Calendar.MILLISECOND, 0)
                if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
                state.triggerAt = c.timeInMillis
                state.whenView.text = "هصحيك " + TimeFmt.describe(state.triggerAt)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun pickDate(state: Pending) {
        val cal = Calendar.getInstance()
        cal.timeInMillis = state.triggerAt
        DatePickerDialog(
            this,
            { _, y, mo, d ->
                val c = Calendar.getInstance()
                c.timeInMillis = state.triggerAt
                c.set(Calendar.YEAR, y)
                c.set(Calendar.MONTH, mo)
                c.set(Calendar.DAY_OF_MONTH, d)
                if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
                state.triggerAt = c.timeInMillis
                state.whenView.text = "هصحيك " + TimeFmt.describe(state.triggerAt)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun refreshAlarms() {
        alarmsBox.removeAllViews()
        val now = System.currentTimeMillis()
        val list = AlarmStore.pending(this).filter { it.triggerAt > now - 60000L }
        if (list.isEmpty()) return
        alarmsBox.addView(Ui.text(this, "منبهاتك الجاية", 13f, Ui.color(this, R.color.muted)))
        for (a in list) {
            val c = Ui.card(this)
            c.addView(
                Ui.text(
                    this,
                    TimeFmt.describe(a.triggerAt) + "  ·  " + TimeFmt.relative(a.triggerAt),
                    16f,
                    Ui.color(this, R.color.accent),
                    true
                )
            )
            c.addView(Ui.text(this, a.message, 14f, Ui.color(this, R.color.text)))
            val r = Ui.row(this)
            r.addView(Ui.chip(this, "حذف", Ui.color(this, R.color.muted)) {
                AlarmScheduler.cancel(this, a.id)
                AlarmStore.setStatus(this, a.id, AlarmItem.STATUS_CANCELED)
                refreshAlarms()
            })
            c.addView(r)
            alarmsBox.addView(c)
        }
    }

    private fun addBubble(text: String, mine: Boolean) {
        chat.addView(Ui.bubble(this, text, mine))
        scrollDown()
    }

    private fun scrollDown() {
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun takePermission(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
        }
    }

    private fun askPermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AlarmScheduler.canScheduleExact(this)) {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            } catch (e: Exception) {
            }
        }
    }
}
