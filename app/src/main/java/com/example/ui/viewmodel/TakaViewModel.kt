package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdminNotificationEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.LeaderboardEntry
import com.example.data.local.ReferredFriendItem
import com.example.data.local.SessionStore
import com.example.data.local.SubmissionWithDetails
import com.example.data.local.TakaDatabase
import com.example.data.local.TaskEntity
import com.example.data.local.TaskSubmissionEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionWithUser
import com.example.data.local.TxStatus
import com.example.data.local.TxType
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalRequestEntity
import com.example.data.local.WithdrawalWithUser
import com.example.data.repository.RepoResult
import com.example.data.repository.TakaRepository
import com.example.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER,
    ADMIN_SETUP,
    ADMIN_LOGIN
}

enum class MainDestination {
    HOME,
    TASKS,
    WITHDRAW,
    REFER,
    LEADERBOARD,
    PROFILE,
    HISTORY,
    ADMIN
}

data class UserDashboardData(
    val user: UserEntity? = null,
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val todayEarningsPaisa: Long = 0L,
    val totalReferrals: Int = 0,
    val qualifiedReferrals: Int = 0,
    val referralEarningsPaisa: Long = 0L,
    val bonusClaimedToday: Boolean = false,
    val activeTasks: List<TaskEntity> = emptyList(),
    val userSubmissions: Map<Long, TaskSubmissionEntity> = emptyMap(),
    val userWithdrawals: List<WithdrawalRequestEntity> = emptyList(),
    val userTransactions: List<TransactionEntity> = emptyList(),
    val referredFriends: List<ReferredFriendItem> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val activeNotifications: List<AdminNotificationEntity> = emptyList()
)

data class AdminDashboardData(
    val users: List<UserEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val submissions: List<SubmissionWithDetails> = emptyList(),
    val withdrawals: List<WithdrawalWithUser> = emptyList(),
    val transactions: List<TransactionWithUser> = emptyList(),
    val notifications: List<AdminNotificationEntity> = emptyList(),
    val totalDailyBonusClaims: Int = 0,
    val totalReferralPaidPaisa: Long = 0L,
    val pendingSubmissionsCount: Int = 0,
    val pendingWithdrawalsCount: Int = 0,
    val totalPaidOutPaisa: Long = 0L
)

private data class UserExtraData(
    val todayBonusClaimed: Boolean,
    val submissions: List<TaskSubmissionEntity>,
    val withdrawals: List<WithdrawalRequestEntity>,
    val transactions: List<TransactionEntity>,
    val referredUsers: List<UserEntity>,
    val referralPayoutsByReferred: Map<Long, Long>
)

