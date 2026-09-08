package com.simplereminder.data.sync

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.simplereminder.data.local.ReminderEntity
import java.time.ZoneId

/**
 * Converts between Firestore documents and [ReminderEntity].
 *
 * Firestore schema (users/{uid}/reminders/{id}):
 *   text, dateTime (Timestamp), repeat, category, status,
 *   snoozedUntil (Timestamp?), createdAt (Timestamp), completedAt (Timestamp?),
 *   lastNotified (Timestamp?), updatedAt (Timestamp), timeZone, localHour, localMinute,
 *   deviceSource, deletedAt (Timestamp?)
 *
 * Handles backward-compatibility for documents created before new fields were added.
 */
object FirestoreMapper {

    /**
     * Parse a Firestore [DocumentSnapshot] into a [ReminderEntity].
     * Returns null if the document is missing or fundamentally invalid.
     */
    fun fromDocument(doc: DocumentSnapshot, existingAlarmRequestCode: Int? = null): ReminderEntity? {
        if (!doc.exists()) return null

        val id = doc.id
        val text = doc.getString("text") ?: return null
        val dateTime = doc.getTimestamp("dateTime") ?: return null
        val repeat = doc.getString("repeat") ?: "one-off"
        val category = doc.getString("category") ?: "none"
        val status = doc.getString("status") ?: "active"
        val createdAt = doc.getTimestamp("createdAt") ?: dateTime
        val updatedAt = doc.getTimestamp("updatedAt") ?: createdAt

        val snoozedUntil = doc.getTimestamp("snoozedUntil")
        val completedAt = doc.getTimestamp("completedAt")
        val lastNotified = doc.getTimestamp("lastNotified")

        // New Phase 3 fields — handle missing gracefully
        val timeZone = doc.getString("timeZone")
            ?: ZoneId.systemDefault().id
        val zone = try { ZoneId.of(timeZone) } catch (_: Exception) { ZoneId.systemDefault() }
        val fallbackLocalDateTime = dateTime.toDate().toInstant().atZone(zone)
        val localHour = doc.getLong("localHour")?.toInt()
            ?: fallbackLocalDateTime.hour
        val localMinute = doc.getLong("localMinute")?.toInt()
            ?: fallbackLocalDateTime.minute
        val deviceSource = doc.getString("deviceSource") ?: "web"

        val deletedAt = doc.getTimestamp("deletedAt")
        val isDeleted = deletedAt != null || status == "deleted"

        return ReminderEntity(
            id = id,
            text = text,
            dateTimeUtc = dateTime.toDate().time,
            repeat = repeat,
            category = category,
            status = if (isDeleted) "deleted" else status,
            snoozedUntilUtc = snoozedUntil?.toDate()?.time,
            createdAtUtc = createdAt.toDate().time,
            completedAtUtc = completedAt?.toDate()?.time,
            lastNotifiedUtc = lastNotified?.toDate()?.time,
            updatedAtUtc = updatedAt.toDate().time,
            timeZone = timeZone,
            localHour = localHour,
            localMinute = localMinute,
            deviceSource = deviceSource,
            isSynced = true, // came from server
            isDeleted = isDeleted,
            alarmRequestCode = existingAlarmRequestCode ?: 0
        )
    }

    /**
     * Convert a [ReminderEntity] to a Firestore document map for updates.
     *
     * Uses the entity's local [ReminderEntity.updatedAtUtc] instead of
     * [FieldValue.serverTimestamp] so that the value in Firestore exactly
     * matches what is stored in Room.  This prevents the sync listener from
     * seeing the remote as "newer" (server timestamp > local timestamp) and
     * unnecessarily overwriting local data — which was the root cause of
     * reminders losing their dates after APK installs.
     */
    fun toDocumentMap(entity: ReminderEntity): Map<String, Any?> = buildMap {
        put("text", entity.text)
        put("dateTime", Timestamp(java.util.Date(entity.dateTimeUtc)))
        put("repeat", entity.repeat)
        put("category", entity.category)
        put("status", entity.status)
        put("snoozedUntil", entity.snoozedUntilUtc?.let { Timestamp(java.util.Date(it)) })
        put("createdAt", Timestamp(java.util.Date(entity.createdAtUtc)))
        put("completedAt", entity.completedAtUtc?.let { Timestamp(java.util.Date(it)) })
        put("lastNotified", entity.lastNotifiedUtc?.let { Timestamp(java.util.Date(it)) })
        put("updatedAt", Timestamp(java.util.Date(entity.updatedAtUtc)))
        put("timeZone", entity.timeZone)
        put("localHour", entity.localHour)
        put("localMinute", entity.localMinute)
        put("deviceSource", entity.deviceSource)
        if (entity.isDeleted) {
            put("deletedAt", FieldValue.serverTimestamp())
        } else {
            put("deletedAt", FieldValue.delete())
        }
    }

    /**
     * Convert for a brand-new document. Includes createdAt as server timestamp.
     */
    fun toNewDocumentMap(entity: ReminderEntity): Map<String, Any?> = buildMap {
        putAll(toDocumentMap(entity))
        put("createdAt", FieldValue.serverTimestamp())
        put("deletedAt", null)
    }
}
