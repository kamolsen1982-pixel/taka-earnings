package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubmissionStatus
import com.example.data.local.TaskEntity
import com.example.data.local.TaskSubmissionEntity
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TakaCard
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.util.Formatters

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    submissionsByTask: Map<Long, TaskSubmissionEntity>,
    onSubmitProof: (taskId: Long, proofText: String, onDone: () -> Unit) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Daily Tasks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Complete verified tasks and submit proof. Rewards credit after admin approval.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
            }

            if (tasks.isEmpty()) {
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyIllustrationState(
                            title = "No active tasks yet",
                            subtitle = "Admin has not published any tasks right now. Check back soon or create tasks from the Admin Panel."
                        )
                    }
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    val sub = submissionsByTask[task.id]
                    TaskItemCard(
                        task = task,
                        submission = sub,
                        onOpenLink = { rawUrl ->
                            val exactUrl = Formatters.normalizeTaskUrl(rawUrl)
                            if (!Formatters.isSafeWebUrl(exactUrl)) {
                                onMessage("This task link is invalid or unsupported.")
                            } else {
                                runCatching {
                                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(exactUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(viewIntent)
                                }.onFailure {
                                    onMessage("No browser or app found to open this task link.")
                                }
                            }
                        },
                        onOpenSubmit = { selectedTask = task }
                    )
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    selectedTask?.let { task ->
        val existing = submissionsByTask[task.id]
        SubmitProofDialog(
            task = task,
            previousNote = existing?.adminNote?.takeIf { existing.status == SubmissionStatus.REJECTED },
            onDismiss = { selectedTask = null },
            onSubmit = { proof ->
                onSubmitProof(task.id, proof) { selectedTask = null }
            }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: TaskEntity,
    submission: TaskSubmissionEntity?,
    onOpenLink: (String) -> Unit,
    onOpenSubmit: () -> Unit
) {
    TakaCard(modifier = Modifier.fillMaxWidth().testTag("task_card_${task.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = task.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = GoldContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = Formatters.formatTaka(task.rewardPaisa, showPlus = true),
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldOnContainer,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = task.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (task.instructions.isNotBlank() && task.instructions != task.description) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Steps: ${task.instructions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (task.taskUrl.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onOpenLink(task.taskUrl) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_task_link_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open task link",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "OPEN TASK LINK",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = task.taskUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        when (submission?.status) {
            SubmissionStatus.APPROVED -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Completed & reward credited",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge("APPROVED")
                }
            }
            SubmissionStatus.PENDING -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = GoldOnContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Proof awaiting admin review",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldOnContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge("PENDING")
                }
            }
            SubmissionStatus.REJECTED -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge("REJECTED")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = submission.adminNote.ifBlank { "Please resubmit valid proof." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GradientPrimaryButton(
                        text = "Resubmit Proof",
                        icon = Icons.Rounded.Replay,
                        onClick = onOpenSubmit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            null -> {
                GradientPrimaryButton(
                    text = "Complete & Submit Proof",
                    icon = Icons.Rounded.TaskAlt,
                    onClick = onOpenSubmit,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "submit_task_${task.id}"
                )
            }
        }
    }
}

@Composable
private fun SubmitProofDialog(
    task: TaskEntity,
    previousNote: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var proofText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Proof") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${task.title} (${Formatters.formatTaka(task.rewardPaisa)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!previousNote.isNullOrBlank()) {
                    Text(
                        text = "Previous note: $previousNote",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = task.proofPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = proofText,
                    onValueChange = { proofText = it },
                    label = { Text("Completion Proof") },
                    placeholder = { Text("Paste link, username, or confirmation ID") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proof_text_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(proofText) },
                enabled = proofText.trim().length >= 4,
                modifier = Modifier.testTag("confirm_submit_proof_button")
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
