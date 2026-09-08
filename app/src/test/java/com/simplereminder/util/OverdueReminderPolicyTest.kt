package com.simplereminder.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class OverdueReminderPolicyTest {
    private val zone = ZoneId.of("Australia/Melbourne")

    @Test
    fun overdueFollowUpWithoutLastNotificationUsesMinimumDelay() {
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.NOON)

        val next = OverdueReminderPolicy.nextOverdueFollowUp(
            nowUtc = now,
            lastNotifiedUtc = null,
            zone = zone
        )

        assertEquals(now + OverdueReminderPolicy.MIN_FOLLOW_UP_DELAY_MILLIS, next)
    }

    @Test
    fun overdueFollowUpUsesTwoHoursAfterLastNotification() {
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.NOON)
        val lastNotified = millis(LocalDate.of(2026, 6, 4), LocalTime.of(11, 0))

        val next = OverdueReminderPolicy.nextOverdueFollowUp(
            nowUtc = now,
            lastNotifiedUtc = lastNotified,
            zone = zone
        )

        assertEquals(millis(LocalDate.of(2026, 6, 4), LocalTime.of(13, 0)), next)
    }

    @Test
    fun overdueFollowUpMovesOutOfQuietHours() {
        val now = millis(LocalDate.of(2026, 6, 4), LocalTime.of(23, 0))

        val next = OverdueReminderPolicy.nextOverdueFollowUp(
            nowUtc = now,
            lastNotifiedUtc = null,
            zone = zone
        )

        assertEquals(millis(LocalDate.of(2026, 6, 5), LocalTime.of(6, 0)), next)
    }

    @Test
    fun quietTimeRecognizesOvernightWindow() {
        assertTrue(OverdueReminderPolicy.isQuietTime(millis(LocalDate.of(2026, 6, 4), LocalTime.of(22, 0)), zone))
        assertTrue(OverdueReminderPolicy.isQuietTime(millis(LocalDate.of(2026, 6, 5), LocalTime.of(5, 59)), zone))
    }

    private fun millis(date: LocalDate, time: LocalTime): Long =
        ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
}
