package com.simplereminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.simplereminder.data.local.ReminderDao
import com.simplereminder.util.OverdueReminderPolicy
import com.simplereminder.util.RecurrenceCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives AlarmManager broadcasts when a reminder fires, and handles
 * notification action buttons (Snooze / Done).
 */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ALARM_FIRED = "com.simplereminder.ALARM_FIRED"
    }

    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_ID) ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_ALARM_FIRED -> handleAlarmFired(reminderId)
                    NotificationHelper.ACTION_SNOOZE -> handleSnooze(reminderId)
                    NotificationHelper.ACTION_DONE -> handleDone(reminderId)
                }
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Error handling alarm", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAlarmFired(reminderId: String) {
        val reminder = reminderDao.getReminderById(reminderId) ?: return
        if (reminder.isDeleted || reminder.status == "deleted" || reminder.status == "completed") return

        val now = System.currentTimeMillis()
        Log.d("AlarmReceiver", "Alarm fired for: ${reminder.text}")

        if (OverdueReminderPolicy.isQuietTime(now)) {
            val nextAllowed = OverdueReminderPolicy.nextAllowedTime(now)
            alarmScheduler.scheduleOverdueFollowUpAt(reminder, nextAllowed)
            Log.d("AlarmReceiver", "Quiet hours; rescheduled ${reminder.text} for $nextAllowed")
            return
        }

        notificationHelper.showReminderNotification(reminder)

        // Keep the original due date. Recurring reminders only advance when the
        // user explicitly marks them done, avoiding double-advancing.
        val updated = reminder.copy(
            status = "active",
            snoozedUntilUtc = null,
            lastNotifiedUtc = now,
            updatedAtUtc = now,
            isSynced = false
        )
        reminderDao.upsert(updated)

        val nextOverdueNudge = OverdueReminderPolicy.nextAfterNotification(now)
        alarmScheduler.scheduleOverdueFollowUpAt(updated, nextOverdueNudge)
    }

    private suspend fun handleSnooze(reminderId: String) {
        val reminder = reminderDao.getReminderById(reminderId) ?: return

        val snoozeUntil = System.currentTimeMillis() + 60 * 60 * 1000L
        val snoozed = reminder.copy(
            status = "snoozed",
            snoozedUntilUtc = snoozeUntil,
            updatedAtUtc = System.currentTimeMillis(),
            isSynced = false
        )
        reminderDao.upsert(snoozed)
        alarmScheduler.cancel(reminder.id, reminder.alarmRequestCode)
        alarmScheduler.schedule(snoozed)

        notificationHelper.cancelNotification(reminder.alarmRequestCode)
        Log.d("AlarmReceiver", "Snoozed ${reminder.text} for 1 hour")
    }

    private suspend fun handleDone(reminderId: String) {
        val reminder = reminderDao.getReminderById(reminderId) ?: return
        val now = System.currentTimeMillis()

        alarmScheduler.cancel(reminder.id, reminder.alarmRequestCode)

        if (reminder.repeat == "one-off") {
            val completed = reminder.copy(
                status = "completed",
                snoozedUntilUtc = null,
                completedAtUtc = now,
                updatedAtUtc = now,
                isSynced = false
            )
            reminderDao.upsert(completed)
        } else {
            val nextDateTimeUtc = RecurrenceCalculator.calculateNextOccurrence(
                currentDateUtc = reminder.dateTimeUtc,
                repeat = reminder.repeat,
                localHour = reminder.localHour,
                localMinute = reminder.localMinute,
                timeZone = reminder.timeZone
            )
            val next = reminder.copy(
                dateTimeUtc = nextDateTimeUtc,
                status = "active",
                snoozedUntilUtc = null,
                updatedAtUtc = now,
                isSynced = false
            )
            reminderDao.upsert(next)
            alarmScheduler.schedule(next)
        }

        notificationHelper.cancelNotification(reminder.alarmRequestCode)
        Log.d("AlarmReceiver", "Completed ${reminder.text}")
    }
}
