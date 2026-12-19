package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.WithdrawalMethod
import com.example.data.local.WithdrawalRequestEntity
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TakaCard
import com.example.ui.components.pinkHeroBrush
import com.example.ui.viewmodel.UserDashboardData
import com.example.util.Formatters

@Composable
fun WithdrawScreen(
    data: UserDashboardData,
    onSubmitWithdrawal: (method: String, targetNumber: String, amountInput: String, onSuccess: () -> Unit) -> Unit
) {
    val user = data.user ?: return
    var method by rememberSaveable { mutableStateOf(WithdrawalMethod.RECHARGE) }
    var targetNumber by rememberSaveable { mutableStateOf(user.mobileNumber) }
    var amountInput by rememberSaveable { mutableStateOf("") }

    val isNagad = method == WithdrawalMethod.NAGAD
    val minPaisa = if (isNagad) data.settings.minNagadPaisa else data.settings.minRechargePaisa
    val quickAmounts = if (isNagad) listOf("70", "100", "200", "500") else listOf("30", "50", "100", "200")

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Withdraw Funds",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Choose Mobile Recharge or Nagad payout. Funds are held safely until admin review.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Available balance mini-hero
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pinkHeroBrush())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Available Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = Formatters.formatTaka(user.balancePaisa),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            // Method Picker + Form
            item {
                TakaCard(modifier = Modifier.fillMaxWidth()) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isNagad,
                            onClick = { method = WithdrawalMethod.RECHARGE },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("method_recharge_tab")
                        ) {
                            Text("Recharge (${Formatters.formatTaka(data.settings.minRechargePaisa)}+)")
                        }
                        SegmentedButton(
                            selected = isNagad,
                            onClick = { method = WithdrawalMethod.NAGAD },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("method_nagad_tab")
                        ) {
                            Text("Nagad (${Formatters.formatTaka(data.settings.minNagadPaisa)}+)")
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (isNagad) {
                            "Nagad Withdrawal • Minimum ${Formatters.formatTaka(minPaisa)}"
                        } else {
                            "Mobile Recharge • Minimum ${Formatters.formatTaka(minPaisa)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = targetNumber,
                        onValueChange = { targetNumber = it },
                        label = { Text(if (isNagad) "Nagad Personal Number" else "Mobile Number") },
                        placeholder = { Text("01XXXXXXXXX") },
                        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_number_input")
                    )

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount (৳)") },
                        placeholder = { Text("Min ${minPaisa / 100}") },
                        prefix = { Text("৳ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAmounts.forEach { amt ->
                            FilterChip(
                                selected = amountInput == amt,
                                onClick = { amountInput = amt },
                                label = { Text("৳$amt") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    GradientPrimaryButton(
                        text = if (isNagad) "Request Nagad Withdrawal" else "Request Mobile Recharge",
                        icon = Icons.Rounded.Send,
                        onClick = {
                            onSubmitWithdrawal(method, targetNumber, amountInput) {
                                amountInput = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "submit_withdrawal_button"
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "If a request is rejected by Admin, the full amount is refunded back to your wallet automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { SectionHeader(title = "Withdrawal Requests") }

            if (data.userWithdrawals.isEmpty()) {
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyIllustrationState(
                            title = "No withdrawal requests",
                            subtitle = "Your Mobile Recharge and Nagad requests will appear here with live approval status."
                        )
                    }
                }
            } else {
                items(data.userWithdrawals, key = { it.id }) { req ->
                    WithdrawalHistoryRow(req)
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun WithdrawalHistoryRow(req: WithdrawalRequestEntity) {
    val isNagad = req.method == WithdrawalMethod.NAGAD
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isNagad) "Nagad Withdrawal" else "Mobile Recharge",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "To: ${req.targetNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatDateTime(req.requestedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                if (req.adminNote.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Note: ${req.adminNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatTaka(req.amountPaisa),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                StatusBadge(req.status)
            }
        }
    }
}
