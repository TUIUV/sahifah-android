package ws.ct.sahifah.sahifah_app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import kotlin.random.Random

object NotificationScheduler {
    private const val REQ_STREAK_10PM = 2001
    private const val REQ_STREAK_11PM = 2002
    private const val REQ_MIDNIGHT = 2003
    private const val REQ_DHIKR_BASE = 3000

    fun rescheduleAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel previous alarms
        cancelAlarm(ctx, am, REQ_STREAK_10PM)
        cancelAlarm(ctx, am, REQ_STREAK_11PM)
        cancelAlarm(ctx, am, REQ_MIDNIGHT)
        for (i in 0 until 12) cancelAlarm(ctx, am, REQ_DHIKR_BASE + i)

        // Midnight rollover alarm (00:01) to reset daily widget count & check streak
        scheduleDaily(ctx, am, REQ_MIDNIGHT, 0, 1, "midnight", "")

        // Streak Protection Alarms: 10:00 PM (22:00) and 11:00 PM (23:00)
        if (SahifahStore.isNotifStreak(ctx)) {
            scheduleDaily(ctx, am, REQ_STREAK_10PM, 22, 0, "streak", "10pm")
            scheduleDaily(ctx, am, REQ_STREAK_11PM, 23, 0, "streak", "11pm")
        }

        // Dhikr Reminders: 11:00 AM to 11:00 PM
        if (SahifahStore.isNotifDhikr(ctx)) {
            val slogans = SahifahStore.getSlogans(ctx)
            val startHr = SahifahStore.getNotifStartHr(ctx)
            val endHr = SahifahStore.getNotifEndHr(ctx)
            val interval = SahifahStore.getNotifIntervalHrs(ctx)
            val mode = SahifahStore.getNotifMode(ctx)

            if (mode == "random") {
                val count = slogans.size.coerceIn(1, 6)
                val totalMins = ((endHr - startHr) * 60).coerceAtLeast(60)
                val step = totalMins / count
                for (i in 0 until count) {
                    val offsetMin = i * step + Random.nextInt(0, step.coerceAtLeast(1))
                    val hr = startHr + (offsetMin / 60)
                    val min = offsetMin % 60
                    val text = slogans[i % slogans.size]
                    scheduleDaily(ctx, am, REQ_DHIKR_BASE + i, hr.coerceAtMost(22), min, "dhikr", text)
                }
            } else {
                var hr = startHr
                var idx = 0
                while (hr <= endHr && idx < 10) {
                    val text = slogans[idx % slogans.size]
                    scheduleDaily(ctx, am, REQ_DHIKR_BASE + idx, hr, 0, "dhikr", text)
                    hr += interval
                    idx++
                }
            }
        }
    }

    private fun scheduleDaily(
        ctx: Context,
        am: AlarmManager,
        reqCode: Int,
        hour: Int,
        minute: Int,
        kind: String,
        payload: String
    ) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intent = Intent(ctx, NotificationReceiver::class.java).apply {
            putExtra("kind", kind)
            putExtra("payload", payload)
            putExtra("reqCode", reqCode)
        }
        val pi = PendingIntent.getBroadcast(
            ctx, reqCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: Exception) {}
    }

    private fun cancelAlarm(ctx: Context, am: AlarmManager, reqCode: Int) {
        val intent = Intent(ctx, NotificationReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, reqCode, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) am.cancel(pi)
    }
}
