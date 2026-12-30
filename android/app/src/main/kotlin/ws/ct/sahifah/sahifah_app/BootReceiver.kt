package ws.ct.sahifah.sahifah_app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            SahifahStore.rollDayIfNeeded(context)
            SahifahWidgetProvider.refreshAll(context)
            NotificationScheduler.rescheduleAll(context)
        }
    }
}
