package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.InitialAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TakaCard
import com.example.ui.components.TransactionRow
import com.example.ui.components.pinkHeroBrush
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldGradientEnd
import com.example.ui.theme.GoldGradientStart
import com.example.ui.theme.GoldOnContainer
import com.example.ui.viewmodel.MainDestination
import com.example.ui.viewmodel.UserDashboardData
import com.example.util.Formatters

@Composable
fun HomeScreen(
    data: UserDashboardData,
    onClaimDailyBonus: () -> Unit,
    onNavigate: (MainDestination) -> Unit
) {
    val user = data.user ?: return
    val activeMessages = data.activeNotifications
        .map { it.message.trim() }
        .filter { it.isNotEmpty() }
    val tickerText = activeMessages.joinToString("     •     ")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            AnimatedVisibility(
                visible = activeMessages.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp)
                ) {
                    AnnouncementMarqueeBanner(message = tickerText)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Greeting Header
                item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialAvatar(name = user.fullName, sizeDp = 46)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TAKA Earnings",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Hello, ${user.fullName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = GoldContainer,
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = { onNavigate(MainDestination.LEADERBOARD) },
                            modifier = Modifier.testTag("home_leaderboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Open Leaderboard",
                                tint = GoldOnContainer
                            )
                        }
                    }
                }
            }

            // Main Balance Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(pinkHeroBrush())
                ) {
                    // Subtle decorative floating glow circles
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.92f, size.height * 0.15f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = size.height * 0.45f,
                            center = Offset(size.width * 0.72f, size.height * 0.95f)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Main Balance",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = user.referralCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = Formatters.formatTaka(user.balancePaisa),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("home_main_balance")
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onNavigate(MainDestination.WITHDRAW) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hero_withdraw_button")
                            ) {
                                Text("Withdraw", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onNavigate(MainDestination.TASKS) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hero_tasks_button")
                            ) {
                                Text("Earn Now", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Key Metrics Strip: Total Earnings, Today's Earnings, Total Referrals
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniCard(
                        label = "Total Earned",
                        value = Formatters.formatTaka(user.totalEarningsPaisa),
                        icon = Icons.Rounded.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Today",
                        value = Formatters.formatTaka(data.todayEarningsPaisa),
                        icon = Icons.Rounded.Today,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Referrals",
                        value = "${data.totalReferrals}",
                        icon = Icons.Rounded.People,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Daily Bonus Banner Card
            item {
                val claimed = data.bonusClaimedToday
                val enabled = data.settings.dailyBonusEnabled && data.settings.dailyBonusPaisa > 0L
                val bonusBrush = if (claimed || !enabled) {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(GoldGradientStart, GoldGradientEnd))
                }
                val contentTint = if (claimed || !enabled) MaterialTheme.colorScheme.onSurface else Color(0xFF451A03)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = if (claimed || !enabled) 0.dp else 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bonusBrush)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (claimed || !enabled) MaterialTheme.colorScheme.primaryContainer
                                    else Color.White.copy(alpha = 0.45f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (claimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = if (claimed) MaterialTheme.colorScheme.primary else contentTint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Bonus",
                                style = MaterialTheme.typography.titleMedium,
                                color = contentTint,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    !enabled -> "Currently paused by Admin"
                                    claimed -> "Claimed today • Return tomorrow!"
                                    else -> "Claim ${Formatters.formatTaka(data.settings.dailyBonusPaisa)} free today"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = contentTint.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onClaimDailyBonus,
                            enabled = !claimed && enabled,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF451A03),
                                contentColor = Color.White,
                                disabledContainerColor = MaterialTheme.colorScheme.outline,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_daily_bonus_button")
                        ) {
                            Text(if (claimed) "Claimed" else "Claim", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Quick Actions Grid (Daily Tasks, Withdraw, Refer & Earn, History)
            item {
                SectionHeader(title = "Quick Actions")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Daily Tasks",
                        subtitle = "${data.activeTasks.size} available",
                        icon = Icons.Rounded.TaskAlt,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigate(MainDestination.TASKS) },
                        modifier = Modifier.weight(1f).testTag("quick_tasks_card")
                    )
                    QuickActionTile(
                        title = "Withdraw",
                        subtitle = "Recharge • Nagad",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = Color(0xFFC2185B),
                        onClick = { onNavigate(MainDestination.WITHDRAW) },
                        modifier = Modifier.weight(1f).testTag("quick_withdraw_card")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Refer & Earn",
                        subtitle = "${Formatters.formatTaka(data.settings.referralCommissionPaisa)} / friend",
                        icon = Icons.Rounded.GroupAdd,
                        accent = GoldBright,
                        onClick = { onNavigate(MainDestination.REFER) },
                        modifier = Modifier.weight(1f).testTag("quick_refer_card")
                    )
                    QuickActionTile(
                        title = "History",
                        subtitle = "${data.userTransactions.size} entries",
                        icon = Icons.Rounded.History,
                        accent = Color(0xFF059669),
                        onClick = { onNavigate(MainDestination.HISTORY) },
                        modifier = Modifier.weight(1f).testTag("quick_history_card")
                    )
                }
            }

            // Recent Transaction History
            item {
                SectionHeader(
                    title = "Transaction History",
                    actionLabel = if (data.userTransactions.isNotEmpty()) "View All" else null,
                    onActionClick = { onNavigate(MainDestination.HISTORY) }
                )
            }

            if (data.userTransactions.isEmpty()) {
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyIllustrationState(
                            title = "No transactions yet",
                            subtitle = "Claim your daily bonus or complete a daily task to start earning Taka.",
                            actionLabel = "Browse Tasks",
                            onAction = { onNavigate(MainDestination.TASKS) }
                        )
                    }
                }
            } else {
                val recent = data.userTransactions.take(5)
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        recent.forEachIndexed { idx, tx ->
                            TransactionRow(tx = tx)
                            if (idx < recent.lastIndex) {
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
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnnouncementMarqueeBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .testTag("home_announcement_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(pinkHeroBrush())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Admin announcement",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 250,
                        repeatDelayMillis = 0,
                        velocity = 46.dp
                    )
                    .testTag("home_announcement_marquee_text")
            )
        }
    }
}
