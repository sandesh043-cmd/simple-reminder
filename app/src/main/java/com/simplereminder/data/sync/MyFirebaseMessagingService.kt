package com.simplereminder.data.sync

import android.provider.Settings
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles FCM messages for the Android app.
 *
 * On Android, FCM is used only for sync nudges — the Cloud Function sends
 * a data-only message telling the app to pull latest from Firestore.
 * Actual notification delivery is handled locally via AlarmManager.
 *
 * Also handles token refresh to keep the server's fcmTokens map up to date.
 */
@AndroidEntryPoint
class MyFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FCMService"
    }

    @Inject lateinit var firestoreDataSource: FirestoreDataSource

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Called when a new token is generated (first launch, token rotation, etc.).
     * Registers it under the current user's fcmTokens map in Firestore.
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token received")

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            val androidId = getAndroidDeviceId()
            serviceScope.launch {
                try {
                    firestoreDataSource.registerFcmToken(uid, androidId, token, "android")
                    Log.d(TAG, "Token registered for device $androidId")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to register token", e)
                }
            }
        } else {
            Log.d(TAG, "No logged-in user; skipping token registration")
        }
    }

    /**
     * Called when a data message is received.
     * Expected payload: { "type": "SYNC_NUDGE" }
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "Message received: ${message.data}")

        when (message.data["type"]) {
            "SYNC_NUDGE" -> {
                Log.d(TAG, "Received sync nudge, triggering immediate sync")
                OfflineSyncWorker.enqueueImmediateSync(applicationContext)
            }
            else -> {
                Log.d(TAG, "Unknown message type: ${message.data["type"]}")
            }
        }
    }

    @Suppress("HardwareIds")
    private fun getAndroidDeviceId(): String {
        return Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
            ?: "unknown_device"
    }
}
