package com.example.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.data.local.AdminConfig
import com.example.data.local.AdminNotificationEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.CreditedTaskRewardEntity
import com.example.data.local.DailyBonusClaimEntity
import com.example.data.local.ReferralPayoutEntity
import com.example.data.local.SessionEntity
import com.example.data.local.SessionStore
import com.example.data.local.SubmissionStatus
import com.example.data.local.TakaDatabase
import com.example.data.local.TaskEntity
import com.example.data.local.TaskSubmissionEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TxStatus
import com.example.data.local.TxType
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalMethod
import com.example.data.local.WithdrawalRequestEntity
import com.example.data.local.WithdrawalStatus
import com.example.data.security.PasswordHasher
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale

sealed class RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>()
    data class Error(val message: String) : RepoResult<Nothing>()
}

class TakaRepository(
    private val db: TakaDatabase,
    private val sessionStore: SessionStore
) {
    private val userDao = db.userDao()
    private val sessionDao = db.sessionDao()
    private val taskDao = db.taskDao()
    private val submissionDao = db.taskSubmissionDao()
    private val ledgerDao = db.rewardLedgerDao()
    private val bonusDao = db.dailyBonusDao()
    private val withdrawalDao = db.withdrawalDao()
    private val txDao = db.transactionDao()
    private val settingsDao = db.settingsDao()
    private val notificationDao = db.notificationDao()

    val settingsFlow: Flow<AppSettingsEntity> = settingsDao.observeSettings()
        .map { it ?: AppSettingsEntity() }

    val hasAnyAdminFlow: Flow<Boolean> = userDao.observeAdminCount().map { it > 0 }
    val activeTasksFlow: Flow<List<TaskEntity>> = taskDao.observeActiveTasks()
    val allTasksFlow: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    val allUsersFlow: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val allSubmissionsFlow: Flow<List<TaskSubmissionEntity>> = submissionDao.observeAll()
    val allWithdrawalsFlow: Flow<List<WithdrawalRequestEntity>> = withdrawalDao.observeAll()
    val allTransactionsFlow: Flow<List<TransactionEntity>> = txDao.observeAll()
    val allReferralPayoutsFlow: Flow<List<ReferralPayoutEntity>> = ledgerDao.observeAllReferralPayouts()
    val leaderboardUsersFlow: Flow<List<UserEntity>> = userDao.observeNonAdminUsersForLeaderboard()
    val totalDailyBonusClaimsFlow: Flow<Int> = bonusDao.observeTotalClaimsCount()
    val activeNotificationsFlow: Flow<List<AdminNotificationEntity>> = notificationDao.observeActive()
    val allNotificationsFlow: Flow<List<AdminNotificationEntity>> = notificationDao.observeAll()

    fun observeUser(userId: Long): Flow<UserEntity?> = userDao.observeById(userId)
    fun observeUserSubmissions(userId: Long): Flow<List<TaskSubmissionEntity>> = submissionDao.observeForUser(userId)
    fun observeUserWithdrawals(userId: Long): Flow<List<WithdrawalRequestEntity>> = withdrawalDao.observeForUser(userId)
    fun observeUserTransactions(userId: Long): Flow<List<TransactionEntity>> = txDao.observeForUser(userId)
    fun observeReferredUsers(referrerId: Long): Flow<List<UserEntity>> = userDao.observeReferredUsers(referrerId)
    fun observeReferralCount(referrerId: Long): Flow<Int> = userDao.observeReferralCount(referrerId)
    fun observeReferralPayoutsForReferrer(referrerId: Long): Flow<List<ReferralPayoutEntity>> =
        ledgerDao.observeReferralPayoutsForReferrer(referrerId)

    fun observeTodayBonusClaim(userId: Long): Flow<DailyBonusClaimEntity?> =
        bonusDao.observeClaimForDate(userId, Formatters.todayDateKey())

    suspend fun ensureSettingsSeeded() = withContext(Dispatchers.IO) {
        if (settingsDao.getSettings() == null) {
            settingsDao.saveSettings(AppSettingsEntity())
        }
    }

    suspend fun restoreSessionUser(): UserEntity? = withContext(Dispatchers.IO) {
        ensureSettingsSeeded()
        val token = sessionStore.getToken() ?: return@withContext null
        val session = sessionDao.findByToken(token) ?: run {
            sessionStore.clear()
            return@withContext null
        }
        val user = userDao.findById(session.userId)
        if (user == null || user.isSuspended) {
            sessionDao.deleteByToken(token)
            sessionStore.clear()
            return@withContext null
        }
        user
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        val token = sessionStore.getToken()
        if (token != null) {
            sessionDao.deleteByToken(token)
        }
        sessionStore.clear()
    }

    fun savePendingReferralCode(code: String) {
        Formatters.sanitizeReferralCode(code)?.let { sessionStore.savePendingReferralCode(it) }
    }

    fun getPendingReferralCode(): String? = Formatters.sanitizeReferralCode(sessionStore.getPendingReferralCode())

    fun clearPendingReferralCode() {
        sessionStore.clearPendingReferralCode()
    }

    suspend fun registerUser(
        fullName: String,
        mobileRaw: String,
        password: String,
        confirmPassword: String,
        referralCodeRaw: String
    ): RepoResult<UserEntity> = withContext(Dispatchers.IO) {
        val name = fullName.trim()
        val mobile = Formatters.normalizeMobile(mobileRaw)
        val refCodeInput = referralCodeRaw.trim().uppercase(Locale.US)

        if (name.length < 2) return@withContext RepoResult.Error("Please enter your full name.")
        if (!Formatters.isValidMobile(mobile)) {
            return@withContext RepoResult.Error("Enter a valid active mobile number (10–15 digits).")
        }
        if (password.length < 6) {
            return@withContext RepoResult.Error("Password must be at least 6 characters.")
        }
        if (password != confirmPassword) {
            return@withContext RepoResult.Error("Passwords do not match.")
        }

        val hashed = PasswordHasher.hash(password)
        try {
            val user = db.withTransaction {
                ensureSettingsExistsInternal()
                if (userDao.findByMobile(mobile) != null) {
                    throw IllegalArgumentException("This mobile number is already registered. Please log in.")
                }

                var referrerId: Long? = null
                if (refCodeInput.isNotEmpty()) {
                    val referrer = userDao.findByReferralCode(refCodeInput)
                        ?: throw IllegalArgumentException("Referral code not found. Leave blank or check the code.")
                    if (referrer.isSuspended) {
                        throw IllegalArgumentException("That referral code is currently unavailable.")
                    }
                    referrerId = referrer.id
                }

                val myCode = generateUniqueReferralCode()
                val newUser = UserEntity(
                    fullName = name,
                    mobileNumber = mobile,
                    passwordHash = hashed,
                    referralCode = myCode,
                    referredByUserId = referrerId,
                    balancePaisa = 0L,
                    totalEarningsPaisa = 0L,
                    isAdmin = false,
                    isSuspended = false
                )
                val id = userDao.insertUser(newUser)
                val saved = newUser.copy(id = id)
                createSessionInternal(id)
                saved
            }
            // Clear pending deep-link code only after registration succeeds.
            sessionStore.clearPendingReferralCode()
            RepoResult.Success(user)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Could not register account.")
        } catch (_: SQLiteConstraintException) {
            RepoResult.Error("This mobile number is already registered.")
        }
    }

    suspend fun loginUser(
        identifierRaw: String,
        password: String,
        requireAdmin: Boolean = false
    ): RepoResult<UserEntity> = withContext(Dispatchers.IO) {
        val trimmed = identifierRaw.trim()
        val isEmail = trimmed.contains("@")
        if (password.isEmpty()) {
            return@withContext RepoResult.Error("Please enter your password.")
        }

        val user = if (requireAdmin && isEmail) {
            userDao.findByEmail(trimmed.lowercase(Locale.US))
                ?: return@withContext RepoResult.Error("Invalid admin email or password.")
        } else {
            val mobile = Formatters.normalizeMobile(trimmed)
            if (!Formatters.isValidMobile(mobile)) {
                val label = if (requireAdmin) "admin email or mobile number" else "mobile number"
                return@withContext RepoResult.Error("Enter a valid $label.")
            }
            userDao.findByMobile(mobile)
                ?: return@withContext RepoResult.Error("Invalid mobile number or password.")
        }

        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return@withContext RepoResult.Error("Invalid credentials. Please try again.")
        }
        if (requireAdmin && !user.isAdmin) {
            return@withContext RepoResult.Error("This account does not have admin privileges.")
        }
        if (user.isSuspended) {
            return@withContext RepoResult.Error("Your account has been suspended. Please contact admin.")
        }

        db.withTransaction {
            createSessionInternal(user.id)
        }
        RepoResult.Success(user)
    }

    /**
     * One-time bootstrap that lets the authorized owner claim the first Admin account with
     * sreerajkormorkarkormokar@gmail.com and a hashed personal password. Locks once claimed.
     */
    suspend fun claimFirstAdmin(
        fullName: String,
        emailRaw: String,
        mobileRaw: String,
        password: String,
        confirmPassword: String
    ): RepoResult<UserEntity> = withContext(Dispatchers.IO) {
        val name = fullName.trim()
        val email = emailRaw.trim().lowercase(Locale.US)
        val mobile = Formatters.normalizeMobile(mobileRaw)
        if (name.length < 2) return@withContext RepoResult.Error("Enter admin full name.")
        if (email != AdminConfig.AUTHORIZED_ADMIN_EMAIL.lowercase(Locale.US)) {
            return@withContext RepoResult.Error(
                "Only the authorized admin email (${AdminConfig.AUTHORIZED_ADMIN_EMAIL}) can set up the Admin Panel."
            )
        }
        if (!Formatters.isValidMobile(mobile)) {
            return@withContext RepoResult.Error("Enter a valid admin mobile number (10–15 digits).")
        }
        if (password.length < 6) {
            return@withContext RepoResult.Error("Admin password must be at least 6 characters.")
        }
        if (password != confirmPassword) {
            return@withContext RepoResult.Error("Passwords do not match.")
        }
        val hashed = PasswordHasher.hash(password)
        try {
            val admin = db.withTransaction {
                ensureSettingsExistsInternal()
                if (userDao.countAdmins() > 0) {
                    throw IllegalArgumentException("Admin account is already set up. Please log in instead.")
                }
                if (userDao.findByMobile(mobile) != null) {
                    throw IllegalArgumentException("This mobile number is already in use. Choose another number for Admin.")
                }
                val code = generateUniqueReferralCode()
                val entity = UserEntity(
                    fullName = name,
                    mobileNumber = mobile,
                    email = email,
                    passwordHash = hashed,
                    referralCode = code,
                    isAdmin = true
                )
                val id = userDao.insertUser(entity)
                val saved = entity.copy(id = id)
                createSessionInternal(id)
                saved
            }
            RepoResult.Success(admin)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Could not create admin account.")
        } catch (_: SQLiteConstraintException) {
            RepoResult.Error("Admin email or mobile number is already registered.")
        }
    }

    suspend fun claimDailyBonus(userId: Long): RepoResult<Long> = withContext(Dispatchers.IO) {
        try {
            val amount = db.withTransaction {
                val user = requireActiveUser(userId)
                val settings = getSettingsInternal()
                if (!settings.dailyBonusEnabled || settings.dailyBonusPaisa <= 0L) {
                    throw IllegalArgumentException("Daily bonus is currently paused by Admin.")
                }
                val today = Formatters.todayDateKey()
                if (bonusDao.findClaim(user.id, today) != null) {
                    throw IllegalArgumentException("You already claimed today's bonus. Come back tomorrow!")
                }
                val bonusAmount = settings.dailyBonusPaisa
                bonusDao.insertClaim(
                    DailyBonusClaimEntity(
                        userId = user.id,
                        claimDateKey = today,
                        amountPaisa = bonusAmount
                    )
                )
                userDao.adjustBalanceAndEarnings(user.id, delta = bonusAmount, earningsDelta = bonusAmount)
                txDao.insert(
                    TransactionEntity(
                        userId = user.id,
                        type = TxType.DAILY_BONUS,
                        title = "Daily Bonus Claimed",
                        detail = "Check-in bonus for $today",
                        amountPaisa = bonusAmount,
                        status = TxStatus.COMPLETED,
                        referenceKey = "BONUS_${user.id}_$today"
                    )
                )
                checkAndPayReferralCommissionInternal(user.id, settings)
                bonusAmount
            }
            RepoResult.Success(amount)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Unable to claim daily bonus.")
        } catch (_: SQLiteConstraintException) {
            RepoResult.Error("Today's bonus was already claimed.")
        }
    }

    suspend fun submitTaskProof(
        userId: Long,
        taskId: Long,
        proofRaw: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val proof = proofRaw.trim()
        if (proof.length < 4) {
            return@withContext RepoResult.Error("Please enter valid completion proof (at least 4 characters).")
        }
        try {
            db.withTransaction {
                val user = requireActiveUser(userId)
                val task = taskDao.findById(taskId)
                    ?: throw IllegalArgumentException("This task is no longer available.")
                if (!task.isActive) {
                    throw IllegalArgumentException("This task is currently paused.")
                }
                if (ledgerDao.countCreditedTaskReward(task.id, user.id) > 0) {
                    throw IllegalArgumentException("Reward already credited for this task.")
                }
                val existing = submissionDao.findByTaskAndUser(task.id, user.id)
                if (existing != null) {
                    when (existing.status) {
                        SubmissionStatus.PENDING ->
                            throw IllegalArgumentException("Your proof is already pending admin review.")
                        SubmissionStatus.APPROVED ->
                            throw IllegalArgumentException("You already completed and earned from this task.")
                        SubmissionStatus.REJECTED -> {
                            submissionDao.updateSubmission(
                                existing.copy(
                                    proofText = proof,
                                    status = SubmissionStatus.PENDING,
                                    rewardPaisaSnapshot = task.rewardPaisa,
                                    adminNote = "",
                                    submittedAt = System.currentTimeMillis(),
                                    reviewedAt = null
                                )
                            )
                        }
                    }
                } else {
                    submissionDao.insertSubmission(
                        TaskSubmissionEntity(
                            taskId = task.id,
                            userId = user.id,
                            proofText = proof,
                            status = SubmissionStatus.PENDING,
                            rewardPaisaSnapshot = task.rewardPaisa
                        )
                    )
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Could not submit task proof.")
        }
    }

    suspend fun requestWithdrawal(
        userId: Long,
        method: String,
        targetNumberRaw: String,
        amountInput: String
    ): RepoResult<Long> = withContext(Dispatchers.IO) {
        val targetNumber = Formatters.normalizeMobile(targetNumberRaw)
        val amountPaisa = Formatters.parseTakaToPaisa(amountInput)
            ?: return@withContext RepoResult.Error("Enter a valid withdrawal amount.")

        if (!Formatters.isValidMobile(targetNumber)) {
            val label = if (method == WithdrawalMethod.NAGAD) "Nagad number" else "mobile number"
            return@withContext RepoResult.Error("Enter a valid $label (10–15 digits).")
        }
        if (amountPaisa <= 0L) {
            return@withContext RepoResult.Error("Withdrawal amount must be greater than ৳0.")
        }

        try {
            val reqId = db.withTransaction {
                val user = requireActiveUser(userId)
                val settings = getSettingsInternal()
                val minRequired = if (method == WithdrawalMethod.NAGAD) {
                    settings.minNagadPaisa
                } else {
                    settings.minRechargePaisa
                }
                if (amountPaisa < minRequired) {
                    val label = if (method == WithdrawalMethod.NAGAD) "Nagad withdrawal" else "Mobile Recharge"
                    throw IllegalArgumentException(
                        "Minimum $label is ${Formatters.formatTaka(minRequired)}."
                    )
                }
                val debitedRows = userDao.debitBalanceIfSufficient(user.id, amountPaisa)
                if (debitedRows == 0) {
                    throw IllegalArgumentException(
                        "Insufficient balance. Available: ${Formatters.formatTaka(user.balancePaisa)}."
                    )
                }
                val id = withdrawalDao.insertRequest(
                    WithdrawalRequestEntity(
                        userId = user.id,
                        method = method,
                        targetNumber = targetNumber,
                        amountPaisa = amountPaisa,
                        status = WithdrawalStatus.PENDING
                    )
                )
                val isNagad = method == WithdrawalMethod.NAGAD
                txDao.insert(
                    TransactionEntity(
                        userId = user.id,
                        type = if (isNagad) TxType.WITHDRAW_NAGAD else TxType.WITHDRAW_RECHARGE,
                        title = if (isNagad) "Nagad Withdrawal" else "Mobile Recharge",
                        detail = "To $targetNumber • Awaiting admin approval",
                        amountPaisa = -amountPaisa,
                        status = TxStatus.PENDING,
                        referenceKey = "WITHDRAW_$id"
                    )
                )
                id
            }
            RepoResult.Success(reqId)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Unable to submit withdrawal request.")
        }
    }

    // ---- ADMIN OPERATIONS ----

    suspend fun saveTask(
        adminId: Long,
        taskId: Long?,
        title: String,
        description: String,
        instructions: String,
        category: String,
        rewardInput: String,
        proofPrompt: String,
        isActive: Boolean,
        taskUrlRaw: String = ""
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanReward = Formatters.parseTakaToPaisa(rewardInput)
        val exactTaskUrl = Formatters.normalizeTaskUrl(taskUrlRaw)
        if (cleanTitle.length < 3) return@withContext RepoResult.Error("Task title is too short.")
        if (cleanDesc.length < 5) return@withContext RepoResult.Error("Add a clear task description.")
        if (cleanReward == null || cleanReward <= 0L) {
            return@withContext RepoResult.Error("Reward must be greater than ৳0.")
        }
        if (exactTaskUrl.isNotEmpty() && !Formatters.isSafeWebUrl(exactTaskUrl)) {
            return@withContext RepoResult.Error("Task URL must be a valid link starting with http:// or https://")
        }
        try {
            db.withTransaction {
                requireAdmin(adminId)
                val now = System.currentTimeMillis()
                if (taskId == null) {
                    taskDao.insertTask(
                        TaskEntity(
                            title = cleanTitle,
                            description = cleanDesc,
                            instructions = instructions.trim().ifEmpty { cleanDesc },
                            category = category.trim().ifEmpty { "Daily" },
                            rewardPaisa = cleanReward,
                            proofPrompt = proofPrompt.trim().ifEmpty { "Enter username, link, or confirmation ID" },
                            taskUrl = exactTaskUrl,
                            isActive = isActive,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                } else {
                    val existing = taskDao.findById(taskId)
                        ?: throw IllegalArgumentException("Task not found.")
                    taskDao.updateTask(
                        existing.copy(
                            title = cleanTitle,
                            description = cleanDesc,
                            instructions = instructions.trim().ifEmpty { cleanDesc },
                            category = category.trim().ifEmpty { "Daily" },
                            rewardPaisa = cleanReward,
                            proofPrompt = proofPrompt.trim().ifEmpty { "Enter username, link, or confirmation ID" },
                            taskUrl = exactTaskUrl,
                            isActive = isActive,
                            updatedAt = now
                        )
                    )
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to save task.")
        }
    }

    suspend fun deleteTask(adminId: Long, taskId: Long): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                requireAdmin(adminId)
                taskDao.deleteTaskById(taskId)
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to delete task.")
        }
    }

    suspend fun toggleTaskActive(adminId: Long, taskId: Long, active: Boolean): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                db.withTransaction {
                    requireAdmin(adminId)
                    val task = taskDao.findById(taskId) ?: throw IllegalArgumentException("Task not found.")
                    taskDao.updateTask(task.copy(isActive = active, updatedAt = System.currentTimeMillis()))
                }
                RepoResult.Success(Unit)
            } catch (e: IllegalArgumentException) {
                RepoResult.Error(e.message ?: "Failed to update task.")
            }
        }

    suspend fun reviewSubmission(
        adminId: Long,
        submissionId: Long,
        approve: Boolean,
        adminNote: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                requireAdmin(adminId)
                val sub = submissionDao.findById(submissionId)
                    ?: throw IllegalArgumentException("Submission not found.")
                val now = System.currentTimeMillis()
                val targetStatus = if (approve) SubmissionStatus.APPROVED else SubmissionStatus.REJECTED
                val updated = submissionDao.transitionFromPending(
                    id = sub.id,
                    newStatus = targetStatus,
                    note = adminNote.trim(),
                    reviewedAt = now
                )
                if (updated == 0) {
                    throw IllegalArgumentException("This submission has already been reviewed.")
                }

                val taskTitle = taskDao.findById(sub.taskId)?.title ?: "Daily Task"
                if (approve) {
                    // DB-level unique constraint guarantees no duplicate task reward.
                    if (ledgerDao.countCreditedTaskReward(sub.taskId, sub.userId) > 0) {
                        throw IllegalArgumentException("Reward was already credited for this task.")
                    }
                    ledgerDao.insertCreditedTaskReward(
                        CreditedTaskRewardEntity(
                            taskId = sub.taskId,
                            userId = sub.userId,
                            amountPaisa = sub.rewardPaisaSnapshot,
                            creditedAt = now
                        )
                    )
                    userDao.adjustBalanceAndEarnings(
                        userId = sub.userId,
                        delta = sub.rewardPaisaSnapshot,
                        earningsDelta = sub.rewardPaisaSnapshot
                    )
                    txDao.insert(
                        TransactionEntity(
                            userId = sub.userId,
                            type = TxType.TASK_REWARD,
                            title = "Task Approved: $taskTitle",
                            detail = adminNote.trim().ifEmpty { "Proof verified by admin" },
                            amountPaisa = sub.rewardPaisaSnapshot,
                            status = TxStatus.APPROVED,
                            referenceKey = "TASK_${sub.taskId}_${sub.userId}",
                            createdAt = now
                        )
                    )
                    checkAndPayReferralCommissionInternal(sub.userId, getSettingsInternal())
                } else {
                    txDao.insert(
                        TransactionEntity(
                            userId = sub.userId,
                            type = TxType.TASK_REWARD,
                            title = "Task Rejected: $taskTitle",
                            detail = adminNote.trim().ifEmpty { "Proof did not meet requirements" },
                            amountPaisa = 0L,
                            status = TxStatus.REJECTED,
                            createdAt = now
                        )
                    )
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to review submission.")
        } catch (_: SQLiteConstraintException) {
            RepoResult.Error("Duplicate task reward prevented.")
        }
    }

    suspend fun reviewWithdrawal(
        adminId: Long,
        requestId: Long,
        approve: Boolean,
        adminNote: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                requireAdmin(adminId)
                val req = withdrawalDao.findById(requestId)
                    ?: throw IllegalArgumentException("Withdrawal request not found.")
                val now = System.currentTimeMillis()
                val newStatus = if (approve) WithdrawalStatus.APPROVED else WithdrawalStatus.REJECTED
                val updated = withdrawalDao.transitionFromPending(
                    id = req.id,
                    newStatus = newStatus,
                    note = adminNote.trim(),
                    reviewedAt = now
                )
                if (updated == 0) {
                    throw IllegalArgumentException("This withdrawal request was already processed.")
                }

                val methodLabel = if (req.method == WithdrawalMethod.NAGAD) "Nagad" else "Mobile Recharge"
                if (approve) {
                    txDao.updateByReferenceKey(
                        refKey = "WITHDRAW_${req.id}",
                        newStatus = TxStatus.APPROVED,
                        detail = "Paid to ${req.targetNumber}" + if (adminNote.isNotBlank()) " • ${adminNote.trim()}" else ""
                    )
                } else {
                    // Refund held balance back to user atomically.
                    userDao.creditBalanceOnly(req.userId, req.amountPaisa)
                    txDao.updateByReferenceKey(
                        refKey = "WITHDRAW_${req.id}",
                        newStatus = TxStatus.REJECTED,
                        detail = "Rejected ($methodLabel ${req.targetNumber})" + if (adminNote.isNotBlank()) " • ${adminNote.trim()}" else ""
                    )
                    txDao.insert(
                        TransactionEntity(
                            userId = req.userId,
                            type = TxType.WITHDRAW_REFUND,
                            title = "$methodLabel Refund",
                            detail = "Returned to wallet after request rejection",
                            amountPaisa = req.amountPaisa,
                            status = TxStatus.COMPLETED,
                            referenceKey = "REFUND_${req.id}",
                            createdAt = now
                        )
                    )
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to process withdrawal.")
        }
    }

    suspend fun adjustUserBalance(
        adminId: Long,
        targetUserId: Long,
        amountInput: String,
        isCredit: Boolean,
        reason: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val amountPaisa = Formatters.parseTakaToPaisa(amountInput)
            ?: return@withContext RepoResult.Error("Enter a valid Taka amount.")
        if (amountPaisa <= 0L) return@withContext RepoResult.Error("Amount must be greater than ৳0.")
        val cleanReason = reason.trim().ifEmpty {
            if (isCredit) "Admin balance credit" else "Admin balance deduction"
        }
        try {
            db.withTransaction {
                requireAdmin(adminId)
                val target = userDao.findById(targetUserId)
                    ?: throw IllegalArgumentException("User not found.")
                if (isCredit) {
                    userDao.adjustBalanceAndEarnings(target.id, delta = amountPaisa, earningsDelta = amountPaisa)
                    txDao.insert(
                        TransactionEntity(
                            userId = target.id,
                            type = TxType.ADMIN_CREDIT,
                            title = "Admin Credit",
                            detail = cleanReason,
                            amountPaisa = amountPaisa,
                            status = TxStatus.COMPLETED
                        )
                    )
                    checkAndPayReferralCommissionInternal(target.id, getSettingsInternal())
                } else {
                    val rows = userDao.debitBalanceIfSufficient(target.id, amountPaisa)
                    if (rows == 0) {
                        throw IllegalArgumentException("Cannot deduct more than current balance (${Formatters.formatTaka(target.balancePaisa)}).")
                    }
                    txDao.insert(
                        TransactionEntity(
                            userId = target.id,
                            type = TxType.ADMIN_DEBIT,
                            title = "Admin Adjustment",
                            detail = cleanReason,
                            amountPaisa = -amountPaisa,
                            status = TxStatus.COMPLETED
                        )
                    )
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to adjust user balance.")
        }
    }

    suspend fun setUserSuspended(
        adminId: Long,
        targetUserId: Long,
        suspend: Boolean
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                requireAdmin(adminId)
                if (adminId == targetUserId) {
                    throw IllegalArgumentException("You cannot suspend your own admin account.")
                }
                val target = userDao.findById(targetUserId)
                    ?: throw IllegalArgumentException("User not found.")
                if (target.isAdmin) {
                    throw IllegalArgumentException("Cannot suspend an admin account.")
                }
                userDao.setSuspended(targetUserId, suspend)
                if (suspend) {
                    sessionDao.deleteAllForUser(targetUserId)
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to update account status.")
        }
    }

    suspend fun updateSettings(
        adminId: Long,
        referralCommissionInput: String,
        referralThresholdInput: String,
        referralEnabled: Boolean,
        dailyBonusInput: String,
        dailyBonusEnabled: Boolean,
        minRechargeInput: String,
        minNagadInput: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val commission = Formatters.parseTakaToPaisa(referralCommissionInput)
            ?: return@withContext RepoResult.Error("Invalid referral commission amount.")
        val threshold = Formatters.parseTakaToPaisa(referralThresholdInput)
            ?: return@withContext RepoResult.Error("Invalid referral target earnings.")
        val bonus = Formatters.parseTakaToPaisa(dailyBonusInput)
            ?: return@withContext RepoResult.Error("Invalid daily bonus amount.")
        val minRecharge = Formatters.parseTakaToPaisa(minRechargeInput)
            ?: return@withContext RepoResult.Error("Invalid minimum recharge amount.")
        val minNagad = Formatters.parseTakaToPaisa(minNagadInput)
            ?: return@withContext RepoResult.Error("Invalid minimum Nagad withdrawal amount.")
        if (minRecharge <= 0 || minNagad <= 0) {
            return@withContext RepoResult.Error("Minimum withdrawal amounts must be above ৳0.")
        }
        try {
            db.withTransaction {
                requireAdmin(adminId)
                settingsDao.saveSettings(
                    AppSettingsEntity(
                        id = 1,
                        referralCommissionPaisa = commission,
                        referralThresholdPaisa = threshold,
                        referralEnabled = referralEnabled,
                        dailyBonusPaisa = bonus,
                        dailyBonusEnabled = dailyBonusEnabled,
                        minRechargePaisa = minRecharge,
                        minNagadPaisa = minNagad,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to save settings.")
        }
    }

    // ---- ADMIN NOTIFICATION MANAGEMENT ----

    suspend fun publishNotification(
        adminId: Long,
        messageRaw: String,
        isActive: Boolean = true
    ): RepoResult<Long> = withContext(Dispatchers.IO) {
        val message = messageRaw.trim()
        if (message.length < 2) {
            return@withContext RepoResult.Error("Please enter an announcement message.")
        }
        if (message.length > 500) {
            return@withContext RepoResult.Error("Announcement message must be 500 characters or fewer.")
        }
        try {
            val id = db.withTransaction {
                requireAdmin(adminId)
                val now = System.currentTimeMillis()
                notificationDao.insert(
                    AdminNotificationEntity(
                        message = message,
                        isActive = isActive,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            RepoResult.Success(id)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to publish notification.")
        }
    }

    suspend fun updateNotification(
        adminId: Long,
        notificationId: Long,
        messageRaw: String,
        isActive: Boolean
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val message = messageRaw.trim()
        if (message.length < 2) {
            return@withContext RepoResult.Error("Announcement message cannot be empty.")
        }
        if (message.length > 500) {
            return@withContext RepoResult.Error("Announcement message must be 500 characters or fewer.")
        }
        try {
            db.withTransaction {
                requireAdmin(adminId)
                val existing = notificationDao.findById(notificationId)
                    ?: throw IllegalArgumentException("Notification not found.")
                notificationDao.update(
                    existing.copy(
                        message = message,
                        isActive = isActive,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to update notification.")
        }
    }

    suspend fun toggleNotificationActive(
        adminId: Long,
        notificationId: Long,
        isActive: Boolean
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                requireAdmin(adminId)
                val rows = notificationDao.setActive(notificationId, isActive, System.currentTimeMillis())
                if (rows == 0) {
                    throw IllegalArgumentException("Notification not found.")
                }
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to toggle notification.")
        }
    }

    suspend fun deleteNotification(
        adminId: Long,
        notificationId: Long
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                requireAdmin(adminId)
                notificationDao.deleteById(notificationId)
            }
            RepoResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            RepoResult.Error(e.message ?: "Failed to delete notification.")
        }
    }

    // ---- INTERNAL TRANSACTION HELPERS ----

    private suspend fun ensureSettingsExistsInternal() {
        if (settingsDao.getSettings() == null) {
            settingsDao.saveSettings(AppSettingsEntity())
        }
    }

    private suspend fun getSettingsInternal(): AppSettingsEntity {
        return settingsDao.getSettings() ?: AppSettingsEntity().also { settingsDao.saveSettings(it) }
    }

    private suspend fun createSessionInternal(userId: Long) {
        val old = sessionStore.getToken()
        if (old != null) sessionDao.deleteByToken(old)
        val token = PasswordHasher.generateOpaqueToken()
        sessionDao.insertSession(SessionEntity(token = token, userId = userId))
        sessionStore.saveToken(token)
    }

    private suspend fun requireActiveUser(userId: Long): UserEntity {
        val user = userDao.findById(userId) ?: throw IllegalArgumentException("Account not found.")
        if (user.isSuspended) throw IllegalArgumentException("Your account is suspended.")
        return user
    }

    private suspend fun requireAdmin(adminId: Long): UserEntity {
        val admin = userDao.findById(adminId) ?: throw IllegalArgumentException("Admin account not found.")
        if (!admin.isAdmin || admin.isSuspended) {
            throw IllegalArgumentException("Admin authorization required.")
        }
        return admin
    }

    private suspend fun generateUniqueReferralCode(): String {
        repeat(20) {
            val candidate = PasswordHasher.generateReferralCode()
            if (userDao.findByReferralCode(candidate) == null) return candidate
        }
        return "TAKA" + (System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')
    }

    /**
     * Pays referral commission exactly ONCE when a referred user's verified total earnings
     * reach or exceed settings.referralThresholdPaisa (default ৳70).
     */
    private suspend fun checkAndPayReferralCommissionInternal(
        referredUserId: Long,
        settings: AppSettingsEntity
    ) {
        if (!settings.referralEnabled || settings.referralCommissionPaisa <= 0L) return
        val referred = userDao.findById(referredUserId) ?: return
        val referrerId = referred.referredByUserId ?: return
        if (referred.totalEarningsPaisa < settings.referralThresholdPaisa) return
        if (ledgerDao.findReferralPayoutForReferredUser(referredUserId) != null) return

        val referrer = userDao.findById(referrerId) ?: return
        if (referrer.isSuspended) return

        val commission = settings.referralCommissionPaisa
        val now = System.currentTimeMillis()
        ledgerDao.insertReferralPayout(
            ReferralPayoutEntity(
                referrerUserId = referrer.id,
                referredUserId = referred.id,
                commissionPaisa = commission,
                paidAt = now
            )
        )
        userDao.adjustBalanceAndEarnings(referrer.id, delta = commission, earningsDelta = commission)
        txDao.insert(
            TransactionEntity(
                userId = referrer.id,
                type = TxType.REFERRAL_COMMISSION,
                title = "Referral Bonus Earned",
                detail = "${referred.fullName} reached ${Formatters.formatTaka(settings.referralThresholdPaisa)} earnings",
                amountPaisa = commission,
                status = TxStatus.COMPLETED,
                referenceKey = "REF_$referredUserId",
                createdAt = now
            )
        )
    }
}
