package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.notifications.NotificationScheduler
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores all user-configured event notifications and refreshes all native home-screen widgets
 * after device reboot, timezone changes, system time changes, date rollovers, or app updates.
 */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val relevant = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (action !in relevant) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val events = AppDatabase.getInstance(context).eventDao().getAllEventsSnapshot()
                NotificationScheduler.rescheduleAll(context, events)
                WidgetUpdateHelper.refreshAllWidgets(context)
                WidgetUpdateHelper.schedulePeriodicWidgetRefresh(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
