package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LeaderboardEntry
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.InitialAvatar
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TakaCard
import com.example.ui.components.pinkHeroBrush
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.util.Formatters

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    currentUserId: Long?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var sortByReferrals by rememberSaveable { mutableStateOf(false) }

    val sorted = if (sortByReferrals) {
        entries.sortedWith(compareByDescending<LeaderboardEntry> { it.referralCount }.thenByDescending { it.totalEarningsPaisa })
    } else {
        entries.sortedWith(compareByDescending<LeaderboardEntry> { it.totalEarningsPaisa }.thenByDescending { it.referralCount })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(title = "Leaderboard", onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !sortByReferrals,
                        onClick = { sortByReferrals = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Top Earners")
                    }
                    SegmentedButton(
                        selected = sortByReferrals,
                        onClick = { sortByReferrals = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Top Referrers")
                    }
                }
            }

            if (sorted.isEmpty()) {
                item {
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyIllustrationState(
                            title = "Leaderboard is warming up",
                            subtitle = "Register users and earn approved rewards to claim the top rank!"
                        )
                    }
                }
            } else {
                item {
                    // Featured Leader Card
                    val top = sorted.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(pinkHeroBrush())
                            .padding(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = "Rank 1",
                                    tint = GoldOnContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#1 Champion",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldContainer
                                )
                                Text(
                                    text = top.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${top.referralCount} referrals • ${Formatters.formatTaka(top.totalEarningsPaisa)} earned",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(sorted, key = { _, item -> item.userId }) { idx, entry ->
                    val rank = idx + 1
                    val isMe = entry.userId == currentUserId
                    val rankBg = when (rank) {
                        1 -> GoldBright
                        2 -> Color(0xFF94A3B8)
                        3 -> Color(0xFFCD7F32)
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val rankInk = if (rank <= 3) Color.White else MaterialTheme.colorScheme.onPrimaryContainer

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (isMe) 2.dp else 1.dp,
                            if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(rankBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$rank",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = rankInk,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            InitialAvatar(name = entry.fullName, sizeDp = 40)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMe) "${entry.fullName} (You)" else entry.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.mobileMasked} • ${entry.referralCount} referrals",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (sortByReferrals) {
                                    "${entry.referralCount} refs"
                                } else {
                                    Formatters.formatTaka(entry.totalEarningsPaisa)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
