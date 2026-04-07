package com.simplereminder.ui.screens.reminderlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.data.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReminderListUiState(
    val overdueReminders: List<ReminderEntity> = emptyList(),
    val todayReminders: List<ReminderEntity> = emptyList(),
    val upcomingReminders: List<ReminderEntity> = emptyList(),
    val completedReminders: List<ReminderEntity> = emptyList(),
    val tomorrowCount: Int = 0,
    val isLoading: Boolean = true
)

@HiltViewModel
class ReminderListViewModel @Inject constructor(
    private val repository: ReminderRepository
) : ViewModel() {

    private val _snoozeTargetId = MutableStateFlow<String?>(null)
    val snoozeTargetId: StateFlow<String?> = _snoozeTargetId

    val uiState: StateFlow<ReminderListUiState> = combine(
        repository.getAllReminders(),
        repository.getCompletedReminders()
    ) { all, completed ->
        val now = System.currentTimeMillis()
        val todayStart = todayStartMillis()
        val tomorrowStart = todayStart + 24 * 60 * 60 * 1000
        val dayAfterTomorrowStart = tomorrowStart + 24 * 60 * 60 * 1000

        val active = all.filter { it.status == "active" || it.status == "snoozed" }
        val overdue = active.filter {
            it.dateTimeUtc <= now && (
                it.status != "snoozed" ||
                (it.snoozedUntilUtc != null && it.snoozedUntilUtc <= now)
            )
        }
        val today = active.filter {
            it.dateTimeUtc in (now + 1)..tomorrowStart &&
                it.status != "snoozed" &&
                it.dateTimeUtc > now
        }
        val upcoming = active.filter { it.dateTimeUtc > tomorrowStart }
        // Also include snoozed reminders whose snooze hasn't expired yet in today
        val snoozed = active.filter {
            it.status == "snoozed" && (it.snoozedUntilUtc == null || it.snoozedUntilUtc > now)
        }

        // Count reminders for tomorrow specifically
        val tomorrowCount = active.filter {
            it.dateTimeUtc in (tomorrowStart + 1) until dayAfterTomorrowStart &&
                it.status != "snoozed"
        }.size

        ReminderListUiState(
            overdueReminders = overdue,
            todayReminders = today + snoozed,
            upcomingReminders = upcoming,
            completedReminders = completed,
            tomorrowCount = tomorrowCount,
            isLoading = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ReminderListUiState()
    )

    fun completeReminder(id: String) {
        viewModelScope.launch { repository.completeReminder(id) }
    }

    fun uncompleteReminder(id: String) {
        viewModelScope.launch { repository.uncompleteReminder(id) }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch { repository.deleteReminder(id) }
    }

    fun openSnoozeDialog(id: String) {
        _snoozeTargetId.value = id
    }

    fun dismissSnoozeDialog() {
        _snoozeTargetId.value = null
    }

    fun snoozeReminder(id: String, minutes: Int) {
        viewModelScope.launch {
            repository.snoozeReminder(id, minutes)
            _snoozeTargetId.value = null
        }
    }

    private fun todayStartMillis(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
