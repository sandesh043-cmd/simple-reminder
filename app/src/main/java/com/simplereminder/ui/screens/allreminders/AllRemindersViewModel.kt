package com.simplereminder.ui.screens.allreminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.data.repository.ReminderRepository
import com.simplereminder.domain.model.ReminderCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AllRemindersUiState(
    val overdueReminders: List<ReminderEntity> = emptyList(),
    val upcomingReminders: List<ReminderEntity> = emptyList(),
    val selectedCategory: ReminderCategory? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class AllRemindersViewModel @Inject constructor(
    private val repository: ReminderRepository
) : ViewModel() {

    private val _snoozeTargetId = MutableStateFlow<String?>(null)
    val snoozeTargetId: StateFlow<String?> = _snoozeTargetId

    private val _selectedCategory = MutableStateFlow<ReminderCategory?>(null)

    val uiState: StateFlow<AllRemindersUiState> = combine(
        repository.getAllReminders(),
        _selectedCategory
    ) { all, categoryFilter ->
        val now = System.currentTimeMillis()
        val active = all.filter { it.status == "active" || it.status == "snoozed" }

        val filtered = if (categoryFilter == null) {
            active
        } else {
            active.filter { it.category == categoryFilter.key }
        }

        val overdue = filtered
            .filter { effectiveTriggerUtc(it) <= now }
            .sortedBy { effectiveTriggerUtc(it) }
        val upcoming = filtered
            .filter { effectiveTriggerUtc(it) > now }
            .sortedBy { effectiveTriggerUtc(it) }

        AllRemindersUiState(
            overdueReminders = overdue,
            upcomingReminders = upcoming,
            selectedCategory = categoryFilter,
            isLoading = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AllRemindersUiState()
    )

    fun selectCategory(category: ReminderCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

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
}
