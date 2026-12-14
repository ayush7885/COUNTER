package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.local.CountdownEventEntity
import com.example.domain.CountdownEngine

/**
 * Schedules ONLY user-configured reminders for each event.
 * Never schedules unrequested automatic milestone reminders (30/15/7/3 days).
 */
object NotificationScheduler {

    private const val TAG = "NotificationScheduler"
    private const val SLOT_AT_EVENT = 1
    private const val SLOT_ONE_DAY = 2
    private const val SLOT_HOURS_BEFORE = 3
    private const val SLOT_CUSTOM = 4

    private const val ONE_HOUR_MS = 3_600_000L
    private const val ONE_DAY_MS = 86_400_000L

    fun scheduleForEvent(context: Context, event: CountdownEventEntity) {
        // Always cancel stale alarms first to prevent duplicates
        cancelForEvent(context, event.id)

        if (!event.notifyEnabled || !event.hasDateSet || event.isCompleted || event.isArchived) {
            return
        }

        val now = System.currentTimeMillis()
        val targetMillis = CountdownEngine.resolveTargetEpochMillis(event, now)
        if (targetMillis == Long.MAX_VALUE) return

        // 1. At scheduled event time
        if (event.notifyAtEventTime && targetMillis > now) {
            scheduleExactOrInexact(
                context = context,
                eventId = event.id,
                slot = SLOT_AT_EVENT,
                triggerAtMillis = targetMillis,
                title = event.title,
                reminderLabel = "Scheduled event time reached",
                remainingSummary = "T-MINUS 00:00:00 — Starting now"
            )
        }

        // 2. One day before
        val oneDayTrigger = targetMillis - ONE_DAY_MS
        if (event.notifyOneDayBefore && oneDayTrigger > now) {
            scheduleExactOrInexact(
                context = context,
                eventId = event.id,
                slot = SLOT_ONE_DAY,
                triggerAtMillis = oneDayTrigger,
                title = event.title,
                reminderLabel = "1 day remaining",
                remainingSummary = "24 hours until ${event.title}"
            )
        }

        // 3. Hours before
        if (event.notifyHoursBefore > 0) {
            val hoursTrigger = targetMillis - (event.notifyHoursBefore * ONE_HOUR_MS)
            if (hoursTrigger > now) {
                val unit = if (event.notifyHoursBefore == 1) "hour" else "hours"
                scheduleExactOrInexact(
                    context = context,
                    eventId = event.id,
                    slot = SLOT_HOURS_BEFORE,
                    triggerAtMillis = hoursTrigger,
                    title = event.title,
                    reminderLabel = "${event.notifyHoursBefore} $unit remaining",
                    remainingSummary = "Upcoming countdown alert for ${event.title}"
                )
            }
        }

        // 4. Custom user-selected date & time
        val customTrigger = event.customReminderEpochMillis
        if (customTrigger != null && customTrigger > now) {
            val breakdownAtTrigger = CountdownEngine.calculate(event, customTrigger)
            val summary = CountdownEngine.formatCompactRemaining(breakdownAtTrigger)
            scheduleExactOrInexact(
                context = context,
                eventId = event.id,
                slot = SLOT_CUSTOM,
                triggerAtMillis = customTrigger,
                title = event.title,
                reminderLabel = "Custom reminder",
                remainingSummary = "Time remaining: $summary"
            )
        }
    }

    fun cancelForEvent(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(SLOT_AT_EVENT, SLOT_ONE_DAY, SLOT_HOURS_BEFORE, SLOT_CUSTOM).forEach { slot ->
            val intent = Intent(context, EventReminderReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode(eventId, slot),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun rescheduleAll(context: Context, events: List<CountdownEventEntity>) {
        events.forEach { scheduleForEvent(context, it) }
    }

    private fun scheduleExactOrInexact(
        context: Context,
        eventId: Long,
        slot: Int,
        triggerAtMillis: Long,
        title: String,
        reminderLabel: String,
        remainingSummary: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reqCode = requestCode(eventId, slot)
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_EVENT_ID, eventId)
            putExtra(NotificationHelper.EXTRA_EVENT_TITLE, title)
            putExtra(NotificationHelper.EXTRA_REMINDER_LABEL, reminderLabel)
            putExtra(NotificationHelper.EXTRA_REMAINING_SUMMARY, remainingSummary)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm unavailable; falling back to setAndAllowWhileIdle", se)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun requestCode(eventId: Long, slot: Int): Int {
        return ((eventId % 200_000L).toInt() * 10) + slot
    }
}
