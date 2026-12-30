package ws.ct.sahifah.sahifah_app

import android.content.Context
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SahifahStore {
    private const val PREFS = "sahifah_prefs"

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun toArabicDigits(num: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return num.toString().map { ch ->
            if (ch in '0'..'9') map[ch - '0'] else ch
        }.joinToString("")
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun rollDayIfNeeded(ctx: Context) {
        val p = prefs(ctx)
        val today = todayKey()
        val savedDay = p.getString("day", today) ?: today
        if (savedDay != today) {
            val prevCount = p.getInt("todayCount", 0)
            val goal = p.getInt("goal", 100)
            val prevStreak = p.getInt("streak", 0)
            val nextStreak = if (prevCount >= goal) prevStreak else 0
            p.edit()
                .putString("day", today)
                .putInt("todayCount", 0)
                .putInt("streak", nextStreak)
                .apply()
        }
    }

    fun getTodayCount(ctx: Context): Int {
        rollDayIfNeeded(ctx)
        return prefs(ctx).getInt("todayCount", 0)
    }

    fun incrementFromWidget(ctx: Context): Int {
        rollDayIfNeeded(ctx)
        val p = prefs(ctx)
        val next = p.getInt("todayCount", 0) + 1
        p.edit()
            .putString("day", todayKey())
            .putInt("todayCount", next)
            .apply()
        return next
    }

    fun getGoal(ctx: Context): Int = prefs(ctx).getInt("goal", 100)
    fun getStreak(ctx: Context): Int = prefs(ctx).getInt("streak", 0)
    fun getDhikrText(ctx: Context): String = prefs(ctx).getString("dhikrText", "أستغفر الله") ?: "أستغفر الله"
    fun isVibEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean("vib", true)
    fun isNotifStreak(ctx: Context): Boolean = prefs(ctx).getBoolean("notifStreak", true)
    fun isNotifDhikr(ctx: Context): Boolean = prefs(ctx).getBoolean("notifDhikr", true)
    fun getNotifMode(ctx: Context): String = prefs(ctx).getString("notifMode", "interval") ?: "interval"
    fun getNotifIntervalHrs(ctx: Context): Int = prefs(ctx).getInt("notifIntervalHrs", 3).coerceIn(1, 6)
    fun getNotifStartHr(ctx: Context): Int = prefs(ctx).getInt("notifStartHr", 11)
    fun getNotifEndHr(ctx: Context): Int = prefs(ctx).getInt("notifEndHr", 23)

    fun getSlogans(ctx: Context): List<String> {
        val raw = prefs(ctx).getString("notifSlogans", null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val out = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) out.add(s)
                }
                if (out.isNotEmpty()) return out
            } catch (_: Exception) {}
        }
        return listOf(
            "أستغفر الله العظيم الذي لا إله إلا هو الحي القيوم وأتوب إليه",
            "أستغفر الله وأتوب إليه",
            "اللهم صلِّ على محمد وآل محمد"
        )
    }

    fun saveFromWeb(
        ctx: Context,
        day: String,
        todayCount: Int,
        goal: Int,
        streak: Int,
        dhikrText: String,
        vib: Boolean,
        notifStreak: Boolean,
        notifDhikr: Boolean,
        notifMode: String,
        notifIntervalHrs: Int,
        notifStartHr: Int,
        notifEndHr: Int,
        slogansJson: String
    ) {
        prefs(ctx).edit()
            .putString("day", day)
            .putInt("todayCount", todayCount)
            .putInt("goal", goal)
            .putInt("streak", streak)
            .putString("dhikrText", dhikrText)
            .putBoolean("vib", vib)
            .putBoolean("notifStreak", notifStreak)
            .putBoolean("notifDhikr", notifDhikr)
            .putString("notifMode", notifMode)
            .putInt("notifIntervalHrs", notifIntervalHrs)
            .putInt("notifStartHr", notifStartHr)
            .putInt("notifEndHr", notifEndHr)
            .putString("notifSlogans", slogansJson)
            .apply()
    }
}
