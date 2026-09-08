package com.simplereminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.simplereminder.data.local.ReminderDao
import com.simplereminder.util.AppUpdateTracker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reschedules all active alarms after device reboot, app update, or
 * timezone/time change.
 *
 * CRITICAL SAFETY RULE: This receiver must NEVER modify dateTimeUtc or write
 * to the Room database. All dates are stored in UTC epoch millis which are
 * timezone-independent. Writing here historically corrupted reminder dates
 * because ACTION_DATE_CHANGED fires at midnight every day.
 *
 * The ONLY job here is to re-register AlarmManager alarms that the OS cleared.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d("BootReceiver", "Received: $action")

        if (action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            AppUpdateTracker.markPackageReplaced(context)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                rescheduleAll(action)
            } catch (e: Exception) {
                Log.e("BootReceiver", "Failed to reschedule alarms", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun rescheduleAll(action: String) {
        val reminders = reminderDao.getAllSchedulableReminders()
        val now = System.currentTimeMillis()
        Log.d("BootReceiver", "Rescheduling ${reminders.size} reminders after $action")

        var scheduledCount = 0

        for (reminder in reminders) {
            val triggerTime = if (reminder.status == "snoozed" && reminder.snoozedUntilUtc != null) {
                reminder.snoozedUntilUtc
            } else {
                reminder.dateTimeUtc
            }

            if (triggerTime > now) {
                alarmScheduler.schedule(reminder)
            } else {
                val staggerMillis = ((reminder.alarmRequestCode % 12).coerceAtLeast(0)) * 5 * 60 * 1000L
                alarmScheduler.scheduleOverdueFollowUp(
                    reminder = reminder,
                    nowUtc = now,
                    minDelayMillis = staggerMillis
                )
            }
            scheduledCount++
        }

        Log.d("BootReceiver", "Done: $scheduledCount scheduled")
    }
}
