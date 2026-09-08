package com.simplereminder.util

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Checks and requests all permissions/settings needed for reliable alarm delivery.
 */
@Singleton
class PermissionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    // --- Status checks ---

    fun areNotificationsEnabled(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canScheduleExactAlarms(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    fun isBatteryOptimizationExempt(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isSamsungDevice(): Boolean =
        Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    data class HealthStatus(
        val notificationsEnabled: Boolean,
        val exactAlarmsAllowed: Boolean,
        val batteryOptimizationExempt: Boolean,
        val isSamsung: Boolean
    ) {
        val allGood: Boolean
            get() = notificationsEnabled && exactAlarmsAllowed && batteryOptimizationExempt
    }

    fun getHealthStatus(): HealthStatus = HealthStatus(
        notificationsEnabled = areNotificationsEnabled(),
        exactAlarmsAllowed = canScheduleExactAlarms(),
        batteryOptimizationExempt = isBatteryOptimizationExempt(),
        isSamsung = isSamsungDevice()
    )

    // --- Settings deep-link intents ---

    fun exactAlarmSettingsIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        return null
    }

    fun batteryOptimizationIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    fun notificationSettingsIntent(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

    /**
     * Samsung-specific intent to open Battery > Background usage limits.
     * Falls back to general battery settings if the specific intent isn't available.
     */
    fun samsungBatterySettingsIntent(): Intent =
        Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
}
