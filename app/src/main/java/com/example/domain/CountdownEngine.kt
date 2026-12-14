package com.example.domain

import com.example.data.local.CountdownEventEntity
import com.example.data.prefs.DateFormatPreference
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CountdownBreakdown(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val totalRemainingMillis: Long,
    val effectiveTargetMillis: Long,
    val status: CountdownStatus
)

enum class CountdownStatus {
    DATE_NOT_SET,
    UPCOMING,
    HAPPENING_NOW,
    COMPLETED
}

/**
 * High-precision date-time calculation engine anchored strictly to current system clock
 * and IANA timezone rules. Never decrements a manual counter and never returns negative values.
 */
object CountdownEngine {

    private const val ONE_SECOND_MS = 1_000L
    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_HOUR_MS = 3_600_000L
    private const val ONE_DAY_MS = 86_400_000L
    private const val HAPPENING_WINDOW_MS = 3_600_000L // 1 hour grace window for "Event Started"

    /**
     * Resolves the exact target epoch millis for an event in its configured timezone.
     * - All-day events consistently target 00:00:00.000 local time in the event's timezone.
     * - Recurring annual events automatically advance to the next upcoming occurrence when passed.
     */
    fun resolveTargetEpochMillis(
        event: CountdownEventEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (!event.hasDateSet) return Long.MAX_VALUE
        val tz = TimeZone.getTimeZone(event.timezoneId.ifBlank { TimeZone.getDefault().id })
        val cal = Calendar.getInstance(tz).apply {
            clear()
            set(Calendar.YEAR, event.year)
            set(Calendar.MONTH, (event.month - 1).coerceIn(0, 11))
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, event.day.coerceIn(1, maxDay))
            if (event.allDay) {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            } else {
                set(Calendar.HOUR_OF_DAY, event.hour.coerceIn(0, 23))
                set(Calendar.MINUTE, event.minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }

        if (event.isRecurringAnnual && !event.isCompleted) {
            val endOfOccurrence = if (event.allDay) {
                cal.timeInMillis + ONE_DAY_MS
            } else {
                cal.timeInMillis + HAPPENING_WINDOW_MS
            }
            var guard = 0
            while (endOfOccurrence <= nowMillis && cal.timeInMillis + (if (event.allDay) ONE_DAY_MS else HAPPENING_WINDOW_MS) <= nowMillis && guard < 100) {
                val targetYear = cal.get(Calendar.YEAR) + 1
                cal.set(Calendar.YEAR, targetYear)
                cal.set(Calendar.MONTH, (event.month - 1).coerceIn(0, 11))
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, event.day.coerceIn(1, maxDay))
                guard++
            }
        }

        return cal.timeInMillis
    }

    fun calculate(
        event: CountdownEventEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): CountdownBreakdown {
        if (!event.hasDateSet) {
            return CountdownBreakdown(
                days = 0,
                hours = 0,
                minutes = 0,
                seconds = 0,
                totalRemainingMillis = Long.MAX_VALUE,
                effectiveTargetMillis = Long.MAX_VALUE,
                status = CountdownStatus.DATE_NOT_SET
            )
        }

        if (event.isCompleted) {
            val target = resolveTargetEpochMillis(event, nowMillis)
            return CountdownBreakdown(
                days = 0,
                hours = 0,
                minutes = 0,
                seconds = 0,
                totalRemainingMillis = 0L,
                effectiveTargetMillis = target,
                status = CountdownStatus.COMPLETED
            )
        }

        val targetMillis = resolveTargetEpochMillis(event, nowMillis)
        val diff = targetMillis - nowMillis

        if (diff <= 0L) {
            val elapsed = -diff
            val activeWindow = if (event.allDay) ONE_DAY_MS else HAPPENING_WINDOW_MS
            val status = if (elapsed < activeWindow) {
                CountdownStatus.HAPPENING_NOW
            } else {
                CountdownStatus.COMPLETED
            }
            return CountdownBreakdown(
                days = 0,
                hours = 0,
                minutes = 0,
                seconds = 0,
                totalRemainingMillis = 0L,
                effectiveTargetMillis = targetMillis,
                status = status
            )
        }

        val days = diff / ONE_DAY_MS
        val hours = (diff % ONE_DAY_MS) / ONE_HOUR_MS
        val minutes = (diff % ONE_HOUR_MS) / ONE_MINUTE_MS
        val seconds = (diff % ONE_MINUTE_MS) / ONE_SECOND_MS

        return CountdownBreakdown(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            totalRemainingMillis = diff,
            effectiveTargetMillis = targetMillis,
            status = CountdownStatus.UPCOMING
        )
    }

