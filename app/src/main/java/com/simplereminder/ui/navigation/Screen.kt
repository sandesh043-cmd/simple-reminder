package com.simplereminder.ui.navigation

sealed class Screen(val route: String) {
    data object Auth : Screen("auth")
    data object Home : Screen("home")
    data object AllReminders : Screen("all_reminders")
    data object Calendar : Screen("calendar")
    data object Archived : Screen("archived")
    data object ReminderList : Screen("reminder_list")
    data object AddEditReminder : Screen("add_edit_reminder?reminderId={reminderId}") {
        fun createRoute(reminderId: String? = null): String =
            if (reminderId != null) "add_edit_reminder?reminderId=$reminderId"
            else "add_edit_reminder"
    }
    data object Settings : Screen("settings")
}
