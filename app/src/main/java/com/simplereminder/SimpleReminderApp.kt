package com.simplereminder

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.simplereminder.auth.AuthManager
import com.simplereminder.notifications.HolidayNotificationScheduler
import com.simplereminder.notifications.NotificationHelper
import com.simplereminder.util.AppUpdateTracker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SimpleReminderApp : Application(), Configuration.Provider {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var holidayNotificationScheduler: HolidayNotificationScheduler
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var authManager: AuthManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppUpdateTracker.markVersionChangeIfNeeded(this)
        notificationHelper.createNotificationChannels()
        holidayNotificationScheduler.createNotificationChannel()
        holidayNotificationScheduler.scheduleUpcomingHolidayReminders()

        // Resume Firestore sync if user is already signed in
        appScope.launch {
            try {
                authManager.resumeSessionIfSignedIn()
            } catch (e: Exception) {
                Log.e("SimpleReminderApp", "Failed to resume session", e)
            }
        }
    }

    /** Provide custom WorkManager configuration with Hilt worker factory. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(Log.INFO)
            .build()
}
