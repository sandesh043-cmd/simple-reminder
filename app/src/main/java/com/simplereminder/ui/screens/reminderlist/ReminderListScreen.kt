package com.simplereminder.ui.screens.reminderlist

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.simplereminder.ui.components.ReminderItem
import com.simplereminder.ui.components.SnoozeBottomSheet
import com.simplereminder.ui.theme.AccentBlue
import com.simplereminder.ui.theme.AccentRed
import com.simplereminder.ui.theme.PrimaryBackground
import com.simplereminder.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderListScreen(
    onAddReminder: () -> Unit,
    onEditReminder: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ReminderListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snoozeTargetId by viewModel.snoozeTargetId.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reminder") },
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
            val hasAny = uiState.overdueReminders.isNotEmpty() ||
                uiState.todayReminders.isNotEmpty()

            if (!hasAny) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "All clear for today",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (uiState.tomorrowCount > 0)
                                "${uiState.tomorrowCount} reminder${if (uiState.tomorrowCount > 1) "s" else ""} tomorrow"
                            else
                                "No upcoming reminders",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    // Overdue section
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
                                onDelete = { viewModel.deleteReminder(reminder.id) }
                            )
                        }
                    }

                    // Today section
                    if (uiState.todayReminders.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Today",
                                count = uiState.todayReminders.size,
                                color = AccentBlue
                            )
                        }
                        items(uiState.todayReminders, key = { it.id }) { reminder ->
                            ReminderItem(
                                reminder = reminder,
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

    // Snooze bottom sheet
    snoozeTargetId?.let { id ->
        SnoozeBottomSheet(
            onDismiss = { viewModel.dismissSnoozeDialog() },
            onSnooze = { minutes -> viewModel.snoozeReminder(id, minutes) }
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color = TextSecondary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = color
        )
        Text(
            text = " ($count)",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
