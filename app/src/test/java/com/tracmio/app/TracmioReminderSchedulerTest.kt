package com.tracmio.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TracmioReminderSchedulerTest {

    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun monthlyBackupReminderUsesNextCalendarMonthInsteadOfThirtyDayInterval() {
        val now = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.JANUARY, 31, 12, 0, 0)
        }.timeInMillis

        val next = Calendar.getInstance(utc).apply {
            timeInMillis = TracmioReminderScheduler.nextMonthlyBackupTrigger(
                nowMillis = now,
                dayOfMonth = 1,
                hour = 20,
                minute = 0,
                timeZone = utc
            )
        }

        assertEquals(2026, next.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, next.get(Calendar.MONTH))
        assertEquals(1, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, next.get(Calendar.MINUTE))
    }

    @Test
    fun monthlyBackupReminderMovesToFollowingMonthWhenTodaysTimeHasPassed() {
        val now = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.MARCH, 1, 20, 1, 0)
        }.timeInMillis

        val next = Calendar.getInstance(utc).apply {
            timeInMillis = TracmioReminderScheduler.nextMonthlyBackupTrigger(
                nowMillis = now,
                dayOfMonth = 1,
                hour = 20,
                minute = 0,
                timeZone = utc
            )
        }

        assertEquals(Calendar.APRIL, next.get(Calendar.MONTH))
        assertEquals(1, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, next.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun monthlyBackupReminderClampsInvalidDayAndTimeValues() {
        val now = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.APRIL, 1, 0, 0, 0)
        }.timeInMillis

        val next = Calendar.getInstance(utc).apply {
            timeInMillis = TracmioReminderScheduler.nextMonthlyBackupTrigger(
                nowMillis = now,
                dayOfMonth = 31,
                hour = 25,
                minute = 90,
                timeZone = utc
            )
        }

        assertEquals(28, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, next.get(Calendar.MINUTE))
    }
}
