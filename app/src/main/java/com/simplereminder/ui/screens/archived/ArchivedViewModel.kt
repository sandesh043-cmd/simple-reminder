package com.simplereminder.ui.screens.archived

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.data.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArchivedUiState(
    val reminders: List<ReminderEntity> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ArchivedViewModel @Inject constructor(
    private val repository: ReminderRepository
) : ViewModel() {

    val uiState: StateFlow<ArchivedUiState> = repository.getCompletedReminders()
        .map { ArchivedUiState(reminders = it, isLoading = false) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ArchivedUiState()
        )

    fun undoCompletion(id: String) {
        viewModelScope.launch { repository.uncompleteReminder(id) }
    }
}
