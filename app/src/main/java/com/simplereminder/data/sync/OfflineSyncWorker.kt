package com.simplereminder.data.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * WorkManager [CoroutineWorker] that pushes unsynced Room rows to Firestore.
 *
 * Runs:
 *  - Periodically (every 15 minutes, the minimum WorkManager interval)
 *  - On-demand when the app comes online or on FCM sync nudge
 *  - With network constraint so it doesn't waste battery offline
 */
@HiltWorker
class OfflineSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncManager: FirestoreSyncManager
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val TAG = "OfflineSyncWorker"
        private const val UNIQUE_PERIODIC = "offline_sync_periodic"
        private const val UNIQUE_ONE_SHOT = "offline_sync_one_shot"

        /** Enqueue periodic background sync (call once at app start / sign-in). */
        fun enqueuePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<OfflineSyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            Log.d(TAG, "Enqueued periodic sync")
        }

        /** Trigger an immediate one-shot sync (e.g., on FCM nudge or network restored). */
        fun enqueueImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<OfflineSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    UNIQUE_ONE_SHOT,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            Log.d(TAG, "Enqueued immediate sync")
        }

        /** Cancel periodic sync (e.g., on sign-out). */
        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC)
            Log.d(TAG, "Cancelled periodic sync")
        }
    }

    override suspend fun doWork(): Result {
        return try {
            syncManager.uploadPendingChanges()
            Log.d(TAG, "Sync completed successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Sync failed, will retry", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
