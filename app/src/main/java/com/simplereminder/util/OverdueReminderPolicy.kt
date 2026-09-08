package com.simplereminder.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object OverdueReminderPolicy {
    private const val TWO_HOURS_MILLIS = 2 * 60 * 60 * 1000L
    const val MIN_FOLLOW_UP_DELAY_MILLIS = 60 * 1000L
    private const val QUIET_START_HOUR = 22
    private const val QUIET_END_HOUR = 6

    fun isQuietTime(
        utcMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val hour = Instant.ofEpochMilli(utcMillis).atZone(zone).hour
        return hour >= QUIET_START_HOUR || hour < QUIET_END_HOUR
    }

    fun nextAfterNotification(
        notifiedAtUtc: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        return moveOutOfQuietHours(notifiedAtUtc + TWO_HOURS_MILLIS, zone)
    }

    fun nextAllowedTime(
        utcMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        return moveOutOfQuietHours(utcMillis, zone)
    }

    fun nextOverdueFollowUp(
        nowUtc: Long = System.currentTimeMillis(),
        lastNotifiedUtc: Long?,
        minDelayMillis: Long = 0L,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val earliestFromNow = nowUtc + maxOf(minDelayMillis, MIN_FOLLOW_UP_DELAY_MILLIS)
        val intervalCandidate = lastNotifiedUtc?.plus(TWO_HOURS_MILLIS) ?: earliestFromNow
        return moveOutOfQuietHours(maxOf(intervalCandidate, earliestFromNow), zone)
    }

    private fun moveOutOfQuietHours(utcMillis: Long, zone: ZoneId): Long {
        val zoned = Instant.ofEpochMilli(utcMillis).atZone(zone)
        if (!isQuietTime(utcMillis, zone)) return utcMillis

        val wakeDate = if (zoned.hour >= QUIET_START_HOUR) {
            zoned.toLocalDate().plusDays(1)
        } else {
            zoned.toLocalDate()
        }

        return ZonedDateTime.of(wakeDate, LocalTime.of(QUIET_END_HOUR, 0), zone)
            .toInstant()
            .toEpochMilli()
    }
}



