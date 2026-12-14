package com.example

import com.example.data.local.CountdownEventEntity
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CountdownEngineTest {

    @Test
    fun calculatesExactFutureBreakdown() {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val nowCal = Calendar.getInstance(tz).apply {
            clear()
            set(2027, Calendar.JANUARY, 1, 10, 0, 0)
        }
        val event = CountdownEventEntity(
            title = "Physics",
            isCbseExam = true,
            hasDateSet = true,
            year = 2027,
            month = 1,
            day = 4,
            hour = 12,
            minute = 30,
            timezoneId = "Asia/Kolkata"
        )
        val breakdown = CountdownEngine.calculate(event, nowCal.timeInMillis)
        assertEquals(CountdownStatus.UPCOMING, breakdown.status)
        assertEquals(3L, breakdown.days)
        assertEquals(2L, breakdown.hours)
        assertEquals(30L, breakdown.minutes)
        assertEquals(0L, breakdown.seconds)
    }

    @Test
    fun pastEventNeverDisplaysNegativeNumbers() {
        val tz = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(tz).apply {
            clear()
            set(2027, Calendar.JUNE, 10, 12, 0, 0)
        }
        val pastEvent = CountdownEventEntity(
            title = "Past Deadline",
            hasDateSet = true,
            year = 2027,
            month = 6,
            day = 1,
            hour = 9,
            minute = 0,
            timezoneId = "UTC"
        )
        val breakdown = CountdownEngine.calculate(pastEvent, nowCal.timeInMillis)
        assertEquals(CountdownStatus.COMPLETED, breakdown.status)
        assertEquals(0L, breakdown.days)
        assertEquals(0L, breakdown.hours)
        assertEquals(0L, breakdown.minutes)
        assertEquals(0L, breakdown.seconds)
    }

    @Test
    fun recurringAnnualRollsForwardToNextYear() {
        val tz = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(tz).apply {
            clear()
            set(2027, Calendar.MAY, 20, 12, 0, 0)
        }
        val birthday = CountdownEventEntity(
            title = "Birthday",
            hasDateSet = true,
            year = 2027,
            month = 5,
            day = 10,
            allDay = true,
            isRecurringAnnual = true,
            timezoneId = "UTC"
        )
        val breakdown = CountdownEngine.calculate(birthday, nowCal.timeInMillis)
        assertEquals(CountdownStatus.UPCOMING, breakdown.status)
        assertTrue(breakdown.days > 300)
    }

    @Test
    fun unscheduledCbseSubjectReportsDateNotSet() {
        val subject = CountdownEventEntity(
            title = "Chemistry",
            isCbseExam = true,
            hasDateSet = false
        )
        val breakdown = CountdownEngine.calculate(subject, System.currentTimeMillis())
        assertEquals(CountdownStatus.DATE_NOT_SET, breakdown.status)
        assertEquals("Set Official Date", CountdownEngine.formatCompactRemaining(breakdown))
    }
}
