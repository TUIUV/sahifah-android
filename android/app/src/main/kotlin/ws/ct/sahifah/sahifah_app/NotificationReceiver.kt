package ws.ct.sahifah.sahifah_app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: return
        val payload = intent.getStringExtra("payload") ?: ""

        if (kind == "midnight") {
            SahifahStore.rollDayIfNeeded(context)
            SahifahWidgetProvider.refreshAll(context)
            NotificationScheduler.rescheduleAll(context)
            return
        }

        if (kind == "streak") {
            if (!SahifahStore.isNotifStreak(context)) return
            val count = SahifahStore.getTodayCount(context)
            val goal = SahifahStore.getGoal(context)
            if (count >= goal) return // Goal already reached today; do not disturb

            val rem = goal - count
            val title = if (payload == "11pm") "تذكير أخير قبل منتصف الليل" else "حافظ على استمراريتك اليوم"
            val body = "تبقى لك ${SahifahStore.toArabicDigits(rem)} استغفاراً لتحقيق هدفك اليومي في صَحِيفَة."
            showNotification(context, 4001, title, body)
        } else if (kind == "dhikr") {
            if (!SahifahStore.isNotifDhikr(context)) return
            val text = payload.ifBlank { "أستغفر الله العظيم الذي لا إله إلا هو الحي القيوم وأتوب إليه" }
            showNotification(context, 4002, "صَحِيفَة · ذكر الله", text)
        } else if (kind == "test") {
            showNotification(context, 4003, "صَحِيفَة", "الإشعارات مفعّلة وتعمل بنجاح.")
        }

        NotificationScheduler.rescheduleAll(context)
    }

    companion object {
        private const val CHANNEL_ID = "sahifah_reminders"

        fun showNotification(context: Context, id: Int, title: String, body: String) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "تذكيرات صحيفة",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "إشعارات حماية الستريك وتذكيرات الأذكار اليومية"
                }
                nm.createNotificationChannel(ch)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, id, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()

            nm.notify(id, notif)
        }
    }
}
