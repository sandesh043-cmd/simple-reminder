package com.simplereminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.simplereminder.data.local.ReminderDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reschedules all active alarms after device reboot, app update, or
 * timezone/time change.
 *
 * CRITICAL SAFETY RULE: This receiver must NEVER modify dateTimeUtc or
 * write to the Room database.  All dates are stored in UTC epoch millis
 * which are timezone-independent.  Writing here races with
 * FirestoreSyncManager and historically corrupted reminder dates
 * (ACTION_DATE_CHANGED fires at midnight every day and was resetting
 * all future reminders to today).
 *
 * The ONLY job here is to re-register AlarmManager alarms that the OS
 * cleared on reboot / package update / timezone change.
 *
 * Handles:
 *   - [Intent.ACTION_BOOT_COMPLETED]
 *   - [Intent.ACTION_MY_PACKAGE_REPLACED]
 *   - [Intent.ACTION_TIMEZONE_CHANGED]
 *   - [Intent.ACTION_TIME_CHANGED]
 *   - [Intent.ACTION_DATE_CHANGED]
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d("BootReceiver", "Received: $action")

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
        var skippedCount = 0

        for (reminder in reminders) {
            // Just re-register every alarm with AlarmManager using the existing
            // dateTimeUtc / snoozedUntilUtc.  AlarmScheduler.schedule() will
            // skip any alarm whose trigger time is already in the past.
            // Overdue reminders appear in the Overdue section when the user
            // opens the app — no need to fire them here.
            alarmScheduler.schedule(reminder)

            val triggerTime = if (reminder.status == "snoozed" && reminder.snoozedUntilUtc != null) {
                reminder.snoozedUntilUtc
            } else {
                reminder.dateTimeUtc
            }

            if (triggerTime > now) {
                scheduledCount++
            } else {
                skippedCount++
            }
        }

        Log.d("BootReceiver", "Done: $scheduledCount scheduled, $skippedCount overdue/skipped")
    }
}
