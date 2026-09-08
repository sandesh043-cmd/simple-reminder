package com.simplereminder.auth

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.messaging.FirebaseMessaging
import com.simplereminder.R
import com.simplereminder.data.sync.FirestoreDataSource
import com.simplereminder.data.sync.FirestoreSyncManager
import com.simplereminder.data.sync.OfflineSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages Firebase Auth + Google Sign-In lifecycle.
 * On sign-in: registers FCM token, starts Firestore listener, enqueues periodic sync.
 * On sign-out: removes FCM token, stops listener, cancels sync.
 */
@Singleton
class AuthManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: FirebaseAuth,
    private val firestoreDataSource: FirestoreDataSource,
    private val syncManager: FirestoreSyncManager
) {
    companion object {
        private const val TAG = "AuthManager"
    }

    private val _currentUser = MutableStateFlow(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    val isSignedIn: Boolean get() = auth.currentUser != null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _currentUser.value = firebaseAuth.currentUser
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    /** Build a Google Sign-In intent to launch from the Activity. */
    fun getGoogleSignInClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    /**
     * Exchange a Google ID token for a Firebase credential.
     * Call this from the Activity result callback.
     */
    suspend fun firebaseAuthWithGoogle(idToken: String): FirebaseUser? {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user
            if (user != null) {
                onSignInSuccess(user)
            }
            user
        } catch (e: Exception) {
            Log.e(TAG, "Firebase auth with Google failed", e)
            null
        }
    }

    /** Post-sign-in setup: FCM token, Firestore listener, periodic sync. */
    private suspend fun onSignInSuccess(user: FirebaseUser) {
        Log.d(TAG, "Sign-in success: ${user.uid}")

        // Register FCM token
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            val deviceId = getDeviceId()
            firestoreDataSource.registerFcmToken(user.uid, deviceId, token, "android")
            Log.d(TAG, "FCM token registered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register FCM token", e)
        }

        // Start real-time Firestore listener
        syncManager.startListening()

        // Enqueue periodic offline sync
        OfflineSyncWorker.enqueuePeriodicSync(context)
    }

    /**
     * Call this on app start if user is already signed in to resume sync.
     */
    suspend fun resumeSessionIfSignedIn() {
        val user = auth.currentUser ?: return
        onSignInSuccess(user)
    }

    /** Sign out: clean up FCM token, stop sync. */
    suspend fun signOut() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            try {
                val deviceId = getDeviceId()
                firestoreDataSource.removeFcmToken(uid, deviceId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to remove FCM token", e)
            }
        }

        syncManager.stopListening()
        OfflineSyncWorker.cancelPeriodicSync(context)
        getGoogleSignInClient().signOut().await()
        auth.signOut()
        Log.d(TAG, "Signed out")
    }

    @Suppress("HardwareIds")
    private fun getDeviceId(): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "unknown_device"
    }
}
