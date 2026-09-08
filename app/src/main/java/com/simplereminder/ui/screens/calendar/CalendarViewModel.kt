package com.simplereminder.ui.screens.calendar

import android.content.Context
import androidx.lifecycle.ViewModel
import com.simplereminder.notifications.HolidayNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = null,
    val holidays: List<CalendarEvent> = emptyList(),
    val selectedDayEvents: List<CalendarEvent> = emptyList(),
    val upcomingEvents: List<CalendarEvent> = emptyList()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val holidayNotificationScheduler: HolidayNotificationScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        loadMonth(YearMonth.now())
        // Schedule 3-day advance holiday reminders
        holidayNotificationScheduler.scheduleUpcomingHolidayReminders()
    }

    fun loadMonth(yearMonth: YearMonth) {
        val holidays = AustralianHolidays.getHolidaysForMonth(yearMonth.year, yearMonth.monthValue)
        val upcomingEvents = AustralianHolidays.getUpcomingEvents(fromDate = LocalDate.now())
        _uiState.value = _uiState.value.copy(
            currentMonth = yearMonth,
            holidays = holidays,
            selectedDate = null,
            selectedDayEvents = emptyList(),
            upcomingEvents = upcomingEvents
        )
    }

    fun goToPreviousMonth() {
        loadMonth(_uiState.value.currentMonth.minusMonths(1))
    }

    fun goToNextMonth() {
        loadMonth(_uiState.value.currentMonth.plusMonths(1))
    }

    fun selectDate(date: LocalDate) {
        val events = _uiState.value.holidays.filter { it.date == date }
        _uiState.value = _uiState.value.copy(
            selectedDate = date,
            selectedDayEvents = events
        )
    }

    fun goToToday() {
        loadMonth(YearMonth.now())
        selectDate(LocalDate.now())
    }
}