    fun formatDaysPadded(days: Long): String =
        if (days < 100) String.format(Locale.US, "%03d", days) else days.toString()

    fun formatTwoDigits(value: Long): String = String.format(Locale.US, "%02d", value)

    fun formatCompactRemaining(breakdown: CountdownBreakdown): String {
        return when (breakdown.status) {
            CountdownStatus.DATE_NOT_SET -> "Set Official Date"
            CountdownStatus.HAPPENING_NOW -> "Event Started"
            CountdownStatus.COMPLETED -> "Completed"
            CountdownStatus.UPCOMING -> when {
                breakdown.days > 0 -> "${breakdown.days}d ${formatTwoDigits(breakdown.hours)}h ${formatTwoDigits(breakdown.minutes)}m"
                breakdown.hours > 0 -> "${breakdown.hours}h ${formatTwoDigits(breakdown.minutes)}m"
                else -> "${breakdown.minutes}m ${formatTwoDigits(breakdown.seconds)}s"
            }
        }
    }

    fun formatFullShareText(event: CountdownEventEntity, breakdown: CountdownBreakdown): String {
        return when (breakdown.status) {
            CountdownStatus.DATE_NOT_SET -> "${event.title} — Date pending on Countora"
            CountdownStatus.HAPPENING_NOW -> "${event.title} is happening now! — Countora"
            CountdownStatus.COMPLETED -> "${event.title} has completed. — Countora"
            CountdownStatus.UPCOMING -> {
                val d = formatDaysPadded(breakdown.days)
                val h = formatTwoDigits(breakdown.hours)
                val m = formatTwoDigits(breakdown.minutes)
                val s = formatTwoDigits(breakdown.seconds)
                "${event.title.uppercase(Locale.US)}\n$d DAYS : $h HOURS : $m MINUTES : $s SECONDS\nTracked with Countora (T-MINUS)"
            }
        }
    }

    fun formatEventDate(
        event: CountdownEventEntity,
        dateFormat: DateFormatPreference,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (!event.hasDateSet) return "Date not set"
        val targetMillis = resolveTargetEpochMillis(event, nowMillis)
        val tz = TimeZone.getTimeZone(event.timezoneId.ifBlank { TimeZone.getDefault().id })
        val pattern = when (dateFormat) {
            DateFormatPreference.DD_MMM_YYYY -> "EEE, dd MMM yyyy"
            DateFormatPreference.MMM_DD_YYYY -> "EEE, MMM dd, yyyy"
            DateFormatPreference.ISO_YYYY_MM_DD -> "yyyy-MM-dd (EEE)"
        }
        val sdf = SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = tz }
        return sdf.format(Date(targetMillis))
    }

    fun formatEventTime(
        event: CountdownEventEntity,
        use24Hour: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (!event.hasDateSet) return "Tap to schedule"
        if (event.allDay) return "All Day (00:00 local)"
        val targetMillis = resolveTargetEpochMillis(event, nowMillis)
        val tz = TimeZone.getTimeZone(event.timezoneId.ifBlank { TimeZone.getDefault().id })
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        val sdf = SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = tz }
        return sdf.format(Date(targetMillis))
    }

    fun formatCurrentClock(
        nowMillis: Long,
        dateFormat: DateFormatPreference,
        use24Hour: Boolean,
        showSeconds: Boolean
    ): Pair<String, String> {
        val datePattern = when (dateFormat) {
            DateFormatPreference.DD_MMM_YYYY -> "EEEE, dd MMM yyyy"
            DateFormatPreference.MMM_DD_YYYY -> "EEEE, MMM dd, yyyy"
            DateFormatPreference.ISO_YYYY_MM_DD -> "EEEE · yyyy-MM-dd"
        }
        val timePattern = when {
            use24Hour && showSeconds -> "HH:mm:ss"
            use24Hour -> "HH:mm"
            showSeconds -> "hh:mm:ss a"
            else -> "hh:mm a"
        }
        val dateStr = SimpleDateFormat(datePattern, Locale.getDefault()).format(Date(nowMillis))
        val timeStr = SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
        return dateStr to timeStr
    }

    fun personalizedGreeting(nowMillis: Long, userName: String): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val salutation = when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
        return if (userName.isNotBlank()) "$salutation, $userName" else salutation
    }

    fun commonTimezones(): List<String> {
        val defaultId = TimeZone.getDefault().id
        val curated = listOf(
            defaultId,
            "Asia/Kolkata",
            "UTC",
            "America/New_York",
            "America/Los_Angeles",
            "America/Chicago",
            "Europe/London",
            "Europe/Paris",
            "Asia/Dubai",
            "Asia/Singapore",
            "Asia/Tokyo",
            "Australia/Sydney"
        )
        return curated.distinct()
    }
}
