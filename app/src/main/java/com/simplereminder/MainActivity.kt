package com.simplereminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.simplereminder.notifications.NotificationHelper
import com.simplereminder.ui.navigation.AppNavigation
import com.simplereminder.ui.navigation.Screen
import com.simplereminder.ui.theme.SimpleReminderTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* result handled in Settings health check */ }

    private val pendingReminderId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermissionIfNeeded()
        if (savedInstanceState == null) {
            pendingReminderId.value = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_ID)
        }

        setContent {
            SimpleReminderTheme {
                val navController = rememberNavController()

                AppNavigation(navController = navController)

                val reminderId = pendingReminderId.value
                LaunchedEffect(reminderId) {
                    if (reminderId != null) {
                        navController.navigate(Screen.AddEditReminder.createRoute(reminderId))
                        pendingReminderId.value = null
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingReminderId.value = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_ID)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
