package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE mobileNumber = :mobile LIMIT 1")
    suspend fun findByMobile(mobile: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun findByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE referredByUserId = :referrerId ORDER BY createdAt DESC")
    fun observeReferredUsers(referrerId: Long): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users WHERE referredByUserId = :referrerId")
    fun observeReferralCount(referrerId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM users WHERE isAdmin = 1")
    suspend fun countAdmins(): Int

    @Query("SELECT COUNT(*) FROM users WHERE isAdmin = 1")
    fun observeAdminCount(): Flow<Int>

    @Query("UPDATE users SET balancePaisa = balancePaisa + :delta, totalEarningsPaisa = totalEarningsPaisa + :earningsDelta WHERE id = :userId")
    suspend fun adjustBalanceAndEarnings(userId: Long, delta: Long, earningsDelta: Long): Int

    @Query("UPDATE users SET balancePaisa = balancePaisa - :amount WHERE id = :userId AND balancePaisa >= :amount")
    suspend fun debitBalanceIfSufficient(userId: Long, amount: Long): Int

    @Query("UPDATE users SET balancePaisa = balancePaisa + :amount WHERE id = :userId")
    suspend fun creditBalanceOnly(userId: Long, amount: Long): Int

    @Query("UPDATE users SET isSuspended = :suspended WHERE id = :userId")
    suspend fun setSuspended(userId: Long, suspended: Boolean): Int

    @Query("SELECT * FROM users WHERE isAdmin = 0 ORDER BY totalEarningsPaisa DESC LIMIT 50")
    fun observeNonAdminUsersForLeaderboard(): Flow<List<UserEntity>>
}

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE token = :token LIMIT 1")
    suspend fun findByToken(token: String): SessionEntity?

    @Query("DELETE FROM sessions WHERE token = :token")
    suspend fun deleteByToken(token: String)

    @Query("DELETE FROM sessions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)
}

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun findById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE isActive = 1 ORDER BY createdAt DESC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>
}

@Dao
interface TaskSubmissionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubmission(submission: TaskSubmissionEntity): Long

    @Update
    suspend fun updateSubmission(submission: TaskSubmissionEntity)

    @Query("SELECT * FROM task_submissions WHERE taskId = :taskId AND userId = :userId LIMIT 1")
    suspend fun findByTaskAndUser(taskId: Long, userId: Long): TaskSubmissionEntity?

    @Query("SELECT * FROM task_submissions WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): TaskSubmissionEntity?

    @Query("SELECT * FROM task_submissions WHERE userId = :userId ORDER BY submittedAt DESC")
    fun observeForUser(userId: Long): Flow<List<TaskSubmissionEntity>>

    @Query("SELECT * FROM task_submissions ORDER BY CASE status WHEN 'PENDING' THEN 0 WHEN 'APPROVED' THEN 1 ELSE 2 END, submittedAt DESC")
    fun observeAll(): Flow<List<TaskSubmissionEntity>>

    @Query("UPDATE task_submissions SET status = :newStatus, adminNote = :note, reviewedAt = :reviewedAt WHERE id = :id AND status = 'PENDING'")
    suspend fun transitionFromPending(id: Long, newStatus: String, note: String, reviewedAt: Long): Int
}

@Dao
interface RewardLedgerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCreditedTaskReward(entity: CreditedTaskRewardEntity): Long

    @Query("SELECT COUNT(*) FROM credited_task_rewards WHERE taskId = :taskId AND userId = :userId")
    suspend fun countCreditedTaskReward(taskId: Long, userId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReferralPayout(payout: ReferralPayoutEntity): Long

    @Query("SELECT * FROM referral_payouts WHERE referredUserId = :referredUserId LIMIT 1")
    suspend fun findReferralPayoutForReferredUser(referredUserId: Long): ReferralPayoutEntity?

    @Query("SELECT * FROM referral_payouts WHERE referrerUserId = :referrerId ORDER BY paidAt DESC")
    fun observeReferralPayoutsForReferrer(referrerId: Long): Flow<List<ReferralPayoutEntity>>

    @Query("SELECT * FROM referral_payouts ORDER BY paidAt DESC")
    fun observeAllReferralPayouts(): Flow<List<ReferralPayoutEntity>>
}

@Dao
interface DailyBonusDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertClaim(claim: DailyBonusClaimEntity): Long

    @Query("SELECT * FROM daily_bonus_claims WHERE userId = :userId AND claimDateKey = :dateKey LIMIT 1")
    suspend fun findClaim(userId: Long, dateKey: String): DailyBonusClaimEntity?

    @Query("SELECT * FROM daily_bonus_claims WHERE userId = :userId AND claimDateKey = :dateKey LIMIT 1")
    fun observeClaimForDate(userId: Long, dateKey: String): Flow<DailyBonusClaimEntity?>

    @Query("SELECT COUNT(*) FROM daily_bonus_claims")
    fun observeTotalClaimsCount(): Flow<Int>

    @Query("SELECT * FROM daily_bonus_claims ORDER BY claimedAt DESC LIMIT 100")
    fun observeAllClaims(): Flow<List<DailyBonusClaimEntity>>
}

@Dao
interface WithdrawalDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRequest(request: WithdrawalRequestEntity): Long

    @Query("SELECT * FROM withdrawal_requests WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): WithdrawalRequestEntity?

    @Query("SELECT * FROM withdrawal_requests WHERE userId = :userId ORDER BY requestedAt DESC")
    fun observeForUser(userId: Long): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests ORDER BY CASE status WHEN 'PENDING' THEN 0 WHEN 'APPROVED' THEN 1 ELSE 2 END, requestedAt DESC")
    fun observeAll(): Flow<List<WithdrawalRequestEntity>>

    @Query("UPDATE withdrawal_requests SET status = :newStatus, adminNote = :note, reviewedAt = :reviewedAt WHERE id = :id AND status = 'PENDING'")
    suspend fun transitionFromPending(id: Long, newStatus: String, note: String, reviewedAt: Long): Int
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tx: TransactionEntity): Long

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeForUser(userId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY createdAt DESC LIMIT 500")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("UPDATE transactions SET status = :newStatus, detail = :detail WHERE referenceKey = :refKey")
    suspend fun updateByReferenceKey(refKey: String, newStatus: String, detail: String)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: AppSettingsEntity)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM admin_notifications ORDER BY isActive DESC, updatedAt DESC")
    fun observeAll(): Flow<List<AdminNotificationEntity>>

    @Query("SELECT * FROM admin_notifications WHERE isActive = 1 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<AdminNotificationEntity>>

    @Query("SELECT * FROM admin_notifications WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): AdminNotificationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(notification: AdminNotificationEntity): Long

    @Update
    suspend fun update(notification: AdminNotificationEntity)

    @Query("UPDATE admin_notifications SET isActive = :isActive, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean, updatedAt: Long): Int

    @Query("DELETE FROM admin_notifications WHERE id = :id")
    suspend fun deleteById(id: Long)
}