@OptIn(ExperimentalCoroutinesApi::class)
class TakaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TakaDatabase.getInstance(application)
    private val sessionStore = SessionStore(application)
    private val repo = TakaRepository(db, sessionStore)

    private val _isBootstrapping = MutableStateFlow(true)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

    private val _currentUserId = MutableStateFlow<Long?>(null)
    val currentUserId: StateFlow<Long?> = _currentUserId.asStateFlow()

    private val _authMode = MutableStateFlow(AuthMode.LOGIN)
    val authMode: StateFlow<AuthMode> = _authMode.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _currentDestination = MutableStateFlow(MainDestination.HOME)
    val currentDestination: StateFlow<MainDestination> = _currentDestination.asStateFlow()

    private val _backStack = MutableStateFlow<List<MainDestination>>(emptyList())

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingReferralCode = MutableStateFlow<String?>(repo.getPendingReferralCode())
    val pendingReferralCode: StateFlow<String?> = _pendingReferralCode.asStateFlow()

    val hasAnyAdmin: StateFlow<Boolean> = repo.hasAnyAdminFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )

    val settings: StateFlow<AppSettingsEntity> = repo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettingsEntity()
    )

    private val currentUserFlow = _currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repo.observeUser(id)
    }

    private val leaderboardFlow = combine(
        repo.leaderboardUsersFlow,
        repo.allUsersFlow
    ) { topUsers, allUsers ->
        val refCountMap = allUsers
            .mapNotNull { it.referredByUserId }
            .groupingBy { it }
            .eachCount()
        topUsers.map { u ->
            LeaderboardEntry(
                userId = u.id,
                fullName = u.fullName,
                mobileMasked = maskMobile(u.mobileNumber),
                totalEarningsPaisa = u.totalEarningsPaisa,
                referralCount = refCountMap[u.id] ?: 0
            )
        }
    }

    private val userExtrasFlow = _currentUserId.flatMapLatest { id ->
        if (id == null) {
            flowOf(
                UserExtraData(
                    todayBonusClaimed = false,
                    submissions = emptyList(),
                    withdrawals = emptyList(),
                    transactions = emptyList(),
                    referredUsers = emptyList(),
                    referralPayoutsByReferred = emptyMap()
                )
            )
        } else {
            val baseA = combine(
                repo.observeTodayBonusClaim(id).map { it != null },
                repo.observeUserSubmissions(id),
                repo.observeUserWithdrawals(id)
            ) { bonusClaimed, subs, wds -> Triple(bonusClaimed, subs, wds) }

            val baseB = combine(
                repo.observeUserTransactions(id),
                repo.observeReferredUsers(id),
                repo.observeReferralPayoutsForReferrer(id)
            ) { txs, refs, payouts ->
                Triple(txs, refs, payouts.associate { it.referredUserId to it.commissionPaisa })
            }

            combine(baseA, baseB) { a, b ->
                UserExtraData(
                    todayBonusClaimed = a.first,
                    submissions = a.second,
                    withdrawals = a.third,
                    transactions = b.first,
                    referredUsers = b.second,
                    referralPayoutsByReferred = b.third
                )
            }
        }
    }

    val dashboardData: StateFlow<UserDashboardData> = combine(
        currentUserFlow,
        repo.settingsFlow,
        repo.activeTasksFlow,
        userExtrasFlow,
        leaderboardFlow
    ) { user, cfg, tasks, extras, board ->
        // Automatically kick out suspended users
        if (user != null && user.isSuspended) {
            viewModelScope.launch {
                repo.logout()
                _currentUserId.value = null
                _authError.value = "Your account has been suspended by Admin."
                _authMode.value = AuthMode.LOGIN
            }
        }
        val todayEarned = extras.transactions
            .filter {
                it.amountPaisa > 0L &&
                    it.type != TxType.WITHDRAW_REFUND &&
                    (it.status == TxStatus.COMPLETED || it.status == TxStatus.APPROVED) &&
                    Formatters.isSameDay(it.createdAt)
            }
            .sumOf { it.amountPaisa }

        val refItems = extras.referredUsers.map { friend ->
            val paidAmount = extras.referralPayoutsByReferred[friend.id]
            ReferredFriendItem(
                userId = friend.id,
                fullName = friend.fullName,
                mobileMasked = maskMobile(friend.mobileNumber),
                totalEarningsPaisa = friend.totalEarningsPaisa,
                commissionPaid = paidAmount != null,
                commissionPaisa = paidAmount ?: cfg.referralCommissionPaisa,
                joinedAt = friend.createdAt
            )
        }

        UserDashboardData(
            user = user,
            settings = cfg,
            todayEarningsPaisa = todayEarned,
            totalReferrals = refItems.size,
            qualifiedReferrals = refItems.count { it.commissionPaid },
            referralEarningsPaisa = extras.referralPayoutsByReferred.values.sum(),
            bonusClaimedToday = extras.todayBonusClaimed,
            activeTasks = tasks,
            userSubmissions = extras.submissions.associateBy { it.taskId },
            userWithdrawals = extras.withdrawals,
            userTransactions = extras.transactions,
            referredFriends = refItems,
            leaderboard = board
        )
    }.combine(repo.activeNotificationsFlow) { dashboard, activeNotices ->
        dashboard.copy(activeNotifications = activeNotices)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserDashboardData())

    val adminData: StateFlow<AdminDashboardData> = combine(
        currentUserFlow,
        repo.allUsersFlow,
        repo.allTasksFlow,
        repo.allSubmissionsFlow,
        repo.allWithdrawalsFlow
    ) { user, users, tasks, subs, wds ->
        if (user?.isAdmin != true) {
            AdminDashboardData()
        } else {
            val userMap = users.associateBy { it.id }
            val taskMap = tasks.associateBy { it.id }
            val subDetails = subs.map { s ->
                val u = userMap[s.userId]
                SubmissionWithDetails(
                    submission = s,
                    taskTitle = taskMap[s.taskId]?.title ?: "Deleted Task",
                    userName = u?.fullName ?: "User #${s.userId}",
                    userMobile = u?.mobileNumber ?: ""
                )
            }
            val wdDetails = wds.map { w ->
                val u = userMap[w.userId]
                WithdrawalWithUser(
                    request = w,
                    userName = u?.fullName ?: "User #${w.userId}",
                    userMobile = u?.mobileNumber ?: ""
                )
            }
            AdminDashboardData(
                users = users,
                tasks = tasks,
                submissions = subDetails,
                withdrawals = wdDetails,
                pendingSubmissionsCount = subs.count { it.status == "PENDING" },
                pendingWithdrawalsCount = wds.count { it.status == "PENDING" },
                totalPaidOutPaisa = wds.filter { it.status == "APPROVED" }.sumOf { it.amountPaisa }
            )
        }
    }.combine(
        combine(
            currentUserFlow,
            repo.allTransactionsFlow,
            repo.allUsersFlow,
            repo.totalDailyBonusClaimsFlow,
            repo.allReferralPayoutsFlow
        ) { user, txs, users, bonusCount, payouts ->
            if (user?.isAdmin != true) {
                Triple(emptyList(), 0, 0L)
            } else {
                val userMap = users.associateBy { it.id }
                Triple(
                    txs.map { tx ->
                        val u = userMap[tx.userId]
                        TransactionWithUser(
                            transaction = tx,
                            userName = u?.fullName ?: "User #${tx.userId}",
                            userMobile = u?.mobileNumber ?: ""
                        )
                    },
                    bonusCount,
                    payouts.sumOf { it.commissionPaisa }
                )
            }
        }
    ) { base, extra ->
        base.copy(
            transactions = extra.first,
            totalDailyBonusClaims = extra.second,
            totalReferralPaidPaisa = extra.third
        )
    }.combine(
        combine(currentUserFlow, repo.allNotificationsFlow) { user, notices ->
            if (user?.isAdmin == true) notices else emptyList()
        }
    ) { adminDash, notices ->
        adminDash.copy(notifications = notices)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminDashboardData())

    init {
        viewModelScope.launch {
            val restored = repo.restoreSessionUser()
            if (restored != null) {
                _currentUserId.value = restored.id
                _currentDestination.value = if (restored.isAdmin) MainDestination.ADMIN else MainDestination.HOME
            } else if (_pendingReferralCode.value != null) {
                // Keep new users redirected to Registration when a referral code was captured before restart.
                _authMode.value = AuthMode.REGISTER
            }
            _isBootstrapping.value = false
        }
    }

    fun handleIncomingDeepLink(rawUrl: String?) {
        val code = Formatters.extractReferralCodeFromUrl(rawUrl) ?: return
        repo.savePendingReferralCode(code)
        _pendingReferralCode.value = code
        if (_currentUserId.value == null) {
            _authError.value = null
            _authMode.value = AuthMode.REGISTER
            _snackbarMessage.value = "Referral code $code applied! Complete registration to link your invite."
        } else {
            _snackbarMessage.value = "Referral link detected ($code). You are already signed in to an account."
        }
    }

    fun setAuthMode(mode: AuthMode) {
        _authError.value = null
        _authMode.value = mode
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun navigateTo(destination: MainDestination) {
        val current = _currentDestination.value
        if (current == destination) return
        val primaryTabs = setOf(
            MainDestination.HOME,
            MainDestination.TASKS,
            MainDestination.WITHDRAW,
            MainDestination.REFER,
            MainDestination.PROFILE
        )
        if (destination in primaryTabs) {
            _backStack.value = emptyList()
        } else {
            _backStack.value = _backStack.value + current
        }
        _currentDestination.value = destination
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        return if (stack.isNotEmpty()) {
            _currentDestination.value = stack.last()
            _backStack.value = stack.dropLast(1)
            true
        } else if (_currentDestination.value != MainDestination.HOME && dashboardData.value.user?.isAdmin != true) {
            _currentDestination.value = MainDestination.HOME
            true
        } else {
            false
        }
    }

    // ---- Auth Actions ----

    fun register(
        fullName: String,
        mobile: String,
        password: String,
        confirmPassword: String,
        referralCode: String
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repo.registerUser(fullName, mobile, password, confirmPassword, referralCode)) {
                is RepoResult.Success -> {
                    _pendingReferralCode.value = null
                    _currentUserId.value = res.data.id
                    _backStack.value = emptyList()
                    _currentDestination.value = MainDestination.HOME
                    _snackbarMessage.value = "Welcome to TAKA Earnings, ${res.data.fullName}!"
                }
                is RepoResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun login(mobile: String, password: String, requireAdmin: Boolean = false) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repo.loginUser(mobile, password, requireAdmin)) {
                is RepoResult.Success -> {
                    _currentUserId.value = res.data.id
                    _backStack.value = emptyList()
                    _currentDestination.value = if (res.data.isAdmin) MainDestination.ADMIN else MainDestination.HOME
                    _snackbarMessage.value = if (res.data.isAdmin) "Admin panel unlocked." else "Welcome back, ${res.data.fullName}!"
                }
                is RepoResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun claimFirstAdmin(
        fullName: String,
        email: String,
        mobile: String,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repo.claimFirstAdmin(fullName, email, mobile, password, confirmPassword)) {
                is RepoResult.Success -> {
                    _currentUserId.value = res.data.id
                    _backStack.value = emptyList()
                    _currentDestination.value = MainDestination.ADMIN
                    _snackbarMessage.value = "Admin panel activated for ${res.data.email ?: res.data.mobileNumber}."
                }
                is RepoResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _currentUserId.value = null
            _backStack.value = emptyList()
            _currentDestination.value = MainDestination.HOME
            _authMode.value = AuthMode.LOGIN
            _authError.value = null
            _snackbarMessage.value = "Signed out successfully."
        }
    }

    // ---- User Actions ----

    fun claimDailyBonus() {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.claimDailyBonus(uid)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = "Daily bonus claimed: +${Formatters.formatTaka(res.data)}!"
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun submitTaskProof(taskId: Long, proofText: String, onSuccess: () -> Unit) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.submitTaskProof(uid, taskId, proofText)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = "Proof submitted! Reward will be added after admin approval."
                    onSuccess()
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun requestWithdrawal(method: String, targetNumber: String, amountInput: String, onSuccess: () -> Unit) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.requestWithdrawal(uid, method, targetNumber, amountInput)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = "Withdrawal request submitted! Awaiting admin approval."
                    onSuccess()
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    // ---- Admin Actions ----

    fun saveTask(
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
    ) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (
                val res = repo.saveTask(
                    adminId = adminId,
                    taskId = taskId,
                    title = title,
                    description = description,
                    instructions = instructions,
                    category = category,
                    rewardInput = rewardInput,
                    proofPrompt = proofPrompt,
                    isActive = isActive,
                    taskUrlRaw = taskUrl
                )
            ) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (taskId == null) "Task created!" else "Task updated!"
                    onSuccess()
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun deleteTask(taskId: Long) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.deleteTask(adminId, taskId)) {
                is RepoResult.Success -> _snackbarMessage.value = "Task deleted."
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun toggleTaskActive(taskId: Long, active: Boolean) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.toggleTaskActive(adminId, taskId, active)) {
                is RepoResult.Success -> _snackbarMessage.value = if (active) "Task activated." else "Task paused."
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun reviewSubmission(submissionId: Long, approve: Boolean, note: String) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.reviewSubmission(adminId, submissionId, approve, note)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (approve) "Task approved & reward credited!" else "Submission rejected."
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun reviewWithdrawal(requestId: Long, approve: Boolean, note: String) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.reviewWithdrawal(adminId, requestId, approve, note)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (approve) "Withdrawal approved." else "Withdrawal rejected & balance refunded."
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun adjustUserBalance(targetUserId: Long, amountInput: String, isCredit: Boolean, reason: String, onSuccess: () -> Unit) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.adjustUserBalance(adminId, targetUserId, amountInput, isCredit, reason)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (isCredit) "Balance credited." else "Balance deducted."
                    onSuccess()
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun setUserSuspended(targetUserId: Long, suspend: Boolean) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.setUserSuspended(adminId, targetUserId, suspend)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (suspend) "Account suspended." else "Account restored."
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun updateSettings(
        referralCommission: String,
        referralThreshold: String,
        referralEnabled: Boolean,
        dailyBonus: String,
        dailyBonusEnabled: Boolean,
        minRecharge: String,
        minNagad: String
    ) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (
                val res = repo.updateSettings(
                    adminId = adminId,
                    referralCommissionInput = referralCommission,
                    referralThresholdInput = referralThreshold,
                    referralEnabled = referralEnabled,
                    dailyBonusInput = dailyBonus,
                    dailyBonusEnabled = dailyBonusEnabled,
                    minRechargeInput = minRecharge,
                    minNagadInput = minNagad
                )
            ) {
                is RepoResult.Success -> _snackbarMessage.value = "App settings updated!"
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun publishNotification(message: String, isActive: Boolean, onSuccess: () -> Unit) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.publishNotification(adminId, message, isActive)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (isActive) "Notification published live!" else "Notification saved as OFF."
                    onSuccess()
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun updateNotification(id: Long, message: String, isActive: Boolean, onSuccess: () -> Unit) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.updateNotification(adminId, id, message, isActive)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = "Notification updated!"
                    onSuccess()
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun toggleNotificationActive(id: Long, isActive: Boolean) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.toggleNotificationActive(adminId, id, isActive)) {
                is RepoResult.Success -> {
                    _snackbarMessage.value = if (isActive) "Announcement switched ON." else "Announcement switched OFF."
                }
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    fun deleteNotification(id: Long) {
        val adminId = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repo.deleteNotification(adminId, id)) {
                is RepoResult.Success -> _snackbarMessage.value = "Notification deleted."
                is RepoResult.Error -> _snackbarMessage.value = res.message
            }
        }
    }

    private fun maskMobile(mobile: String): String {
        if (mobile.length < 6) return mobile
        return mobile.take(3) + "****" + mobile.takeLast(3)
    }
}
