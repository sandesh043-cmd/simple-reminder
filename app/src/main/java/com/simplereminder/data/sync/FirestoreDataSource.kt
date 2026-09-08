package com.simplereminder.data.sync

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.simplereminder.data.local.ReminderEntity
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Low-level Firestore operations for the `users/{uid}/reminders` subcollection.
 * Does NOT touch Room — that is [FirestoreSyncManager]'s job.
 */
@Singleton
class FirestoreDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private fun remindersCollection(uid: String) =
        firestore.collection("users").document(uid).collection("reminders")

    private fun userDocument(uid: String) =
        firestore.collection("users").document(uid)

    // ── Writes ──────────────────────────────────────────────────────

    /** Create or overwrite a reminder document (set with merge). */
    suspend fun upsertReminder(uid: String, entity: ReminderEntity) {
        val data = FirestoreMapper.toDocumentMap(entity)
        remindersCollection(uid).document(entity.id).set(data, SetOptions.merge()).await()
    }

    /** Create a brand-new reminder (includes server-side createdAt). */
    suspend fun createReminder(uid: String, entity: ReminderEntity) {
        val data = FirestoreMapper.toNewDocumentMap(entity)
        remindersCollection(uid).document(entity.id).set(data, SetOptions.merge()).await()
    }

    /** Tombstone-delete: sets deletedAt + status = deleted. */
    suspend fun deleteReminder(uid: String, reminderId: String) {
        val now = com.google.firebase.Timestamp.now()
        remindersCollection(uid).document(reminderId).set(
            mapOf(
                "deletedAt" to now,
                "status" to "deleted",
                "updatedAt" to now
            ),
            SetOptions.merge()
        ).await()
    }

    // ── Reads / listeners ──────────────────────────────────────────

    /**
     * Real-time snapshot listener emitting full [QuerySnapshot]s.
     * The caller (FirestoreSyncManager) is responsible for diffing / conflict resolution.
     */
    fun observeReminders(uid: String): Flow<QuerySnapshot> = callbackFlow {
        val registration: ListenerRegistration = remindersCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot)
                }
            }
        awaitClose { registration.remove() }
    }

    // ── FCM token management ───────────────────────────────────────

    /**
     * Register this device's FCM token under `users/{uid}.fcmTokens.{deviceId}`.
     * Uses a map so multiple devices can coexist.
     */
    suspend fun registerFcmToken(uid: String, deviceId: String, token: String, platform: String = "android") {
        userDocument(uid).set(
            mapOf(
                "fcmTokens" to mapOf(
                    deviceId to mapOf(
                        "token" to token,
                        "platform" to platform,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ),
            SetOptions.merge()
        ).await()
    }

    /** Remove this device's token on sign-out. */
    suspend fun removeFcmToken(uid: String, deviceId: String) {
        userDocument(uid).update(
            "fcmTokens.$deviceId", FieldValue.delete()
        ).await()
    }
}
