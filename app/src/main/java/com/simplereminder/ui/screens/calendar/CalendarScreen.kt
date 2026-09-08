package com.simplereminder.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.simplereminder.ui.theme.AccentBlue
import com.simplereminder.ui.theme.AccentGreen
import com.simplereminder.ui.theme.AccentOrange
import com.simplereminder.ui.theme.AccentPurple
import com.simplereminder.ui.theme.AccentRed
import com.simplereminder.ui.theme.CardBackground
import com.simplereminder.ui.theme.PrimaryBackground
import com.simplereminder.ui.theme.TextPrimary
import com.simplereminder.ui.theme.TextSecondary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    onOpenSettings: () -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendar") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBackground
                ),
                actions = {
                    TextButton(onClick = { viewModel.goToToday() }) {
                        Text("Today", color = AccentBlue)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        containerColor = PrimaryBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Month navigation header
            item {
                MonthHeader(
                    currentMonth = uiState.currentMonth,
                    onPrevious = { viewModel.goToPreviousMonth() },
                    onNext = { viewModel.goToNextMonth() }
                )
            }

            // Day of week headers
            item {
                DayOfWeekHeaders()
            }

            // Calendar grid
            item {
                CalendarGrid(
                    currentMonth = uiState.currentMonth,
                    holidays = uiState.holidays,
                    selectedDate = uiState.selectedDate,
                    onDateSelected = { viewModel.selectDate(it) }
                )
            }

            // Legend
            item {
                HolidayLegend()
            }

            // Selected day events
            if (uiState.selectedDayEvents.isNotEmpty()) {
                item {
                    Text(
                        text = uiState.selectedDate?.format(
                            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
                        ) ?: "",
                        style = MaterialTheme.typography.titleSmall,
                        color = AccentBlue,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(uiState.selectedDayEvents) { event ->
                    EventCard(event)
                }
            } else if (uiState.selectedDate != null) {
                item {
                    Text(
                        text = "No events on this day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            // Show all holidays for the month below calendar
            if (uiState.holidays.isNotEmpty() && uiState.selectedDayEvents.isEmpty()) {
                item {
                    Text(
                        text = "This month",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(uiState.holidays) { event ->
                    EventCard(event)
                }
            }

            if (uiState.upcomingEvents.isNotEmpty()) {
                item {
                    Text(
                        text = "Upcoming Events",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(uiState.upcomingEvents) { event ->
                    EventCard(event)
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun MonthHeader(
    currentMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous month",
                tint = TextPrimary
            )
        }
        Text(
            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onNext) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next month",
                tint = TextPrimary
            )
        }
    }
}

@Composable
private fun DayOfWeekHeaders() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        val daysOfWeek = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        )
        daysOfWeek.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY)
                    TextSecondary.copy(alpha = 0.5f) else TextSecondary
            )
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun CalendarGrid(
    currentMonth: YearMonth,
    holidays: List<CalendarEvent>,
    selectedDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstDayOfMonth = currentMonth.atDay(1)
    // Monday = 1, so offset = dayOfWeek.value - 1
    val startOffset = (firstDayOfMonth.dayOfWeek.value - 1)
    val daysInMonth = currentMonth.lengthOfMonth()
    val totalCells = startOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    val today = LocalDate.now()
    val holidayDates = holidays.groupBy { it.date }

    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNum = cellIndex - startOffset + 1

                    if (dayNum in 1..daysInMonth) {
                        val date = currentMonth.atDay(dayNum)
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        val eventsOnDay = holidayDates[date] ?: emptyList()

                        // Pick the highest priority event type for the dot color
                        val hasNational = eventsOnDay.any { it.type == HolidayType.NATIONAL }
                        val hasVictoria = eventsOnDay.any { it.type == HolidayType.VICTORIA }
                        val hasAustraliaEvent = eventsOnDay.any { it.type == HolidayType.AUSTRALIA_EVENT }
                        val hasMelbourne = eventsOnDay.any { it.type == HolidayType.MELBOURNE_EVENT }
                        val hasHindu = eventsOnDay.any { it.type == HolidayType.HINDU_FESTIVAL }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> AccentBlue.copy(alpha = 0.2f)
                                        isToday -> CardBackground
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    if (isToday) Modifier.border(
                                        1.dp, AccentBlue, RoundedCornerShape(8.dp)
                                    ) else Modifier
                                )
                                .clickable { onDateSelected(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        hasNational -> AccentRed
                                        hasVictoria -> AccentOrange
                                        hasAustraliaEvent -> AccentGreen
                                        hasHindu -> AccentBlue
                                        isToday -> AccentBlue
                                        else -> TextPrimary
                                    },
                                    fontSize = 13.sp
                                )
                                // Dots for events
                                if (eventsOnDay.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (hasNational) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(AccentRed, CircleShape)
                                            )
                                        }
                                        if (hasVictoria) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(AccentOrange, CircleShape)
                                            )
                                        }
                                        if (hasAustraliaEvent) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(AccentGreen, CircleShape)
                                            )
                                        }
                                        if (hasMelbourne) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(AccentPurple, CircleShape)
                                            )
                                        }
                                        if (hasHindu) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(AccentBlue, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Empty cell
                        Box(modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HolidayLegend() {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LegendItem(color = AccentRed, label = "National")
        LegendItem(color = AccentOrange, label = "Victoria")
        LegendItem(color = AccentGreen, label = "Australia")
        LegendItem(color = AccentPurple, label = "Melbourne")
        LegendItem(color = AccentBlue, label = "Hindu")
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun EventCard(event: CalendarEvent) {
    val accentColor = when (event.type) {
        HolidayType.NATIONAL -> AccentRed
        HolidayType.VICTORIA -> AccentOrange
        HolidayType.AUSTRALIA_EVENT -> AccentGreen
        HolidayType.MELBOURNE_EVENT -> AccentPurple
        HolidayType.HINDU_FESTIVAL -> AccentBlue
    }
    val typeLabel = when (event.type) {
        HolidayType.NATIONAL -> "National Holiday"
        HolidayType.VICTORIA -> "Victoria Holiday"
        HolidayType.AUSTRALIA_EVENT -> "Australia Event"
        HolidayType.MELBOURNE_EVENT -> "Melbourne Event"
        HolidayType.HINDU_FESTIVAL -> "Hindu Festival"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Colored accent bar
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 48.dp)
                    .background(accentColor, RoundedCornerShape(2.dp))
            )
            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
            ) {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                if (event.description.isNotEmpty()) {
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


