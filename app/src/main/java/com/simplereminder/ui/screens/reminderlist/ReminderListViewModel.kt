package com.simplereminder.ui.screens.reminderlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.data.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit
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
        repository.getCompletedReminders(),
        currentTimeTicker()
    ) { all, completed, now ->
        val tomorrowStart = dayStartMillis(now, daysFromToday = 1)
        val dayAfterTomorrowStart = dayStartMillis(now, daysFromToday = 2)

        val active = all.filter { it.status == "active" || it.status == "snoozed" }
        val overdue = active
            .filter { effectiveTriggerUtc(it) <= now }
            .sortedBy { effectiveTriggerUtc(it) }
        val pending = active.filter { effectiveTriggerUtc(it) > now }
        val today = pending
            .filter { effectiveTriggerUtc(it) <= tomorrowStart }
            .sortedBy { effectiveTriggerUtc(it) }
        val upcoming = pending
            .filter { effectiveTriggerUtc(it) > tomorrowStart }
            .sortedBy { effectiveTriggerUtc(it) }

        val tomorrowCount = pending.count {
            val trigger = effectiveTriggerUtc(it)
            trigger > tomorrowStart && trigger < dayAfterTomorrowStart
        }

        ReminderListUiState(
            overdueReminders = overdue,
            todayReminders = today,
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

    private fun effectiveTriggerUtc(reminder: ReminderEntity): Long =
        if (reminder.status == "snoozed" && reminder.snoozedUntilUtc != null) {
            reminder.snoozedUntilUtc
        } else {
            reminder.dateTimeUtc
        }

    private fun currentTimeTicker() = flow {
        emit(System.currentTimeMillis())
        while (true) {
            delay(millisUntilNextMinute())
            emit(System.currentTimeMillis())
        }
    }

    private fun millisUntilNextMinute(nowUtc: Long = System.currentTimeMillis()): Long {
        val minuteMillis = TimeUnit.MINUTES.toMillis(1)
        return minuteMillis - (nowUtc % minuteMillis)
    }

    private fun dayStartMillis(nowUtc: Long, daysFromToday: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowUtc
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return cal.timeInMillis
    }
}
