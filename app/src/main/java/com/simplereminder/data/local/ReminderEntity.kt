package com.simplereminder.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.simplereminder.domain.model.Reminder
import com.simplereminder.domain.model.ReminderCategory
import com.simplereminder.domain.model.ReminderStatus
import com.simplereminder.domain.model.RepeatPattern
import java.time.Instant
import java.time.ZoneId

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "text")
    val text: String,

    @ColumnInfo(name = "date_time_utc")
    val dateTimeUtc: Long, // UTC epoch millis

    @ColumnInfo(name = "repeat")
    val repeat: String,

    @ColumnInfo(name = "category")
    val category: String,

    @ColumnInfo(name = "status")
    val status: String, // "active", "completed", "snoozed", "deleted"

    @ColumnInfo(name = "snoozed_until_utc")
    val snoozedUntilUtc: Long? = null,

    @ColumnInfo(name = "created_at_utc")
    val createdAtUtc: Long,

    @ColumnInfo(name = "completed_at_utc")
    val completedAtUtc: Long? = null,

    @ColumnInfo(name = "last_notified_utc")
    val lastNotifiedUtc: Long? = null,

    @ColumnInfo(name = "updated_at_utc")
    val updatedAtUtc: Long,

    @ColumnInfo(name = "time_zone")
    val timeZone: String, // IANA e.g. "America/New_York"

    @ColumnInfo(name = "local_hour")
    val localHour: Int, // 0-23

    @ColumnInfo(name = "local_minute")
    val localMinute: Int, // 0-59

    @ColumnInfo(name = "device_source")
    val deviceSource: String = "android",

    // --- Local-only fields (not synced to Firestore) ---

    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = true,

    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,

    /** Stable numeric ID for AlarmManager PendingIntent request code. */
    @ColumnInfo(name = "alarm_request_code")
    val alarmRequestCode: Int = 0
) {
    fun toDomainModel(): Reminder = Reminder(
        id = id,
        text = text,
        dateTimeUtc = Instant.ofEpochMilli(dateTimeUtc),
        repeat = RepeatPattern.fromKey(repeat),
        category = ReminderCategory.fromKey(category),
        status = ReminderStatus.fromKey(status),
        snoozedUntilUtc = snoozedUntilUtc?.let { Instant.ofEpochMilli(it) },
        createdAtUtc = Instant.ofEpochMilli(createdAtUtc),
        completedAtUtc = completedAtUtc?.let { Instant.ofEpochMilli(it) },
        lastNotifiedUtc = lastNotifiedUtc?.let { Instant.ofEpochMilli(it) },
        updatedAtUtc = Instant.ofEpochMilli(updatedAtUtc),
        timeZone = try { ZoneId.of(timeZone) } catch (_: Exception) { ZoneId.systemDefault() },
        localHour = localHour,
        localMinute = localMinute,
        deviceSource = deviceSource
    )

    companion object {
        fun fromDomainModel(reminder: Reminder, alarmRequestCode: Int, isSynced: Boolean = true): ReminderEntity =
            ReminderEntity(
                id = reminder.id,
                text = reminder.text,
                dateTimeUtc = reminder.dateTimeUtc.toEpochMilli(),
                repeat = reminder.repeat.key,
                category = reminder.category.key,
                status = reminder.status.key,
                snoozedUntilUtc = reminder.snoozedUntilUtc?.toEpochMilli(),
                createdAtUtc = reminder.createdAtUtc.toEpochMilli(),
                completedAtUtc = reminder.completedAtUtc?.toEpochMilli(),
                lastNotifiedUtc = reminder.lastNotifiedUtc?.toEpochMilli(),
                updatedAtUtc = reminder.updatedAtUtc.toEpochMilli(),
                timeZone = reminder.timeZone.id,
                localHour = reminder.localHour,
                localMinute = reminder.localMinute,
                deviceSource = reminder.deviceSource,
                isSynced = isSynced,
                alarmRequestCode = alarmRequestCode
            )
    }
}
