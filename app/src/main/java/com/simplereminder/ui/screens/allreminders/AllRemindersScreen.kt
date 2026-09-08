package com.simplereminder.ui.screens.allreminders

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.simplereminder.domain.model.ReminderCategory
import com.simplereminder.ui.components.ReminderItem
import com.simplereminder.ui.components.SnoozeBottomSheet
import com.simplereminder.ui.screens.reminderlist.SectionHeader
import com.simplereminder.ui.theme.AccentBlue
import com.simplereminder.ui.theme.AccentRed
import com.simplereminder.ui.theme.CardBackground
import com.simplereminder.ui.theme.CategoryBirthdays
import com.simplereminder.ui.theme.CategoryHealth
import com.simplereminder.ui.theme.CategoryPersonal
import com.simplereminder.ui.theme.CategoryTrading
import com.simplereminder.ui.theme.CategoryWork
import com.simplereminder.ui.theme.PrimaryBackground
import com.simplereminder.ui.theme.TextSecondary

/**
 * All Reminders screen: shows all active reminders (overdue, upcoming)
 * with full edit/delete/snooze capabilities and category filter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllRemindersScreen(
    onAddReminder: () -> Unit,
    onEditReminder: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: AllRemindersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snoozeTargetId by viewModel.snoozeTargetId.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("All Reminders") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBackground
                ),
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddReminder,
                containerColor = AccentBlue,
                contentColor = PrimaryBackground
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Reminder")
            }
        },
        containerColor = PrimaryBackground
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = listOf(
                        ReminderCategory.PERSONAL to CategoryPersonal,
                        ReminderCategory.WORK to CategoryWork,
                        ReminderCategory.HEALTH to CategoryHealth,
                        ReminderCategory.TRADING to CategoryTrading,
                        ReminderCategory.BIRTHDAYS to CategoryBirthdays
                    )

                    categories.forEach { (category, color) ->
                        val isSelected = uiState.selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.selectCategory(category) },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.2f),
                                selectedLabelColor = color,
                                labelColor = TextSecondary,
                                containerColor = CardBackground
                            )
                        )
                    }
                }

                val hasAny = uiState.overdueReminders.isNotEmpty() || uiState.upcomingReminders.isNotEmpty()

                if (!hasAny) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (uiState.selectedCategory != null) "No ${uiState.selectedCategory!!.label} reminders" else "No reminders yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiState.selectedCategory != null) "Try a different category or tap + to add" else "Tap + to add your first reminder",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (uiState.overdueReminders.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "Overdue",
                                    count = uiState.overdueReminders.size,
                                    color = AccentRed
                                )
                            }
                            items(uiState.overdueReminders, key = { it.id }) { reminder ->
                                ReminderItem(
                                    reminder = reminder,
                                    isOverdue = true,
                                    onCheckedChange = { checked ->
                                        if (checked) viewModel.completeReminder(reminder.id)
                                    },
                                    onClick = { onEditReminder(reminder.id) },
                                    onSnooze = { viewModel.openSnoozeDialog(reminder.id) },
                                    onDelete = { viewModel.deleteReminder(reminder.id) }
                                )
                            }
                        }
                        // Upcoming section
                        if (uiState.upcomingReminders.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "Upcoming",
                                    count = uiState.upcomingReminders.size,
                                    color = AccentBlue
                                )
                            }
                            items(uiState.upcomingReminders, key = { it.id }) { reminder ->
                                ReminderItem(
                                    reminder = reminder,
                                    showCheckbox = false,
                                    onCheckedChange = { checked ->
                                        if (checked) viewModel.completeReminder(reminder.id)
                                    },
                                    onClick = { onEditReminder(reminder.id) },
                                    onSnooze = { viewModel.openSnoozeDialog(reminder.id) },
                                    onDelete = { viewModel.deleteReminder(reminder.id) }
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    // Snooze bottom sheet
    snoozeTargetId?.let { id ->
        SnoozeBottomSheet(
            onDismiss = { viewModel.dismissSnoozeDialog() },
            onSnooze = { minutes -> viewModel.snoozeReminder(id, minutes) }
        )
    }
}


