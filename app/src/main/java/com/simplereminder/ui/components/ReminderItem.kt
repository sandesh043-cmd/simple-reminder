package com.simplereminder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.simplereminder.data.local.ReminderEntity
import com.simplereminder.domain.model.RepeatPattern
import com.simplereminder.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderItem(
    reminder: ReminderEntity,
    isOverdue: Boolean = false,
    showCheckbox: Boolean = true,
    enableSwipe: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onSnooze: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val isCompleted = reminder.status == "completed"
    val isSnoozed = reminder.status == "snoozed"
    val dateTime = Instant.ofEpochMilli(reminder.dateTimeUtc)
        .atZone(ZoneId.systemDefault())

    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

    // Delete confirmation dialog state
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSecondDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Reminder") },
            text = { Text("Are you sure you want to delete this reminder?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    showSecondDeleteDialog = true
                }) {
                    Text("Delete", color = AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSecondDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showSecondDeleteDialog = false },
            title = { Text("Confirm Deletion") },
            text = { Text("This action cannot be undone. Delete permanently?") },
            confirmButton = {
                TextButton(onClick = {
                    showSecondDeleteDialog = false
                    onDelete()
                }) {
                    Text("Delete Permanently", color = AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecondDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Swipe to complete
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd && !isCompleted) {
                onCheckedChange(true)
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            // Only show swipe background when swipe is enabled and actively swiping
            if (enableSwipe && dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .background(AccentGreen.copy(alpha = 0.3f), shape = MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.padding(start = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Complete",
                            tint = AccentGreen
                        )
                        Text(
                            "Done",
                            color = AccentGreen,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        enableDismissFromEndToStart = false,
        enableDismissFromStartToEnd = enableSwipe && !isCompleted
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable(onClick = onClick),
            colors = CardDefaults.cardColors(
                containerColor = if (isOverdue) AccentRed.copy(alpha = 0.08f) else CardBackground
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showCheckbox) {
                    Checkbox(
                        checked = isCompleted,
                        onCheckedChange = onCheckedChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = AccentGreen,
                            uncheckedColor = TextSecondary
                        )
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = reminder.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCompleted) TextMuted else TextPrimary,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = dateFormatter.format(dateTime),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = timeFormatter.format(dateTime),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOverdue) AccentRed else TextSecondary
                        )

                        if (!isOverdue) {
                            val repeatPattern = RepeatPattern.fromKey(reminder.repeat)
                            if (repeatPattern != RepeatPattern.ONE_OFF) {
                                Text(
                                    text = repeatPattern.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentBlue
                                )
                            }
                        }

                        if (isSnoozed && reminder.snoozedUntilUtc != null) {
                            val snoozeTime = Instant.ofEpochMilli(reminder.snoozedUntilUtc)
                                .atZone(ZoneId.systemDefault())
                            Text(
                                text = "Snoozed until ${timeFormatter.format(snoozeTime)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentOrange
                            )
                        }
                    }
                }

                if (!isCompleted && onSnooze != null) {
                    IconButton(onClick = onSnooze, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Snooze,
                            contentDescription = "Snooze",
                            tint = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}
