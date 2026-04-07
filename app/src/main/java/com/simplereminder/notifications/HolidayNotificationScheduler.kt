package com.simplereminder.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.simplereminder.MainActivity
import com.simplereminder.R
import com.simplereminder.ui.screens.calendar.AustralianHolidays
import com.simplereminder.ui.screens.calendar.HolidayType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules notifications 3 days before National and Victoria public holidays.
 * Fires at 9:00 AM Melbourne time on the reminder day.
 */
@Singleton
class HolidayNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_HOLIDAYS = "holiday_reminders"
        const val ACTION_HOLIDAY_REMINDER = "com.simplereminder.HOLIDAY_REMINDER"
        const val EXTRA_HOLIDAY_NAME = "HOLIDAY_NAME"
        const val EXTRA_HOLIDAY_DATE = "HOLIDAY_DATE"
        const val EXTRA_HOLIDAY_DESC = "HOLIDAY_DESC"
        private const val BASE_REQUEST_CODE = 900_000
    }

    fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_HOLIDAYS,
            "Holiday Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for upcoming Australian public holidays"
        }
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    /**
     * Schedule reminders for all upcoming public holidays (National + Victoria)
     * that are within the next 90 days.
     */
    fun scheduleUpcomingHolidayReminders() {
        val today = LocalDate.now()
        val zone = ZoneId.of("Australia/Melbourne")
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Get holidays for this year and next year
        val holidays = AustralianHolidays.getHolidaysForYear(today.year) +
            AustralianHolidays.getHolidaysForYear(today.year + 1)

        // Only schedule for National and Victoria holidays (not Melbourne events)
        val publicHolidays = holidays.filter {
            it.type == HolidayType.NATIONAL || it.type == HolidayType.VICTORIA
        }

        var requestCodeOffset = 0
        for (holiday in publicHolidays) {
            // Reminder date = 3 days before the holiday
            val reminderDate = holiday.date.minusDays(3)

            // Skip if reminder date is in the past or more than 90 days away
            if (reminderDate.isBefore(today) || reminderDate.isAfter(today.plusDays(90))) {
                continue
            }

            // Fire at 9:00 AM Melbourne time
            val triggerTime = ZonedDateTime.of(reminderDate, LocalTime.of(9, 0), zone)
                .toInstant().toEpochMilli()

            // Skip if trigger time is in the past
            if (triggerTime <= System.currentTimeMillis()) continue

            val intent = Intent(context, HolidayReminderReceiver::class.java).apply {
                action = ACTION_HOLIDAY_REMINDER
                putExtra(EXTRA_HOLIDAY_NAME, holiday.name)
                putExtra(EXTRA_HOLIDAY_DATE, holiday.date.toString())
                putExtra(EXTRA_HOLIDAY_DESC, holiday.description)
            }

            val requestCode = BASE_REQUEST_CODE + requestCodeOffset++
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
                Log.d("HolidayScheduler", "Scheduled reminder for ${holiday.name} on $reminderDate")
            } catch (e: SecurityException) {
                // Fallback to inexact alarm
                try {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                } catch (_: Exception) {
                    Log.e("HolidayScheduler", "Cannot schedule alarm for ${holiday.name}")
                }
            }
        }
    }
}

/**
 * Receives holiday reminder alarms and shows a notification.
 */
class HolidayReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != HolidayNotificationScheduler.ACTION_HOLIDAY_REMINDER) return

        val holidayName = intent.getStringExtra(HolidayNotificationScheduler.EXTRA_HOLIDAY_NAME) ?: return
        val holidayDate = intent.getStringExtra(HolidayNotificationScheduler.EXTRA_HOLIDAY_DATE) ?: ""
        val holidayDesc = intent.getStringExtra(HolidayNotificationScheduler.EXTRA_HOLIDAY_DESC) ?: ""

        val parsedDate = try {
            LocalDate.parse(holidayDate)
        } catch (_: Exception) { null }

        val dateText = parsedDate?.let {
            val formatter = java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM")
            it.format(formatter)
        } ?: holidayDate

        // Tap intent opens the app
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, HolidayNotificationScheduler.CHANNEL_HOLIDAYS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Public Holiday in 3 days")
            .setContentText("$holidayName - $dateText")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "$holidayName is on $dateText.\n$holidayDesc"
            ))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(holidayName.hashCode(), notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }
}
