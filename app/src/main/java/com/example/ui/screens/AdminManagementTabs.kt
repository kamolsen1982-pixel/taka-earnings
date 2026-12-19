package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsEntity
import com.example.data.local.TransactionWithUser
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalMethod
import com.example.data.local.WithdrawalStatus
import com.example.data.local.WithdrawalWithUser
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.InitialAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.components.TakaCard
import com.example.ui.components.TransactionRow
import com.example.util.Formatters

@Composable
fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalWithUser>,
    onReview: (Long, Boolean, String) -> Unit
) {
    var rejectTarget by remember { mutableStateOf<WithdrawalWithUser?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (withdrawals.isEmpty()) {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyIllustrationState(
                        title = "No withdrawal requests",
                        subtitle = "Mobile Recharge and Nagad payout requests from users will appear here."
                    )
                }
            }
        } else {
            items(withdrawals, key = { it.request.id }) { item ->
                val req = item.request
                val isNagad = req.method == WithdrawalMethod.NAGAD
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isNagad) "Nagad Withdrawal" else "Mobile Recharge",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.userName} (${item.userMobile})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Pay to: ${req.targetNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatTaka(req.amountPaisa),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            StatusBadge(req.status)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatDateTime(req.requestedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (req.status == WithdrawalStatus.PENDING) {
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
                                Text("Reject & Refund")
                            }
                            Button(
                                onClick = { onReview(req.id, true, "Paid by admin") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_withdrawal_${req.id}")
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
            title = "Reject & Refund Withdrawal",
            hint = "Optional note (balance returns to user wallet)",
            confirmLabel = "Reject & Refund",
            onDismiss = { rejectTarget = null },
            onConfirm = { note ->
                onReview(target.request.id, false, note)
                rejectTarget = null
            }
        )
    }
}

@Composable
fun AdminUsersTab(
    users: List<UserEntity>,
    onAdjustBalance: (Long, String, Boolean, String, () -> Unit) -> Unit,
    onSetSuspended: (Long, Boolean) -> Unit
) {
    var adjustTarget by remember { mutableStateOf<UserEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (users.isEmpty()) {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyIllustrationState(
                        title = "No users yet",
                        subtitle = "Registered accounts will appear here."
                    )
                }
            }
        } else {
            items(users, key = { it.id }) { u ->
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialAvatar(name = u.fullName, sizeDp = 44)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = u.fullName + if (u.isAdmin) " (Admin)" else "",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${u.mobileNumber} • Code: ${u.referralCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(if (u.isSuspended) "SUSPENDED" else "ACTIVE")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Balance: ${Formatters.formatTaka(u.balancePaisa)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Earned: ${Formatters.formatTaka(u.totalEarningsPaisa)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!u.isAdmin) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { adjustTarget = u },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Adjust Balance")
                            }
                            OutlinedButton(
                                onClick = { onSetSuspended(u.id, !u.isSuspended) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (u.isSuspended) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (u.isSuspended) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (u.isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (u.isSuspended) "Restore" else "Suspend")
                            }
                        }
                    }
                }
            }
        }
    }

    adjustTarget?.let { user ->
        AdjustBalanceDialog(
            user = user,
            onDismiss = { adjustTarget = null },
            onSubmit = { amt, isCredit, reason ->
                onAdjustBalance(user.id, amt, isCredit, reason) {
                    adjustTarget = null
                }
            }
        )
    }
}

@Composable
private fun AdjustBalanceDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onSubmit: (String, Boolean, String) -> Unit
) {
    var isCredit by remember { mutableStateOf(true) }
    var amount by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Balance: ${user.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current Balance: ${Formatters.formatTaka(user.balancePaisa)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = isCredit,
                        onClick = { isCredit = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Add (+)") }
                    SegmentedButton(
                        selected = !isCredit,
                        onClick = { isCredit = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Deduct (-)") }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (logged in ledger)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(amount, isCredit, reason) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminSettingsTab(
    settings: AppSettingsEntity,
    onSave: (String, String, Boolean, String, Boolean, String, String) -> Unit
) {
    var refCommission by remember(settings) { mutableStateOf(paisaToText(settings.referralCommissionPaisa)) }
    var refThreshold by remember(settings) { mutableStateOf(paisaToText(settings.referralThresholdPaisa)) }
    var refEnabled by remember(settings) { mutableStateOf(settings.referralEnabled) }
    var bonusAmount by remember(settings) { mutableStateOf(paisaToText(settings.dailyBonusPaisa)) }
    var bonusEnabled by remember(settings) { mutableStateOf(settings.dailyBonusEnabled) }
    var minRecharge by remember(settings) { mutableStateOf(paisaToText(settings.minRechargePaisa)) }
    var minNagad by remember(settings) { mutableStateOf(paisaToText(settings.minNagadPaisa)) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TakaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Referral System", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(checked = refEnabled, onCheckedChange = { refEnabled = it })
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = refCommission,
                        onValueChange = { refCommission = it },
                        label = { Text("Commission (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = refThreshold,
                        onValueChange = { refThreshold = it },
                        label = { Text("Target Earned (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            TakaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Daily Bonus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(checked = bonusEnabled, onCheckedChange = { bonusEnabled = it })
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = bonusAmount,
                    onValueChange = { bonusAmount = it },
                    label = { Text("Daily Bonus Amount (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            TakaCard(modifier = Modifier.fillMaxWidth()) {
                Text("Withdrawal Minimums", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minRecharge,
                        onValueChange = { minRecharge = it },
                        label = { Text("Mobile Recharge (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minNagad,
                        onValueChange = { minNagad = it },
                        label = { Text("Nagad Payout (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            GradientPrimaryButton(
                text = "Save All Settings",
                icon = Icons.Rounded.Save,
                onClick = {
                    onSave(refCommission, refThreshold, refEnabled, bonusAmount, bonusEnabled, minRecharge, minNagad)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "admin_save_settings_button"
            )
        }
    }
}

@Composable
fun AdminLedgerTab(
    transactions: List<TransactionWithUser>
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (transactions.isEmpty()) {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyIllustrationState(
                        title = "Ledger is empty",
                        subtitle = "All system rewards, bonuses, referrals, and withdrawals are logged here."
                    )
                }
            }
        } else {
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    transactions.forEachIndexed { idx, entry ->
                        TransactionRow(
                            tx = entry.transaction,
                            userTag = "${entry.userName} • ${entry.userMobile}"
                        )
                        if (idx < transactions.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun paisaToText(paisa: Long): String {
    val d = paisa / 100.0
    return if (paisa % 100L == 0L) (paisa / 100L).toString() else d.toString()
}
