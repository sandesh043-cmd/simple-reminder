package com.simplereminder.data.repository

import com.simplereminder.data.local.ReminderDao
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.data.sync.FirestoreDataSource
import com.simplereminder.data.sync.FirestoreSyncManager
import com.simplereminder.notifications.AlarmScheduler
import com.simplereminder.util.RecurrenceCalculator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Phase 3: sync-aware repository that writes to Room (local-first) and marks
 * rows as unsynced so [FirestoreSyncManager] / [OfflineSyncWorker] push them upstream.
 *
 * Reads come purely from Room (single source of truth for the UI).
 * Firestore changes flow in via the real-time listener in [FirestoreSyncManager].
 */
@Singleton
class SyncAwareReminderRepository @Inject constructor(
    private val dao: ReminderDao,
    private val alarmScheduler: AlarmScheduler,
    private val auth: FirebaseAuth,
    private val firestoreDataSource: FirestoreDataSource
) : ReminderRepository {

    override fun getAllReminders(): Flow<List<ReminderEntity>> =
        dao.getAllReminders()

    override fun getOverdueReminders(): Flow<List<ReminderEntity>> =
        dao.getOverdueReminders(System.currentTimeMillis())

    override fun getUpcomingReminders(): Flow<List<ReminderEntity>> =
        dao.getUpcomingActiveReminders(System.currentTimeMillis())

    override fun getCompletedReminders(): Flow<List<ReminderEntity>> =
        dao.getCompletedReminders()

    override suspend fun getReminderById(id: String): ReminderEntity? =
        dao.getReminderById(id)

    override suspend fun addReminder(entity: ReminderEntity) {
        // Write to Room marked as unsynced
        val toInsert = entity.copy(isSynced = false)
        dao.upsert(toInsert)
        alarmScheduler.schedule(toInsert)

        // Optimistic Firestore write (best-effort; OfflineSyncWorker is fallback)
        tryFirestoreWrite {
            firestoreDataSource.createReminder(it, toInsert)
            dao.updateSyncStatus(toInsert.id, synced = true)
        }
    }

    override suspend fun updateReminder(entity: ReminderEntity) {
        val updated = entity.copy(
            updatedAtUtc = System.currentTimeMillis(),
            isSynced = false
        )
        dao.upsert(updated)
        alarmScheduler.cancel(updated.id, updated.alarmRequestCode)
        alarmScheduler.schedule(updated)

        tryFirestoreWrite {
            firestoreDataSource.upsertReminder(it, updated)
            dao.updateSyncStatus(updated.id, synced = true)
        }
    }

    override suspend fun deleteReminder(id: String) {
        val existing = dao.getReminderById(id) ?: return
        alarmScheduler.cancel(id, existing.alarmRequestCode)

        val tombstoned = existing.copy(
            status = "deleted",
            isDeleted = true,
            updatedAtUtc = System.currentTimeMillis(),
            isSynced = false
        )
        dao.upsert(tombstoned)

        tryFirestoreWrite {
            firestoreDataSource.deleteReminder(it, id)
            dao.updateSyncStatus(id, synced = true)
        }
    }

    override suspend fun completeReminder(id: String) {
        val existing = dao.getReminderById(id) ?: return
        val now = System.currentTimeMillis()

        val updated = if (existing.repeat == "one-off") {
            existing.copy(
                status = "completed",
                snoozedUntilUtc = null,
                completedAtUtc = now,
                updatedAtUtc = now,
                isSynced = false
            )
        } else {
            val nextDateTimeUtc = RecurrenceCalculator.calculateNextOccurrence(
                currentDateUtc = existing.dateTimeUtc,
                repeat = existing.repeat,
                localHour = existing.localHour,
                localMinute = existing.localMinute,
                timeZone = existing.timeZone
            )
            existing.copy(
                dateTimeUtc = nextDateTimeUtc,
                status = "active",
                snoozedUntilUtc = null,
                updatedAtUtc = now,
                isSynced = false
            )
        }

        dao.upsert(updated)
        alarmScheduler.cancel(id, existing.alarmRequestCode)
        if (updated.status != "completed") {
            alarmScheduler.schedule(updated)
        }

        tryFirestoreWrite {
            firestoreDataSource.upsertReminder(it, updated)
            dao.updateSyncStatus(updated.id, synced = true)
        }
    }

    override suspend fun uncompleteReminder(id: String) {
        val existing = dao.getReminderById(id) ?: return
        val restored = existing.copy(
            status = "active",
            snoozedUntilUtc = null,
            completedAtUtc = null,
            updatedAtUtc = System.currentTimeMillis(),
            isSynced = false
        )
        dao.upsert(restored)
        alarmScheduler.schedule(restored)

        tryFirestoreWrite {
            firestoreDataSource.upsertReminder(it, restored)
            dao.updateSyncStatus(restored.id, synced = true)
        }
    }

    override suspend fun snoozeReminder(id: String, minutes: Int) {
        val existing = dao.getReminderById(id) ?: return
        val snoozeUntil = System.currentTimeMillis() + minutes * 60 * 1000L
        val snoozed = existing.copy(
            status = "snoozed",
            snoozedUntilUtc = snoozeUntil,
            updatedAtUtc = System.currentTimeMillis(),
            isSynced = false
        )
        dao.upsert(snoozed)
        alarmScheduler.cancel(id, existing.alarmRequestCode)
        alarmScheduler.schedule(snoozed)

        tryFirestoreWrite {
            firestoreDataSource.upsertReminder(it, snoozed)
            dao.updateSyncStatus(snoozed.id, synced = true)
        }
    }

    override suspend fun getNextAlarmRequestCode(): Int {
        val max = dao.getMaxAlarmRequestCode() ?: 0
        return max + 1
    }

    /**
     * Best-effort Firestore write. If the user isn't signed in or the network
     * is down, the row stays unsynced and [OfflineSyncWorker] picks it up later.
     */
    private suspend fun tryFirestoreWrite(block: suspend (uid: String) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        try {
            block(uid)
        } catch (_: Exception) {
            // Silent: OfflineSyncWorker will retry
        }
    }
}
