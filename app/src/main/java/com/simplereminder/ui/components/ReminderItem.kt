package com.simplereminder.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.simplereminder.ui.theme.AccentBlue
import com.simplereminder.ui.theme.AccentGreen
import com.simplereminder.ui.theme.AccentOrange
import com.simplereminder.ui.theme.AccentRed
import com.simplereminder.ui.theme.CardBackground
import com.simplereminder.ui.theme.TextMuted
import com.simplereminder.ui.theme.TextPrimary
import com.simplereminder.ui.theme.TextSecondary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderItem(
    reminder: ReminderEntity,
    isOverdue: Boolean = false,
    showCheckbox: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onSnooze: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val isCompleted = reminder.status == "completed"
    val isSnoozed = reminder.status == "snoozed"
    val zone = remember(reminder.timeZone) {
        try { ZoneId.of(reminder.timeZone) } catch (_: Exception) { ZoneId.systemDefault() }
    }
    val dateTime = Instant.ofEpochMilli(reminder.dateTimeUtc).atZone(zone)

    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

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

                    if (isOverdue) {
                        Text(
                            text = "Overdue",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentRed
                        )
                    } else {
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
                        val snoozeTime = Instant.ofEpochMilli(reminder.snoozedUntilUtc).atZone(zone)
                        Text(
                            text = "Snoozed until ${timeFormatter.format(snoozeTime)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentOrange
                        )
                    }

                    if (isOverdue && reminder.lastNotifiedUtc != null) {
                        val lastNotified = Instant.ofEpochMilli(reminder.lastNotifiedUtc).atZone(zone)
                        Text(
                            text = "Last reminded ${timeFormatter.format(lastNotified)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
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
