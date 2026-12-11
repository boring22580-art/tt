package com.solisluna.monbeh

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null
    private lateinit var voiceList: LinearLayout
    private lateinit var tvInfo: TextView
    private lateinit var tvRate: TextView
    private lateinit var tvModeInfo: TextView
    private lateinit var tvSong: TextView
    private lateinit var tvPerms: TextView
    private var mediaInfo: TextView? = null

    private val pickSong = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            take(uri)
            Prefs.setSongUri(this, uri.toString())
            Prefs.setSongName(this, MediaHelper.displayName(this, uri))
            refreshSong()
        }
    }

    private val pickMedia = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            take(uri)
            Prefs.setMediaUri(this, uri.toString())
            Prefs.setMediaName(this, MediaHelper.displayName(this, uri))
            refreshSong()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.root).layoutDirection = View.LAYOUT_DIRECTION_RTL

        voiceList = findViewById(R.id.voiceList)
        tvInfo = findViewById(R.id.tvInfo)
        tvRate = findViewById(R.id.tvRate)
        tvModeInfo = findViewById(R.id.tvModeInfo)
        tvSong = findViewById(R.id.tvSong)
        tvPerms = findViewById(R.id.tvPerms)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnTest).setOnClickListener { testVoice() }
        findViewById<View>(R.id.btnTtsSettings).setOnClickListener {
            try {
                startActivity(Intent("com.android.settings.TTS_SETTINGS"))
            } catch (e: Exception) {
            }
        }
        findViewById<View>(R.id.btnExact).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    startActivity(
                        Intent(
                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:$packageName")
                        )
                    )
                } catch (e: Exception) {
                }
            }
        }
        findViewById<View>(R.id.btnPickSong).setOnClickListener { pickSong.launch(arrayOf("audio/*")) }
        findViewById<View>(R.id.btnClearSong).setOnClickListener {
            Prefs.setSongUri(this, null)
            Prefs.setSongName(this, null)
            refreshSong()
        }
        findViewById<View>(R.id.chipModeTts).setOnClickListener { setMode(Prefs.MODE_TTS) }
        findViewById<View>(R.id.chipModeSong).setOnClickListener { setMode(Prefs.MODE_SONG) }
        findViewById<View>(R.id.chipModeBoth).setOnClickListener { setMode(Prefs.MODE_BOTH) }

        val seek = findViewById<SeekBar>(R.id.seekRate)
        seek.max = 100
        seek.progress = ((Prefs.rate(this) - 0.5f) * 100f).toInt().coerceIn(0, 100)
        tvRate.text = "سرعة الكلام: " + fmtRate(Prefs.rate(this))
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val r = 0.5f + progress / 100f
                Prefs.setRate(this@SettingsActivity, r)
                tvRate.text = "سرعة الكلام: " + fmtRate(r)
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {
            }

            override fun onStopTrackingTouch(sb: SeekBar?) {
            }
        })

        addMediaRow()
        addAboutCard()

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) loadVoices()
            else tvInfo.text = "مشكلة في تشغيل الأصوات على التليفون."
        }

        findViewById<View>(R.id.btnNotifications).setOnClickListener {
            Prefs.setNotifications(this, !Prefs.notifications(this))
            refreshPerms()
        }

        refreshSong()
        setMode(Prefs.mode(this))
        refreshPerms()
    }

    override fun onResume() {
        super.onResume()
        refreshPerms()
    }

    override fun onDestroy() {
        try {
            tts?.shutdown()
        } catch (e: Exception) {
        }
        tts = null
        super.onDestroy()
    }

    private fun addMediaRow() {
        val content = findViewById<LinearLayout>(R.id.content)
        val title = Ui.text(this, "شاشة الرنين (صورة أو فيديو)", 17f, Ui.color(this, R.color.accent), true)
        title.setPadding(0, Ui.dp(this, 24), 0, 0)
        content.addView(title)
        content.addView(Ui.text(this, "هتظهر ورا زر الإيقاف وقت الرنين.", 13f, Ui.color(this, R.color.muted)))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val rowLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        rowLp.topMargin = Ui.dp(this, 8)
        row.layoutParams = rowLp

        val pick = Ui.chip(this, "اختيار صورة أو فيديو", Ui.color(this, R.color.text)) {
            pickMedia.launch(arrayOf("image/*", "video/*"))
        }
        pick.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        row.addView(pick)

        val clear = Ui.chip(this, "مسح", Ui.color(this, R.color.muted)) {
            Prefs.setMediaUri(this, null)
            Prefs.setMediaName(this, null)
            refreshSong()
        }
        val clearLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        clearLp.marginStart = Ui.dp(this, 8)
        clear.layoutParams = clearLp
        row.addView(clear)

        content.addView(row)
        val info = Ui.text(this, "", 13f, Ui.color(this, R.color.muted))
        mediaInfo = info
        content.addView(info)
    }

    private fun refreshSong() {
        val songUri = Prefs.songUri(this)
        tvSong.text = if (songUri.isNullOrBlank()) "مفيش أغنية مختارة" else "الأغنية: " + (Prefs.songName(this) ?: "ملف صوتي")
        val mediaUri = Prefs.mediaUri(this)
        mediaInfo?.text = if (mediaUri.isNullOrBlank()) "مفيش صورة أو فيديو مختار" else "المختار: " + (Prefs.mediaName(this) ?: "ملف")
    }

    private fun setMode(m: String) {
        Prefs.setMode(this, m)
        val accent = Ui.color(this, R.color.accent)
        val normal = Ui.color(this, R.color.text)
        findViewById<TextView>(R.id.chipModeTts).setTextColor(if (m == Prefs.MODE_TTS) accent else normal)
        findViewById<TextView>(R.id.chipModeSong).setTextColor(if (m == Prefs.MODE_SONG) accent else normal)
        findViewById<TextView>(R.id.chipModeBoth).setTextColor(if (m == Prefs.MODE_BOTH) accent else normal)
        tvModeInfo.text = when (m) {
            Prefs.MODE_TTS -> "هقرا الرسالة بس."
            Prefs.MODE_SONG -> "هشغل الأغنية بس (لو مختارة)."
            else -> "الرسالة + الأغنية (لو مختارة)."
        }
    }

    private fun loadVoices() {
        voiceList.removeAllViews()
        val t = tts ?: return
        val all: List<Voice> = try {
            t.voices?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        val arabic = all.filter { it.locale.language == "ar" }.sortedBy { it.name }
        if (arabic.isEmpty()) {
            tvInfo.text = "التليفون مش لاقي أصوات عربية متثبتة. نزّل صوت عربي من إعدادات التليفون > اللغة > إخراج الكلام."
            return
        }
        tvInfo.text = "أصوات عربية على التليفون: " + arabic.size
        val selected = Prefs.voiceName(this)
        for (v in arabic) {
            val rb = RadioButton(this)
            rb.tag = v.name
            rb.text = v.locale.displayName + " - " + v.name
            rb.textSize = 14f
            rb.setTextColor(Ui.color(this, R.color.text))
            rb.isChecked = v.name == selected
            rb.setOnClickListener {
                Prefs.setVoiceName(this, v.name)
                refreshVoices()
            }
            voiceList.addView(rb)
        }
    }

    private fun refreshVoices() {
        val selected = Prefs.voiceName(this)
        for (i in 0 until voiceList.childCount) {
            val rb = voiceList.getChildAt(i) as? RadioButton ?: continue
            rb.isChecked = rb.tag == selected
        }
    }

    private fun testVoice() {
        val t = tts ?: return
        val saved = Prefs.voiceName(this)
        if (!saved.isNullOrBlank()) {
            val v = t.voices?.firstOrNull { it.name == saved }
            if (v != null) t.setVoice(v)
        }
        t.setSpeechRate(Prefs.rate(this))
        try {
            t.speak("اصحي يا محمد، وراك مذاكرة. قوم حالا.", TextToSpeech.QUEUE_FLUSH, null, "monbeh_test")
        } catch (e: Exception) {
        }
    }

    private fun refreshPerms() {
        val parts = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            parts.add(if (granted) "الإشعارات: مسموحة" else "الإشعارات: مرفوضة (المنبه محتاجها)")
        }
        parts.add(if (AlarmScheduler.canScheduleExact(this)) "المنبهات الدقيقة: مسموحة" else "المنبهات الدقيقة: مرفوضة")
        tvPerms.text = parts.joinToString("\n")

        val on = Prefs.notifications(this)
        val toggle = findViewById<TextView>(R.id.btnNotifications)
        toggle.text = if (on) "الإشعارات: مفتوحة (دوس تقفلها)" else "الإشعارات: مقفولة (دوس تفتحها)"
        toggle.setTextColor(Ui.color(this, if (on) R.color.accent else R.color.muted))
    }

    private fun take(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
        }
    }

    private fun fmtRate(r: Float): String = String.format(Locale.US, "%.2f", r)

    private fun addAboutCard() {
        val content = findViewById<LinearLayout>(R.id.content)
        val card = Ui.card(this)
        val nameView = Ui.text(this, getString(R.string.app_name), 22f, Ui.color(this, R.color.accent), true)
        try {
            nameView.typeface = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.aref_ruqaa_bold)
        } catch (e: Exception) {
        }
        card.addView(nameView)
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            ""
        }
        card.addView(Ui.text(this, "الإصدار " + version, 13f, Ui.color(this, R.color.muted)))
        card.addView(
            Ui.text(
                this,
                "منبه بأمر بالعربي، مصحف، أذكار، ومواعيد صلاة. كل حاجة محفوظة على التليفون.",
                13f,
                Ui.color(this, R.color.text)
            )
        )
        content.addView(card)
    }
}
