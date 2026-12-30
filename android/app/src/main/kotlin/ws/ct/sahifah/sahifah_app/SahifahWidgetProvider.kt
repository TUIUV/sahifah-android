package ws.ct.sahifah.sahifah_app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.RemoteViews

class SahifahWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_TAP) {
            SahifahStore.incrementFromWidget(context)
            if (SahifahStore.isVibEnabled(context)) {
                try {
                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        v?.vibrate(18)
                    }
                } catch (_: Exception) {}
            }
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_TAP = "ws.ct.sahifah.ACTION_WIDGET_TAP"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, SahifahWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val count = SahifahStore.getTodayCount(context)
            val dhikr = SahifahStore.getDhikrText(context)

            val views = RemoteViews(context.packageName, R.layout.sahifah_widget)
            views.setTextViewText(R.id.widget_count, SahifahStore.toArabicDigits(count))
            views.setTextViewText(R.id.widget_dhikr, dhikr)

            val tapIntent = Intent(context, SahifahWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TAP
            }
            val tapPi = PendingIntent.getBroadcast(
                context, 1001, tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tap_btn, tapPi)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context, 1002, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_info_box, openPi)

            mgr.updateAppWidget(widgetId, views)
        }
    }
}
