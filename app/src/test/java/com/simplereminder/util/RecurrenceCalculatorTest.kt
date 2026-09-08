package com.simplereminder.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurrenceCalculatorTest {
    private val zone = ZoneId.of("Australia/Melbourne")

    @Test
    fun lastSaturdayQuarterAdvancesFromStoredOccurrenceNotToday() {
        val current = millis(LocalDate.of(2026, 3, 28), LocalTime.of(7, 40))
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.NOON)

        val next = RecurrenceCalculator.calculateNextOccurrence(
            currentDateUtc = current,
            repeat = "last-saturday-quarter",
            localHour = 7,
            localMinute = 40,
            timeZone = zone.id,
            nowUtc = now
        )

        assertEquals(millis(LocalDate.of(2026, 6, 27), LocalTime.of(7, 40)), next)
    }

    @Test
    fun weeklyOverdueReminderAdvancesOnlyAsFarAsNeeded() {
        val current = millis(LocalDate.of(2026, 5, 29), LocalTime.of(20, 0))
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.NOON)

        val next = RecurrenceCalculator.calculateNextOccurrence(
            currentDateUtc = current,
            repeat = "weekly",
            localHour = 20,
            localMinute = 0,
            timeZone = zone.id,
            nowUtc = now
        )

        assertEquals(millis(LocalDate.of(2026, 6, 5), LocalTime.of(20, 0)), next)
    }

    @Test
    fun everyWeekdayPatternFindsNextMatchingDay() {
        val current = millis(LocalDate.of(2026, 6, 2), LocalTime.of(15, 15))
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.NOON)

        val next = RecurrenceCalculator.calculateNextOccurrence(
            currentDateUtc = current,
            repeat = "every-tuesday",
            localHour = 15,
            localMinute = 15,
            timeZone = zone.id,
            nowUtc = now
        )

        assertEquals(millis(LocalDate.of(2026, 6, 9), LocalTime.of(15, 15)), next)
    }

    @Test
    fun invalidTimeZoneStillReturnsFutureTime() {
        val current = millis(LocalDate.of(2026, 6, 1), LocalTime.of(9, 0))
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.NOON)

        val next = RecurrenceCalculator.calculateNextOccurrence(
            currentDateUtc = current,
            repeat = "daily",
            localHour = 9,
            localMinute = 0,
            timeZone = "Not/AZone",
            nowUtc = now
        )

        assertTrue(next > now)
    }

    private fun millis(date: LocalDate, time: LocalTime): Long =
        ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
}
