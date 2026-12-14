package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.domain.CountdownEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(NotificationHelper.EXTRA_EVENT_ID, -1L)
        val fallbackTitle = intent.getStringExtra(NotificationHelper.EXTRA_EVENT_TITLE) ?: "Upcoming Event"
        val reminderLabel = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_LABEL) ?: "Reminder"
        val fallbackSummary = intent.getStringExtra(NotificationHelper.EXTRA_REMAINING_SUMMARY) ?: ""

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val event = if (eventId > 0L) db.eventDao().getEventById(eventId) else null
                if (event != null && (!event.notifyEnabled || event.isArchived || event.isCompleted)) {
                    return@launch
                }
                val title = event?.title ?: fallbackTitle
                val summary = if (event != null) {
                    val bd = CountdownEngine.calculate(event, System.currentTimeMillis())
                    CountdownEngine.formatCompactRemaining(bd)
                } else {
                    fallbackSummary
                }
                val notificationId = ((eventId.coerceAtLeast(1L) % 100_000L).toInt() * 31) +
                    reminderLabel.hashCode().and(0xFF)
                NotificationHelper.showReminderNotification(
                    context = context,
                    eventId = eventId,
                    title = title,
                    reminderLabel = reminderLabel,
                    remainingSummary = summary,
                    notificationId = notificationId
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
