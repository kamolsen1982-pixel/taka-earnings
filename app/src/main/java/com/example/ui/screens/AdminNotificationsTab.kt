package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AdminNotificationEntity
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TakaCard
import com.example.util.Formatters

@Composable
fun AdminNotificationsTab(
    notifications: List<AdminNotificationEntity>,
    onPublish: (message: String, isActive: Boolean, onSuccess: () -> Unit) -> Unit,
    onUpdate: (id: Long, message: String, isActive: Boolean, onSuccess: () -> Unit) -> Unit,
    onToggleActive: (id: Long, isActive: Boolean) -> Unit,
    onDelete: (id: Long) -> Unit
) {
    var draftMessage by rememberSaveable { mutableStateOf("") }
    var draftActive by rememberSaveable { mutableStateOf(true) }
    var editingNotice by remember { mutableStateOf<AdminNotificationEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<AdminNotificationEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TakaCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Notification Management",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Publish an announcement banner that scrolls continuously across the top of the user Home Screen while switched ON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = draftMessage,
                    onValueChange = { if (it.length <= 500) draftMessage = it },
                    label = { Text("Announcement Message") },
                    placeholder = { Text("Write an important notice for all users...") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = { Text("${draftMessage.length}/500 characters") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_notification_message_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (draftActive) "Banner Status: ON (Live)" else "Banner Status: OFF (Hidden)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (draftActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "You can toggle anytime after publishing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draftActive,
                        onCheckedChange = { draftActive = it },
                        modifier = Modifier.testTag("admin_notification_draft_toggle")
                    )
                }
                Spacer(Modifier.height(12.dp))
                GradientPrimaryButton(
                    text = "Publish Notification",
                    icon = Icons.Rounded.Campaign,
                    enabled = draftMessage.trim().length >= 2,
                    onClick = {
                        onPublish(draftMessage, draftActive) {
                            draftMessage = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_publish_notification_button"
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Saved Announcements (${notifications.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                val activeCount = notifications.count { it.isActive }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "$activeCount Live",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyIllustrationState(
                        title = "No announcements yet",
                        subtitle = "Write a message above and tap Publish Notification to show a live scrolling banner on the user Home Screen."
                    )
                }
            }
        } else {
            items(notifications, key = { it.id }) { notice ->
                TakaCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_notification_card_${notice.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusBadge(if (notice.isActive) "ACTIVE" else "PAUSED")
                        Text(
                            text = "Updated ${Formatters.formatDateTime(notice.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = if (notice.isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notice.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (notice.isActive) "ON" else "OFF",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (notice.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = notice.isActive,
                                onCheckedChange = { onToggleActive(notice.id, it) },
                                modifier = Modifier.testTag("admin_notification_toggle_${notice.id}")
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { editingNotice = notice },
                                modifier = Modifier.testTag("admin_edit_notification_${notice.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit notification")
                            }
                            IconButton(
                                onClick = { pendingDelete = notice },
                                modifier = Modifier.testTag("admin_delete_notification_${notice.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete notification",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingNotice?.let { target ->
        EditNotificationDialog(
            initial = target,
            onDismiss = { editingNotice = null },
            onSave = { updatedMsg, active ->
                onUpdate(target.id, updatedMsg, active) {
                    editingNotice = null
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Announcement?") },
            text = { Text("This will permanently remove the announcement and hide it from the Home Screen banner.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditNotificationDialog(
    initial: AdminNotificationEntity,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var message by remember { mutableStateOf(initial.message) }
    var isActive by remember { mutableStateOf(initial.isActive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Announcement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 500) message = it },
                    label = { Text("Announcement Message") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = { Text("${message.length}/500 characters") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_notification_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Show on user Home Screen", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(message, isActive) },
                enabled = message.trim().length >= 2,
                modifier = Modifier.testTag("admin_save_notification_edit_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
