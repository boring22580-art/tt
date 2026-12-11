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

    private class Draft(
        var triggerAt: Long,
        var message: String,
        var raw: String,
        var songUri: String?,
        var mediaUri: String?,
        var replaceLast: Boolean,
        val whenView: TextView,
        val noteView: TextView,
        val card: LinearLayout
    )

    private var songTarget: Draft? = null
    private var mediaTarget: Draft? = null

    private val pickSong = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val t = songTarget
        songTarget = null
        if (uri != null && t != null) {
            takePermission(uri)
            t.songUri = uri.toString()
            t.noteView.text = "الأغنية: " + MediaHelper.displayName(this, uri)
        }
    }

    private val pickMedia = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val t = mediaTarget
        mediaTarget = null
        if (uri != null && t != null) {
            takePermission(uri)
            t.mediaUri = uri.toString()
            t.noteView.text = "شاشة الرنين: " + MediaHelper.displayName(this, uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL
        NavBar.bind(this, NavBar.ALARM)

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

        RingService.ensureChannel(this)
        refreshAlarms()

        if (savedInstanceState == null) {
            addBubble("اكتب أمرك بالعربي: «صحيني بكرا الساعة ١٠ عشان مذاكرة» أو «نبهني بعد ساعتين» أو «فكرني يوم الجمعة ٧ الصبح».", false)
            addBubble("لو عايز تغيّر الوقت قول «لأ خليها ٨» وأنا ألغي القديم وأحط الجديد.", false)
            addBubble("ولو عايز تلغي: اكتب «الغي المنبه».", false)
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

        val parsed = CommandParser.parse(text)
        val correcting = CommandParser.isCorrection(text)
        val cancelIntent = CommandParser.isCancelIntent(text)

        if (cancelIntent && !parsed.timeFound) {
            cancelLastAlarm()
            return
        }
        if (!parsed.timeFound) {
            askForTime(parsed.message, text, correcting)
            return
        }
        showDraft(parsed, text, correcting)
    }

    private fun cancelLastAlarm() {
        val id = Prefs.lastAlarmId(this)
        val item = if (id > 0) AlarmStore.find(this, id) else null
        val target = item ?: AlarmStore.pending(this).maxByOrNull { it.created }
        if (target == null) {
            addBubble("مفيش منبه متسجل عشان ألغيه.", false)
            return
        }
        AlarmScheduler.cancel(this, target.id)
        AlarmStore.setStatus(this, target.id, AlarmItem.STATUS_CANCELED)
        if (Prefs.lastAlarmId(this) == target.id) Prefs.setLastAlarmId(this, -1)
        addBubble("لغيت المنبه اللي كان على " + TimeFmt.describe(target.triggerAt) + ".", false)
        refreshAlarms()
    }

    private fun cancelSpecific(item: AlarmItem) {
        AlarmScheduler.cancel(this, item.id)
        AlarmStore.setStatus(this, item.id, AlarmItem.STATUS_CANCELED)
        if (Prefs.lastAlarmId(this) == item.id) Prefs.setLastAlarmId(this, -1)
        addBubble("لغيت المنبه اللي كان على " + TimeFmt.describe(item.triggerAt) + ".", false)
        refreshAlarms()
    }

    private fun askForTime(message: String, raw: String, replaceLast: Boolean) {
        addBubble("مش لاقي وقت واضح في كلامك، فمش هحفظ حاجة. اختار الوقت بنفسك:", false)
        val cal = Calendar.getInstance()
        cal.add(Calendar.HOUR_OF_DAY, 1)
        TimePickerDialog(
            this,
            { _, h, m ->
                val c = Calendar.getInstance()
                c.set(Calendar.HOUR_OF_DAY, h)
                c.set(Calendar.MINUTE, m)
                c.set(Calendar.SECOND, 0)
                c.set(Calendar.MILLISECOND, 0)
                if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
                val p = CommandParser.Parsed(c.timeInMillis, message, true, false, 0, m)
                showDraft(p, raw, replaceLast)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun showDraft(parsed: CommandParser.Parsed, raw: String, replaceLast: Boolean) {
        val card = Ui.card(this)

        val whenView = Ui.text(this, "هصحيك " + TimeFmt.describe(parsed.triggerAt), 18f, Ui.color(this, R.color.text), true)
        card.addView(whenView)

        val noteView = Ui.text(this, TimeFmt.relative(parsed.triggerAt), 13f, Ui.color(this, R.color.muted))
        card.addView(noteView)

        card.addView(Ui.text(this, "هقولك: " + parsed.message, 15f, Ui.color(this, R.color.text)))

        val state = Draft(parsed.triggerAt, parsed.message, raw, null, null, replaceLast, whenView, noteView, card)

        if (parsed.ambiguous) {
            card.addView(
                Ui.text(
                    this,
                    "الساعة دي صبح ولا بالليل؟ اختار عشان مفيش منبه غلط:",
                    14f,
                    Ui.color(this, R.color.accent)
                )
            )
            val rowAm = Ui.row(this)
            rowAm.addView(Ui.chip(this, "الصبح", Ui.color(this, R.color.text)) {
                state.triggerAt = CommandParser.resolveWithPeriod(parsed, false)
                state.whenView.text = "هصحيك " + TimeFmt.describe(state.triggerAt)
                state.noteView.text = TimeFmt.relative(state.triggerAt) + " (الصبح)"
            })
            rowAm.addView(Ui.chip(this, "بعد الضهر / بالليل", Ui.color(this, R.color.text)) {
                state.triggerAt = CommandParser.resolveWithPeriod(parsed, true)
                state.whenView.text = "هصحيك " + TimeFmt.describe(state.triggerAt)
                state.noteView.text = TimeFmt.relative(state.triggerAt) + " (مساءً)"
            })
            card.addView(rowAm)
        }

        if (replaceLast && Prefs.lastAlarmId(this) > 0) {
            card.addView(
                Ui.text(
                    this,
                    "هعدّل المنبه الأخير: هشيل القديم وأحط ده.",
                    13f,
                    Ui.color(this, R.color.accent)
                )
            )
        }

        val row = Ui.row(this)
        val confirm = Ui.chip(this, "ثبّت المنبه", Ui.color(this, R.color.accent)) { confirmDraft(state) }
        confirm.setTypeface(confirm.typeface, Typeface.BOLD)
        confirm.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        row.addView(confirm)
        row.addView(Ui.chip(this, "الوقت", Ui.color(this, R.color.text)) { pickTime(state) })
        row.addView(Ui.chip(this, "التاريخ", Ui.color(this, R.color.text)) { pickDate(state) })
        card.addView(row)

        val row2 = Ui.row(this)
        row2.addView(Ui.chip(this, "أغنية", Ui.color(this, R.color.text)) {
            songTarget = state
            pickSong.launch(arrayOf("audio/*"))
        })
        row2.addView(Ui.chip(this, "صورة أو فيديو", Ui.color(this, R.color.text)) {
            mediaTarget = state
            pickMedia.launch(arrayOf("image/*", "video/*"))
        })
        card.addView(row2)

        chat.addView(card)
        scrollDown()
    }

    private fun confirmDraft(state: Draft) {
        if (state.triggerAt <= System.currentTimeMillis() + 5000L) {
            addBubble("الوقت ده عدّى، اختار وقت جديد الأول.", false)
            pickTime(state)
            return
        }
        var replaced: AlarmItem? = null
        if (state.replaceLast) {
            val id = Prefs.lastAlarmId(this)
            val old = if (id > 0) AlarmStore.find(this, id) else null
            if (old != null && old.status == AlarmItem.STATUS_PENDING) {
                AlarmScheduler.cancel(this, old.id)
                AlarmStore.setStatus(this, old.id, AlarmItem.STATUS_CANCELED)
                replaced = old
            }
        }
        val item = AlarmStore.add(this, state.triggerAt, state.message, state.raw, state.songUri, state.mediaUri)
        AlarmScheduler.schedule(this, item)
        Prefs.setLastAlarmId(this, item.id)
        state.card.alpha = 0.55f

        val sb = StringBuilder()
        if (replaced != null) {
            sb.append("لغيت اللي كان على ").append(TimeFmt.describe(replaced.triggerAt)).append("، ")
        }
        sb.append("وحطيت منبه جديد على ").append(TimeFmt.describe(item.triggerAt))
        sb.append("\n").append(TimeFmt.relative(item.triggerAt))
        addBubble(sb.toString(), false)

        refreshAlarms()
        if (!AlarmScheduler.canScheduleExact(this)) {
            addBubble("محتاج إذن «المنبهات الدقيقة» من الإعدادات عشان المنبه يرن في الميعاد بالظبط.", false)
        }
    }

    private fun pickTime(state: Draft) {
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
                state.noteView.text = TimeFmt.relative(state.triggerAt)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun pickDate(state: Draft) {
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
                state.noteView.text = TimeFmt.relative(state.triggerAt)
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
        alarmsBox.addView(Ui.text(this, "منبهاتك الجاية", 14f, Ui.color(this, R.color.muted)))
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
            r.addView(Ui.chip(this, "إلغاء المنبه", Ui.color(this, R.color.text)) { cancelSpecific(a) })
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
