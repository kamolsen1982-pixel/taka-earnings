package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WithdrawScreen
import com.example.ui.theme.TakaEarningsTheme
import com.example.ui.viewmodel.MainDestination
import com.example.ui.viewmodel.TakaViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private data class NavTabItem(
    val destination: MainDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    NavTabItem(MainDestination.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(MainDestination.TASKS, "Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_tasks"),
    NavTabItem(MainDestination.WITHDRAW, "Withdraw", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_withdraw"),
    NavTabItem(MainDestination.REFER, "Refer", Icons.Rounded.GroupAdd, Icons.Outlined.GroupAdd, "nav_refer"),
    NavTabItem(MainDestination.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    private val incomingDeepLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureDeepLink(intent)
        setContent {
            TakaEarningsTheme {
                val deepLink by incomingDeepLink.asStateFlow().collectAsStateWithLifecycle()
                TakaEarningsApp(
                    incomingDeepLink = deepLink,
                    onDeepLinkConsumed = { incomingDeepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureDeepLink(intent)
    }

    private fun captureDeepLink(intent: Intent?) {
        val dataUrl = intent?.dataString
        if (!dataUrl.isNullOrBlank()) {
            incomingDeepLink.value = dataUrl
        }
    }
}

@Composable
private fun TakaEarningsApp(
    incomingDeepLink: String?,
    onDeepLinkConsumed: () -> Unit,
    viewModel: TakaViewModel = viewModel()
) {
    val isBootstrapping by viewModel.isBootstrapping.collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val authMode by viewModel.authMode.collectAsStateWithLifecycle()
    val authBusy by viewModel.authBusy.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val hasAnyAdmin by viewModel.hasAnyAdmin.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboardData.collectAsStateWithLifecycle()
    val adminData by viewModel.adminData.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingReferralCode by viewModel.pendingReferralCode.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(incomingDeepLink) {
        val url = incomingDeepLink ?: return@LaunchedEffect
        viewModel.handleIncomingDeepLink(url)
        onDeepLinkConsumed()
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            if (isBootstrapping) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (currentUserId == null || dashboard.user == null) {
                AuthScreen(
                    mode = authMode,
                    hasAnyAdmin = hasAnyAdmin,
                    busy = authBusy,
                    errorMessage = authError,
                    pendingReferralCode = pendingReferralCode,
                    onModeChange = viewModel::setAuthMode,
                    onLogin = viewModel::login,
                    onRegister = viewModel::register,
                    onClaimFirstAdmin = viewModel::claimFirstAdmin
                )
            } else if (destination == MainDestination.ADMIN && dashboard.user?.isAdmin == true) {
                AdminScreen(
                    adminName = dashboard.user?.fullName ?: "Admin",
                    adminEmail = dashboard.user?.email ?: com.example.data.local.AdminConfig.AUTHORIZED_ADMIN_EMAIL,
                    data = adminData,
                    settings = settings,
                    onSaveTask = viewModel::saveTask,
                    onDeleteTask = viewModel::deleteTask,
                    onToggleTaskActive = viewModel::toggleTaskActive,
                    onReviewSubmission = viewModel::reviewSubmission,
                    onReviewWithdrawal = viewModel::reviewWithdrawal,
                    onAdjustBalance = viewModel::adjustUserBalance,
                    onSetSuspended = viewModel::setUserSuspended,
                    onUpdateSettings = viewModel::updateSettings,
                    onPublishNotification = viewModel::publishNotification,
                    onUpdateNotification = viewModel::updateNotification,
                    onToggleNotificationActive = viewModel::toggleNotificationActive,
                    onDeleteNotification = viewModel::deleteNotification,
                    onLogout = viewModel::logout
                )
            } else {
                val showChrome = destination in primaryTabs.map { it.destination }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp && showChrome
                    if (useRail) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                primaryTabs.forEach { tab ->
                                    val selected = destination == tab.destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(tab.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                MainContentHost(destination, dashboard, viewModel)
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                if (showChrome) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 3.dp
                                    ) {
                                        primaryTabs.forEach { tab ->
                                            val selected = destination == tab.destination
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.navigateTo(tab.destination) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                                ),
                                                modifier = Modifier.testTag(tab.testTag)
                                            )
                                        }
                                    }
                                }
                            }
                        ) { contentPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(contentPadding)
                            ) {
                                MainContentHost(destination, dashboard, viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainContentHost(
    destination: MainDestination,
    dashboard: com.example.ui.viewmodel.UserDashboardData,
    viewModel: TakaViewModel
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "main_destination_transition"
    ) { dest ->
        when (dest) {
            MainDestination.HOME -> HomeScreen(
                data = dashboard,
                onClaimDailyBonus = viewModel::claimDailyBonus,
                onNavigate = viewModel::navigateTo
            )
            MainDestination.TASKS -> TasksScreen(
                tasks = dashboard.activeTasks,
                submissionsByTask = dashboard.userSubmissions,
                onSubmitProof = viewModel::submitTaskProof,
                onMessage = viewModel::postMessage
            )
            MainDestination.WITHDRAW -> WithdrawScreen(
                data = dashboard,
                onSubmitWithdrawal = viewModel::requestWithdrawal
            )
            MainDestination.REFER -> ReferScreen(
                data = dashboard,
                onMessage = viewModel::postMessage
            )
            MainDestination.LEADERBOARD -> LeaderboardScreen(
                entries = dashboard.leaderboard,
                currentUserId = dashboard.user?.id,
                onBack = { viewModel.navigateBack() }
            )
            MainDestination.HISTORY -> HistoryScreen(
                transactions = dashboard.userTransactions,
                onBack = { viewModel.navigateBack() }
            )
            MainDestination.PROFILE -> ProfileScreen(
                data = dashboard,
                onNavigate = viewModel::navigateTo,
                onMessage = viewModel::postMessage,
                onLogout = viewModel::logout
            )
            MainDestination.ADMIN -> Unit
        }
    }
}
