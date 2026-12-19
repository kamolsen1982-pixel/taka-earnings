package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsEntity
import com.example.data.local.SubmissionStatus
import com.example.data.local.SubmissionWithDetails
import com.example.data.local.TaskEntity
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.StatusBadge
import com.example.ui.components.TakaCard
import com.example.ui.components.pinkHeroBrush
import com.example.ui.viewmodel.AdminDashboardData
import com.example.util.Formatters

enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    TASKS("Tasks"),
    PROOFS("Proofs"),
    PAYOUTS("Withdraws"),
    NOTIFICATIONS("Notices"),
    USERS("Users"),
    SETTINGS("Settings"),
    LEDGER("Ledger")
}

@Composable
fun AdminScreen(
    adminName: String,
    adminEmail: String,
    data: AdminDashboardData,
    settings: AppSettingsEntity,
    onSaveTask: (
        taskId: Long?,
        title: String,
        description: String,
        instructions: String,
        category: String,
        rewardInput: String,
        proofPrompt: String,
        taskUrl: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onToggleTaskActive: (Long, Boolean) -> Unit,
    onReviewSubmission: (Long, Boolean, String) -> Unit,
    onReviewWithdrawal: (Long, Boolean, String) -> Unit,
    onAdjustBalance: (Long, String, Boolean, String, () -> Unit) -> Unit,
    onSetSuspended: (Long, Boolean) -> Unit,
    onUpdateSettings: (String, String, Boolean, String, Boolean, String, String) -> Unit,
    onPublishNotification: (String, Boolean, () -> Unit) -> Unit,
    onUpdateNotification: (Long, String, Boolean, () -> Unit) -> Unit,
    onToggleNotificationActive: (Long, Boolean) -> Unit,
    onDeleteNotification: (Long) -> Unit,
    onLogout: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(AdminTab.OVERVIEW) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (activeTab == AdminTab.TASKS) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showTaskDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_create_task_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create task")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Admin Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pinkHeroBrush())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Control Panel",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$adminName • $adminEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier.testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Logout Admin",
                            tint = Color.White
                        )
                    }
                }
            }

            // Scrollable Tab Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminTab.entries.forEach { tab ->
                    val badgeCount = when (tab) {
                        AdminTab.PROOFS -> data.pendingSubmissionsCount
                        AdminTab.PAYOUTS -> data.pendingWithdrawalsCount
                        else -> 0
                    }
                    val label = if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
            ) {
                when (activeTab) {
                    AdminTab.OVERVIEW -> AdminOverviewTab(data, settings, onSwitchTab = { activeTab = it })
                    AdminTab.TASKS -> AdminTasksTab(
                        tasks = data.tasks,
                        onCreate = {
                            editingTask = null
                            showTaskDialog = true
                        },
                        onEdit = {
                            editingTask = it
                            showTaskDialog = true
                        },
                        onDelete = onDeleteTask,
                        onToggleActive = onToggleTaskActive
                    )
                    AdminTab.PROOFS -> AdminProofsTab(
                        submissions = data.submissions,
                        onReview = onReviewSubmission
                    )
                    AdminTab.PAYOUTS -> AdminWithdrawalsTab(
                        withdrawals = data.withdrawals,
                        onReview = onReviewWithdrawal
                    )
                    AdminTab.NOTIFICATIONS -> AdminNotificationsTab(
                        notifications = data.notifications,
                        onPublish = onPublishNotification,
                        onUpdate = onUpdateNotification,
                        onToggleActive = onToggleNotificationActive,
                        onDelete = onDeleteNotification
                    )
                    AdminTab.USERS -> AdminUsersTab(
                        users = data.users,
                        onAdjustBalance = onAdjustBalance,
                        onSetSuspended = onSetSuspended
                    )
                    AdminTab.SETTINGS -> AdminSettingsTab(
                        settings = settings,
                        onSave = onUpdateSettings
                    )
                    AdminTab.LEDGER -> AdminLedgerTab(
                        transactions = data.transactions
                    )
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initial = editingTask,
            onDismiss = { showTaskDialog = false },
            onSave = { title, desc, inst, cat, reward, prompt, taskUrl, active ->
                onSaveTask(editingTask?.id, title, desc, inst, cat, reward, prompt, taskUrl, active) {
                    showTaskDialog = false
                }
            }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    data: AdminDashboardData,
    settings: AppSettingsEntity,
    onSwitchTab: (AdminTab) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Registered Users",
                    value = "${data.users.count { !it.isAdmin }}",
                    onClick = { onSwitchTab(AdminTab.USERS) },
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Total Tasks",
                    value = "${data.tasks.size}",
                    onClick = { onSwitchTab(AdminTab.TASKS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Pending Proofs",
                    value = "${data.pendingSubmissionsCount}",
                    highlight = data.pendingSubmissionsCount > 0,
                    onClick = { onSwitchTab(AdminTab.PROOFS) },
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Pending Payouts",
                    value = "${data.pendingWithdrawalsCount}",
                    highlight = data.pendingWithdrawalsCount > 0,
                    onClick = { onSwitchTab(AdminTab.PAYOUTS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Total Paid Out",
                    value = Formatters.formatTaka(data.totalPaidOutPaisa),
                    onClick = { onSwitchTab(AdminTab.PAYOUTS) },
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Referral Paid",
                    value = Formatters.formatTaka(data.totalReferralPaidPaisa),
                    onClick = { onSwitchTab(AdminTab.LEDGER) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            TakaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Live Economy Rules",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "• Daily Bonus: ${Formatters.formatTaka(settings.dailyBonusPaisa)} (${if (settings.dailyBonusEnabled) "Active" else "Paused"}) • ${data.totalDailyBonusClaims} claims total",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Referral Commission: ${Formatters.formatTaka(settings.referralCommissionPaisa)} at ${Formatters.formatTaka(settings.referralThresholdPaisa)} earned (${if (settings.referralEnabled) "Active" else "Paused"})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Min Mobile Recharge: ${Formatters.formatTaka(settings.minRechargePaisa)} | Min Nagad: ${Formatters.formatTaka(settings.minNagadPaisa)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onSwitchTab(AdminTab.SETTINGS) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Edit Rules")
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminTasksTab(
    tasks: List<TaskEntity>,
    onCreate: () -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleActive: (Long, Boolean) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<TaskEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tasks.isEmpty()) {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyIllustrationState(
                        title = "No tasks created yet",
                        subtitle = "Create daily tasks with custom descriptions and Taka rewards for your users.",
                        actionLabel = "Create First Task",
                        onAction = onCreate
                    )
                }
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${task.category} • Reward: ${Formatters.formatTaka(task.rewardPaisa)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        StatusBadge(if (task.isActive) "ACTIVE" else "PAUSED")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (task.taskUrl.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = task.taskUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Active", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = task.isActive,
                                onCheckedChange = { onToggleActive(task.id, it) }
                            )
                        }
                        Row {
                            IconButton(onClick = { onEdit(task) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                            }
                            IconButton(onClick = { pendingDelete = task }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete task",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Task?") },
            text = { Text("Remove \"${t.title}\" permanently? Completed user rewards remain in the ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(t.id)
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
private fun AdminProofsTab(
    submissions: List<SubmissionWithDetails>,
    onReview: (Long, Boolean, String) -> Unit
) {
    var rejectTarget by remember { mutableStateOf<SubmissionWithDetails?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (submissions.isEmpty()) {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyIllustrationState(
                        title = "No task submissions",
                        subtitle = "When users submit completion proofs, they will appear here for approval."
                    )
                }
            }
        } else {
            items(submissions, key = { it.submission.id }) { item ->
                val sub = item.submission
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.taskTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.userName} (${item.userMobile})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(sub.status)
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Submitted Proof:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(text = sub.proofText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Reward: ${Formatters.formatTaka(sub.rewardPaisaSnapshot)} • ${Formatters.formatDateTime(sub.submittedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sub.status == SubmissionStatus.PENDING) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { rejectTarget = item },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reject")
                            }
                            Button(
                                onClick = { onReview(sub.id, true, "Approved by admin") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_submission_${sub.id}")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Approve")
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        NoteReasonDialog(
            title = "Reject Submission",
            hint = "Explain why proof was rejected",
            confirmLabel = "Reject",
            onDismiss = { rejectTarget = null },
            onConfirm = { note ->
                onReview(target.submission.id, false, note)
                rejectTarget = null
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Daily") }
    var reward by remember { mutableStateOf(initial?.let { (it.rewardPaisa / 100.0).let { d -> if (d % 1.0 == 0.0) d.toInt().toString() else d.toString() } } ?: "") }
    var proofPrompt by remember { mutableStateOf(initial?.proofPrompt ?: "Enter username, link, or confirmation ID") }
    var taskUrl by remember { mutableStateOf(initial?.taskUrl ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Daily Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_task_desc_input")
                )
                OutlinedTextField(
                    value = taskUrl,
                    onValueChange = { taskUrl = it },
                    label = { Text("Task URL (Optional)") },
                    placeholder = { Text("https://example.com/offer?ref=ABC") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                    supportingText = { Text("Full link & referral query params are preserved.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("admin_task_url_input")
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Step-by-step Instructions") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reward,
                        onValueChange = { reward = it },
                        label = { Text("Reward (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("admin_task_reward_input")
                    )
                }
                OutlinedTextField(
                    value = proofPrompt,
                    onValueChange = { proofPrompt = it },
                    label = { Text("Proof Requirement") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Visible to users", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description, instructions, category, reward, proofPrompt, taskUrl, isActive) },
                modifier = Modifier.testTag("admin_save_task_button")
            ) {
                Text(if (initial == null) "Create Task" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NoteReasonDialog(
    title: String,
    hint: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(hint) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
