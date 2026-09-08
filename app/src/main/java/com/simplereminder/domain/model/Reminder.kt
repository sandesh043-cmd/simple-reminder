package com.simplereminder.domain.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Domain model used by the UI layer. Mapped from [com.simplereminder.data.local.ReminderEntity].
 */
data class Reminder(
    val id: String,
    val text: String,
    val dateTimeUtc: Instant,
    val repeat: RepeatPattern,
    val category: ReminderCategory,
    val status: ReminderStatus,
    val snoozedUntilUtc: Instant?,
    val createdAtUtc: Instant,
    val completedAtUtc: Instant?,
    val lastNotifiedUtc: Instant?,
    val updatedAtUtc: Instant,
    val timeZone: ZoneId,
    val localHour: Int,
    val localMinute: Int,
    val deviceSource: String
) {
    /** The next fire time in the reminder's own timezone. */
    val localDateTime: ZonedDateTime
        get() = dateTimeUtc.atZone(timeZone)

    /** Effective trigger time accounting for snooze. */
    val effectiveTriggerUtc: Instant
        get() = if (status == ReminderStatus.SNOOZED && snoozedUntilUtc != null) {
            snoozedUntilUtc
        } else {
            dateTimeUtc
        }

    val isOverdue: Boolean
        get() = status == ReminderStatus.ACTIVE && dateTimeUtc.isBefore(Instant.now())

    val isRecurring: Boolean
        get() = repeat != RepeatPattern.ONE_OFF
}
