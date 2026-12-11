package com.solisluna.monbeh

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat

object NavBar {
    const val ALARM = "alarm"
    const val QURAN = "quran"
    const val ADHKAR = "adhkar"
    const val PRAYER = "prayer"

    fun bind(activity: Activity, active: String) {
        val bell = activity.findViewById<View>(R.id.navBell) ?: return
        val quran = activity.findViewById<View>(R.id.navQuran) ?: return
        val adhkar = activity.findViewById<View>(R.id.navAdhkar) ?: return
        val prayer = activity.findViewById<View>(R.id.navPrayer) ?: return

        val accent = ContextCompat.getColor(activity, R.color.accent)
        val normal = ContextCompat.getColor(activity, R.color.text)

        fun style(container: View, labelId: Int, isActive: Boolean) {
            container.setBackgroundResource(if (isActive) R.drawable.bg_nav_active else R.drawable.bg_nav_idle)
            activity.findViewById<TextView>(labelId)?.setTextColor(if (isActive) accent else normal)
        }

        style(bell, R.id.navBellLabel, active == ALARM)
        style(quran, R.id.navQuranLabel, active == QURAN)
        style(adhkar, R.id.navAdhkarLabel, active == ADHKAR)
        style(prayer, R.id.navPrayerLabel, active == PRAYER)

        bell.setOnClickListener { go(activity, active, ALARM, MainActivity::class.java) }
        quran.setOnClickListener { go(activity, active, QURAN, QuranActivity::class.java) }
        adhkar.setOnClickListener { go(activity, active, ADHKAR, AdhkarActivity::class.java) }
        prayer.setOnClickListener { go(activity, active, PRAYER, PrayerActivity::class.java) }
    }

    private fun go(activity: Activity, active: String, target: String, cls: Class<*>) {
        if (active == target) return
        val intent = Intent(activity, cls)
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        activity.startActivity(intent)
        activity.finish()
    }
}
