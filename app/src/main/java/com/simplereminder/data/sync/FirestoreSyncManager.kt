package com.simplereminder.data.sync

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.QuerySnapshot
import com.simplereminder.data.local.ReminderDao
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.notifications.AlarmScheduler
import com.simplereminder.util.AppUpdateTracker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates bidirectional sync between Firestore and Room.
 *
 * Downstream (Firestore → Room):
 *   Real-time snapshot listener via [FirestoreDataSource.observeReminders].
 *   For each changed document, applies last-write-wins using updatedAtUtc.
 *   Schedules / cancels alarms based on the merged result.
 *
 * Upstream (Room → Firestore):
 *   Handled by [OfflineSyncWorker] which reads unsynced rows and pushes them.
 *   This class exposes [uploadPendingChanges] for on-demand sync.
 */
@Singleton
class FirestoreSyncManager @Inject constructor(
    private val firestoreDataSource: FirestoreDataSource,
    private val dao: ReminderDao,
    private val alarmScheduler: AlarmScheduler,
    private val auth: FirebaseAuth,
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "FirestoreSyncManager"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listenerJob: Job? = null

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    // ── Lifecycle ───────────────────────────────────────────────────

    /**
     * Start the real-time Firestore listener for the currently signed-in user.
     * Safe to call multiple times; stops previous listener first.
     */
    fun startListening() {
        stopListening()
        val uid = auth.currentUser?.uid ?: run {
            Log.w(TAG, "startListening called but no user signed in")
            _syncState.value = SyncState.Error("Not signed in")
            return
        }

        listenerJob = scope.launch {
            _syncState.value = SyncState.Syncing
            try {
                firestoreDataSource.observeReminders(uid).collect { snapshot ->
                    processSnapshot(snapshot)
                    _syncState.value = SyncState.Idle
                }
            } catch (e: Exception) {
                Log.e(TAG, "Listener error", e)
                _syncState.value = SyncState.Error(e.message ?: "Unknown")
            }
        }
        Log.d(TAG, "Started listening for uid=$uid")
    }

    /** Stop the real-time listener (e.g., on sign-out). */
    fun stopListening() {
        listenerJob?.cancel()
        listenerJob = null
        _syncState.value = SyncState.Idle
        Log.d(TAG, "Stopped listening")
    }

    // ── Downstream: Firestore → Room ────────────────────────────────

    private suspend fun processSnapshot(snapshot: QuerySnapshot) {
        for (change in snapshot.documentChanges) {
            when (change.type) {
                DocumentChange.Type.ADDED,
                DocumentChange.Type.MODIFIED -> mergeRemoteChange(change)
                DocumentChange.Type.REMOVED -> handleRemoteRemove(change)
            }
        }
    }

    /**
     * Last-write-wins merge: if the remote updatedAt > local updatedAt, apply remote.
     * If local is newer (user edited while offline), keep local — it will be
     * uploaded by [OfflineSyncWorker].
     */
    private suspend fun mergeRemoteChange(change: DocumentChange) {
        val doc = change.document
        val remoteId = doc.id

        val local = dao.getReminderById(remoteId)

        // Preserve the existing alarmRequestCode if we already have one
        val existingCode = local?.alarmRequestCode
        val remote = FirestoreMapper.fromDocument(doc, existingCode) ?: run {
            Log.w(TAG, "Could not parse doc $remoteId, skipping")
            return
        }

        // If remote is a tombstone
        if (remote.isDeleted) {
            if (local != null) {
                alarmScheduler.cancel(local.id, local.alarmRequestCode)
                // Mark local as deleted (tombstone) so it doesn't re-upload
                dao.upsert(local.copy(
                    status = "deleted",
                    isDeleted = true,
                    isSynced = true,
                    updatedAtUtc = remote.updatedAtUtc
                ))
            }
            return
        }

        if (local == null) {
            // Brand-new reminder from another device
            val code = (dao.getMaxAlarmRequestCode() ?: 0) + 1
            val entity = remote.copy(alarmRequestCode = code, isSynced = true)
            dao.upsert(entity)
            alarmScheduler.schedule(entity)
            Log.d(TAG, "Inserted new remote reminder $remoteId")
        } else if (!local.isSynced) {
            // Local has unsynced changes — local wins, will be uploaded later
            Log.d(TAG, "Skipping remote for $remoteId — local has pending changes")
        } else if (remote.updatedAtUtc > local.updatedAtUtc) {
            if (shouldProtectLocalScheduleAfterUpdate(local, remote)) {
                protectLocalSchedule(local, remote)
                return
            }

            // Remote is newer — apply it
            val merged = remote.copy(
                alarmRequestCode = local.alarmRequestCode,
                isSynced = true
            )
            dao.upsert(merged)
            // Reschedule alarm with updated data
            alarmScheduler.cancel(local.id, local.alarmRequestCode)
            if (merged.status == "active" || merged.status == "snoozed") {
                alarmScheduler.schedule(merged)
            }
            Log.d(TAG, "Applied remote update for $remoteId")
        } else {
            Log.d(TAG, "Remote $remoteId is not newer, skipping")
        }
    }

    private suspend fun protectLocalSchedule(local: ReminderEntity, remote: ReminderEntity) {
        val protectedLocal = local.copy(
            updatedAtUtc = maxOf(System.currentTimeMillis(), remote.updatedAtUtc + 1),
            isSynced = false
        )

        dao.upsert(protectedLocal)
        alarmScheduler.cancel(protectedLocal.id, protectedLocal.alarmRequestCode)
        alarmScheduler.schedule(protectedLocal)

        val uid = auth.currentUser?.uid
        if (uid != null) {
            try {
                firestoreDataSource.upsertReminder(uid, protectedLocal)
                dao.updateSyncStatus(protectedLocal.id, synced = true)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to re-upload protected schedule ${protectedLocal.id}", e)
            }
        }

        Log.w(TAG, "Protected local schedule for ${local.id} from suspicious post-update rollback")
    }

    private fun shouldProtectLocalScheduleAfterUpdate(
        local: ReminderEntity,
        remote: ReminderEntity
    ): Boolean {
        val now = System.currentTimeMillis()
        if (!AppUpdateTracker.isRecentlyPackageReplaced(context, now)) return false
        if (local.status != "active" && local.status != "snoozed") return false
        if (remote.status != "active" && remote.status != "snoozed") return false
        if (local.dateTimeUtc <= now) return false
        if (remote.dateTimeUtc >= local.dateTimeUtc) return false

        val zone = try { ZoneId.of(local.timeZone) } catch (_: Exception) { ZoneId.systemDefault() }
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val localDate = Instant.ofEpochMilli(local.dateTimeUtc).atZone(zone).toLocalDate()
        val remoteDate = Instant.ofEpochMilli(remote.dateTimeUtc).atZone(zone).toLocalDate()

        val sameScheduleShape = local.repeat == remote.repeat &&
            local.localHour == remote.localHour &&
            local.localMinute == remote.localMinute

        return sameScheduleShape &&
            localDate.isAfter(today) &&
            !remoteDate.isAfter(today)
    }

    /**
     * A REMOVED event means the document was hard-deleted in Firestore (from purge).
     * Hard-delete locally as well.
     */
    private suspend fun handleRemoteRemove(change: DocumentChange) {
        val id = change.document.id
        val local = dao.getReminderById(id)
        if (local != null) {
            alarmScheduler.cancel(local.id, local.alarmRequestCode)
            dao.hardDelete(id)
            Log.d(TAG, "Hard-deleted purged reminder $id")
        }
    }

    // ── Upstream: Room → Firestore ──────────────────────────────────

    /**
     * Push all unsynced local changes to Firestore. Called by [OfflineSyncWorker]
     * and can also be triggered manually (e.g., on FCM sync nudge).
     */
    suspend fun uploadPendingChanges() {
        val uid = auth.currentUser?.uid ?: return

        // Upload modified/new reminders
        val unsynced = dao.getUnsyncedReminders()
        for (entity in unsynced) {
            try {
                firestoreDataSource.upsertReminder(uid, entity)
                dao.updateSyncStatus(entity.id, synced = true)
                Log.d(TAG, "Uploaded reminder ${entity.id}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upload ${entity.id}", e)
            }
        }

        // Push tombstone deletes
        val pendingDeletes = dao.getPendingDeletes()
        for (entity in pendingDeletes) {
            try {
                firestoreDataSource.deleteReminder(uid, entity.id)
                dao.updateSyncStatus(entity.id, synced = true)
                Log.d(TAG, "Pushed delete for ${entity.id}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to push delete ${entity.id}", e)
            }
        }
    }

    /** Trigger an immediate sync (e.g., from FCM nudge). */
    fun triggerSync() {
        scope.launch {
            try {
                uploadPendingChanges()
            } catch (e: Exception) {
                Log.e(TAG, "Trigger sync failed", e)
            }
        }
    }
}

/** Observable sync state for UI indicators. */
sealed class SyncState {
    data object Idle : SyncState()
    data object Syncing : SyncState()
    data class Error(val message: String) : SyncState()
}
