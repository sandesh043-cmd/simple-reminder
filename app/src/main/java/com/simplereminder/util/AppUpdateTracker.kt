package com.simplereminder.util

import android.content.Context
import android.os.Build

/**
 * Records package replacement so sync can be extra conservative immediately
 * after an APK update, when AlarmManager registrations and Firestore listeners
 * both come back online.
 */
object AppUpdateTracker {
    private const val PREFS_NAME = "app_update_tracker"
    private const val KEY_LAST_PACKAGE_REPLACED_AT = "last_package_replaced_at"
    private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
    private const val UPDATE_GUARD_WINDOW_MILLIS = 10 * 60 * 1000L

    fun markPackageReplaced(context: Context, nowUtc: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_PACKAGE_REPLACED_AT, nowUtc)
            .apply()
    }

    fun markVersionChangeIfNeeded(context: Context, nowUtc: Long = System.currentTimeMillis()) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentVersionCode = getCurrentVersionCode(context)
        val previousVersionCode = prefs.getLong(KEY_LAST_SEEN_VERSION_CODE, 0L)

        prefs.edit()
            .putLong(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode)
            .apply()

        if (previousVersionCode > 0L && currentVersionCode > previousVersionCode) {
            markPackageReplaced(context, nowUtc)
        }
    }

    fun isRecentlyPackageReplaced(
        context: Context,
        nowUtc: Long = System.currentTimeMillis()
    ): Boolean {
        val replacedAt = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_PACKAGE_REPLACED_AT, 0L)
        return replacedAt > 0L && nowUtc - replacedAt in 0..UPDATE_GUARD_WINDOW_MILLIS
    }

    @Suppress("DEPRECATION")
    private fun getCurrentVersionCode(context: Context): Long {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            packageInfo.versionCode.toLong()
        }
    }
}
