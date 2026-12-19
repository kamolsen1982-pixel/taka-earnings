package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object AdminConfig {
    const val AUTHORIZED_ADMIN_EMAIL = "sreerajkormorkarkormokar@gmail.com"
}

object SubmissionStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object WithdrawalMethod {
    const val RECHARGE = "RECHARGE"
    const val NAGAD = "NAGAD"
}

object WithdrawalStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object TxType {
    const val TASK_REWARD = "TASK_REWARD"
    const val DAILY_BONUS = "DAILY_BONUS"
    const val REFERRAL_COMMISSION = "REFERRAL_COMMISSION"
    const val WITHDRAW_RECHARGE = "WITHDRAW_RECHARGE"
    const val WITHDRAW_NAGAD = "WITHDRAW_NAGAD"
    const val WITHDRAW_REFUND = "WITHDRAW_REFUND"
    const val ADMIN_CREDIT = "ADMIN_CREDIT"
    const val ADMIN_DEBIT = "ADMIN_DEBIT"
}

object TxStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val COMPLETED = "COMPLETED"
}

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["mobileNumber"], unique = true),
        Index(value = ["referralCode"], unique = true),
        Index(value = ["email"], unique = true),
        Index(value = ["referredByUserId"])
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val mobileNumber: String,
    val email: String? = null,
    val passwordHash: String,
    val referralCode: String,
    val referredByUserId: Long? = null,
    val balancePaisa: Long = 0L,
    val totalEarningsPaisa: Long = 0L,
    val isAdmin: Boolean = false,
    val isSuspended: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sessions",
    indices = [Index(value = ["token"], unique = true), Index(value = ["userId"])]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val token: String,
    val userId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val instructions: String,
    val category: String,
    val rewardPaisa: Long,
    val proofPrompt: String,
    val taskUrl: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "task_submissions",
    indices = [Index(value = ["taskId", "userId"], unique = true), Index(value = ["userId"]), Index(value = ["status"])]
)
data class TaskSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val userId: Long,
    val proofText: String,
    val status: String = SubmissionStatus.PENDING,
    val rewardPaisaSnapshot: Long,
    val adminNote: String = "",
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

/**
 * Immutable ledger enforcing at most one paid reward per (taskId, userId).
 */
@Entity(
    tableName = "credited_task_rewards",
    indices = [Index(value = ["taskId", "userId"], unique = true)]
)
data class CreditedTaskRewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val userId: Long,
    val amountPaisa: Long,
    val creditedAt: Long = System.currentTimeMillis()
)

/**
 * Immutable ledger enforcing at most one referral commission per referred user.
 */
@Entity(
    tableName = "referral_payouts",
    indices = [Index(value = ["referredUserId"], unique = true), Index(value = ["referrerUserId"])]
)
data class ReferralPayoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val referrerUserId: Long,
    val referredUserId: Long,
    val commissionPaisa: Long,
    val paidAt: Long = System.currentTimeMillis()
)

/**
 * Enforces at most one daily bonus per user per calendar date key.
 */
@Entity(
    tableName = "daily_bonus_claims",
    indices = [Index(value = ["userId", "claimDateKey"], unique = true)]
)
data class DailyBonusClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val claimDateKey: String,
    val amountPaisa: Long,
    val claimedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "withdrawal_requests",
    indices = [Index(value = ["userId"]), Index(value = ["status"])]
)
data class WithdrawalRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val method: String,
    val targetNumber: String,
    val amountPaisa: Long,
    val status: String = WithdrawalStatus.PENDING,
    val adminNote: String = "",
    val requestedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["userId"]), Index(value = ["createdAt"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val type: String,
    val title: String,
    val detail: String,
    val amountPaisa: Long,
    val status: String,
    val referenceKey: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val referralCommissionPaisa: Long = 500L,   // ৳5
    val referralThresholdPaisa: Long = 7000L,   // ৳70
    val referralEnabled: Boolean = true,
    val dailyBonusPaisa: Long = 200L,           // ৳2
    val dailyBonusEnabled: Boolean = true,
    val minRechargePaisa: Long = 3000L,         // ৳30
    val minNagadPaisa: Long = 7000L,            // ৳70
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "admin_notifications",
    indices = [Index(value = ["isActive"]), Index(value = ["updatedAt"])]
)
data class AdminNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val message: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class LeaderboardEntry(
    val userId: Long,
    val fullName: String,
    val mobileMasked: String,
    val totalEarningsPaisa: Long,
    val referralCount: Int
)

data class SubmissionWithDetails(
    val submission: TaskSubmissionEntity,
    val taskTitle: String,
    val userName: String,
    val userMobile: String
)

data class WithdrawalWithUser(
    val request: WithdrawalRequestEntity,
    val userName: String,
    val userMobile: String
)

data class TransactionWithUser(
    val transaction: TransactionEntity,
    val userName: String,
    val userMobile: String
)

data class ReferredFriendItem(
    val userId: Long,
    val fullName: String,
    val mobileMasked: String,
    val totalEarningsPaisa: Long,
    val commissionPaid: Boolean,
    val commissionPaisa: Long,
    val joinedAt: Long
)
