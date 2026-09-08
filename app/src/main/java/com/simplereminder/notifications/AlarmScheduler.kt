package com.simplereminder.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.util.OverdueReminderPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps [AlarmManager] to schedule/cancel exact alarms for reminders.
 *
 * Each reminder gets a single [PendingIntent] identified by:
 *   - A stable request code stored in [ReminderEntity.alarmRequestCode]
 *   - A data URI `reminder://simplereminder/{reminderId}` for additional uniqueness
 *
 * Alarms use [AlarmManager.RTC_WAKEUP] with [setExactAndAllowWhileIdle] so they
 * fire even during Doze.
 */
@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Schedule (or reschedule) an exact alarm for [reminder].
     * Only schedules if the trigger time is in the future and the reminder is
     * active or snoozed.
     */
    fun schedule(reminder: ReminderEntity) {
        if (reminder.status != "active" && reminder.status != "snoozed") return

        val triggerUtcMillis = if (reminder.status == "snoozed" && reminder.snoozedUntilUtc != null) {
            reminder.snoozedUntilUtc
        } else {
            reminder.dateTimeUtc
        }

        val now = System.currentTimeMillis()
        if (triggerUtcMillis <= now) {
            Log.d("AlarmScheduler", "${reminder.id} is overdue; scheduling follow-up instead of dropping it")
            scheduleOverdueFollowUp(reminder, nowUtc = now)
            return
        }

        scheduleAt(reminder, triggerUtcMillis, "alarm")
    }

    /**
     * Schedule the next overdue nudge for an active reminder. This never changes
     * the reminder's stored date/time; it only registers an AlarmManager alarm.
     */
    fun scheduleOverdueFollowUp(
        reminder: ReminderEntity,
        nowUtc: Long = System.currentTimeMillis(),
        minDelayMillis: Long = 0L
    ) {
        if (reminder.isDeleted || reminder.status == "deleted" || reminder.status == "completed") return

        val triggerUtcMillis = OverdueReminderPolicy.nextOverdueFollowUp(
            nowUtc = nowUtc,
            lastNotifiedUtc = reminder.lastNotifiedUtc,
            minDelayMillis = minDelayMillis
        )

        scheduleAt(reminder, triggerUtcMillis, "overdue follow-up")
    }

    fun scheduleOverdueFollowUpAt(reminder: ReminderEntity, triggerUtcMillis: Long) {
        if (reminder.isDeleted || reminder.status == "deleted" || reminder.status == "completed") return
        scheduleAt(reminder, triggerUtcMillis, "overdue follow-up")
    }

    private fun scheduleAt(reminder: ReminderEntity, triggerUtcMillis: Long, reason: String) {
        if (triggerUtcMillis <= System.currentTimeMillis()) {
            Log.d("AlarmScheduler", "Skipping past $reason for ${reminder.id}")
            return
        }

        val pendingIntent = buildPendingIntent(reminder)

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerUtcMillis,
                    pendingIntent
                )
            } else {
                // Fallback: inexact but still fires during idle
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerUtcMillis,
                    pendingIntent
                )
            }
            Log.d("AlarmScheduler", "Scheduled $reason for ${reminder.id} at $triggerUtcMillis")
        } catch (e: SecurityException) {
            Log.e("AlarmScheduler", "Cannot schedule exact alarm", e)
        }
    }

    /** Cancel a previously scheduled alarm for [reminderId] with [requestCode]. */
    fun cancel(reminderId: String, requestCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_FIRED
            data = Uri.parse("reminder://simplereminder/$reminderId")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
            Log.d("AlarmScheduler", "Cancelled alarm for $reminderId")
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun buildPendingIntent(reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_FIRED
            putExtra(NotificationHelper.EXTRA_REMINDER_ID, reminder.id)
            data = Uri.parse("reminder://simplereminder/${reminder.id}")
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.alarmRequestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

