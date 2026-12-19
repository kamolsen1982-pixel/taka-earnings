package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TxType
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TakaCard
import com.example.ui.components.TransactionRow

@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var filter by rememberSaveable { mutableStateOf("ALL") }

    val filtered = when (filter) {
        "EARNINGS" -> transactions.filter {
            it.type == TxType.TASK_REWARD || it.type == TxType.DAILY_BONUS || it.type == TxType.REFERRAL_COMMISSION || it.type == TxType.ADMIN_CREDIT
        }
        "WITHDRAW" -> transactions.filter {
            it.type == TxType.WITHDRAW_RECHARGE || it.type == TxType.WITHDRAW_NAGAD || it.type == TxType.WITHDRAW_REFUND
        }
        else -> transactions
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(title = "Transaction History", onBack = onBack)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "EARNINGS" to "Earnings", "WITHDRAW" to "Withdrawals").forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyIllustrationState(
                            title = "No matching records",
                            subtitle = "Approved task rewards, daily bonuses, referral commissions, and withdrawals will appear here."
                        )
                    }
                }
            } else {
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        filtered.forEachIndexed { idx, tx ->
                            TransactionRow(tx = tx)
                            if (idx < filtered.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
