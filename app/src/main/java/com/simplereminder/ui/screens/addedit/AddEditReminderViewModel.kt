package com.simplereminder.ui.screens.addedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.data.repository.ReminderRepository
import com.simplereminder.domain.model.ReminderCategory
import com.simplereminder.domain.model.RepeatPattern
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject

data class AddEditUiState(
    val text: String = "",
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now().plusMinutes(30).withSecond(0).withNano(0),
    val repeat: RepeatPattern = RepeatPattern.ONE_OFF,
    val category: ReminderCategory = ReminderCategory.PERSONAL,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false
)

@HiltViewModel
class AddEditReminderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReminderRepository
) : ViewModel() {

    private val reminderId: String? = savedStateHandle["reminderId"]
    private var existingEntity: ReminderEntity? = null
    private var editingZone: ZoneId? = null

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    init {
        if (reminderId != null) {
            loadReminder(reminderId)
        } else {
            // Round default time to nearest 5 minutes
            val rounded = defaultReminderDateTime()
            _uiState.value = _uiState.value.copy(
                date = rounded.toLocalDate(),
                time = rounded.toLocalTime()
            )
        }
    }

    private fun loadReminder(id: String) {
        viewModelScope.launch {
            val entity = repository.getReminderById(id) ?: return@launch
            existingEntity = entity

            val zone = try { ZoneId.of(entity.timeZone) } catch (_: Exception) { ZoneId.systemDefault() }
            editingZone = zone
            val zoned = java.time.Instant.ofEpochMilli(entity.dateTimeUtc)
                .atZone(zone)

            _uiState.value = AddEditUiState(
                text = entity.text,
                date = zoned.toLocalDate(),
                time = zoned.toLocalTime(),
                repeat = RepeatPattern.fromKey(entity.repeat),
                category = ReminderCategory.fromKey(entity.category),
                isEditing = true
            )
        }
    }

    fun updateText(text: String) {
        _uiState.value = _uiState.value.copy(text = text)
    }

    fun updateDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun updateTime(time: LocalTime) {
        _uiState.value = _uiState.value.copy(time = time)
    }

    fun updateRepeat(repeat: RepeatPattern) {
        _uiState.value = _uiState.value.copy(repeat = repeat)
    }

    fun updateCategory(category: ReminderCategory) {
        _uiState.value = _uiState.value.copy(category = category)
    }

    fun save() {
        val state = _uiState.value
        if (state.text.isBlank()) return

        _uiState.value = state.copy(isSaving = true)

        viewModelScope.launch {
            val zone = editingZone ?: ZoneId.systemDefault()
            val zoned = ZonedDateTime.of(state.date, state.time, zone)
            val utcMillis = zoned.toInstant().toEpochMilli()
            val now = System.currentTimeMillis()

            if (state.isEditing && existingEntity != null) {
                val updated = existingEntity!!.copy(
                    text = state.text,
                    dateTimeUtc = utcMillis,
                    repeat = state.repeat.key,
                    category = state.category.key,
                    status = "active",
                    snoozedUntilUtc = null,
                    completedAtUtc = null,
                    updatedAtUtc = now,
                    timeZone = zone.id,
                    localHour = state.time.hour,
                    localMinute = state.time.minute,
                    deviceSource = "android",
                    isSynced = false
                )
                repository.updateReminder(updated)
            } else {
                val requestCode = repository.getNextAlarmRequestCode()
                val entity = ReminderEntity(
                    id = UUID.randomUUID().toString(),
                    text = state.text,
                    dateTimeUtc = utcMillis,
                    repeat = state.repeat.key,
                    category = state.category.key,
                    status = "active",
                    snoozedUntilUtc = null,
                    createdAtUtc = now,
                    completedAtUtc = null,
                    lastNotifiedUtc = null,
                    updatedAtUtc = now,
                    timeZone = zone.id,
                    localHour = state.time.hour,
                    localMinute = state.time.minute,
                    deviceSource = "android",
                    isSynced = false,
                    alarmRequestCode = requestCode
                )
                repository.addReminder(entity)
            }

            _uiState.value = _uiState.value.copy(isSaving = false, savedSuccessfully = true)
        }
    }

    fun delete() {
        val id = reminderId ?: return
        viewModelScope.launch {
            repository.deleteReminder(id)
            _uiState.value = _uiState.value.copy(savedSuccessfully = true)
        }
    }

    private fun defaultReminderDateTime(): LocalDateTime {
        val candidate = LocalDateTime.now().plusMinutes(30).withSecond(0).withNano(0)
        val roundedMinute = ((candidate.minute + 4) / 5) * 5
        return if (roundedMinute >= 60) {
            candidate.plusHours(1).withMinute(0)
        } else {
            candidate.withMinute(roundedMinute)
        }
    }
}
