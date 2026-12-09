package com.example.linksaveai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.example.linksaveai.navigation.Screen
import com.example.linksaveai.ui.components.LinkSafeBottomBar
import com.example.linksaveai.viewmodel.LinkSafeViewModel
import kotlinx.coroutines.launch

@Composable
fun MainPagerScreen(
    navController: NavController,
    viewModel: LinkSafeViewModel,
    initialPage: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, 4)) { 5 }

    // Re-check notification permissions when user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.checkNotificationAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Programmatic tab navigation requested by ViewModel (e.g. from results or notifications)
    val targetMainTab by viewModel.targetMainTab.collectAsState()
    LaunchedEffect(targetMainTab) {
        targetMainTab?.let { target ->
            if (target in 0..4 && pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
            viewModel.clearTargetMainTab()
        }
    }

    // Refresh data corresponding to active tab
    LaunchedEffect(pagerState.currentPage) {
        when (pagerState.currentPage) {
            0 -> {
                viewModel.fetchDashboard()
                viewModel.fetchScanHistory()
                viewModel.checkNotificationAccess(context)
            }
            1 -> {
                // Scanner active
            }
            2 -> {
                viewModel.fetchScanHistory()
            }
            3 -> {
                viewModel.fetchSecurityAlerts()
            }
            4 -> {
                viewModel.fetchProfile()
                viewModel.fetchSettings()
                viewModel.checkNotificationAccess(context)
            }
        }
    }

    // Back button behavior: if on a secondary tab, smoothly scroll back to Home tab (page 0)
    BackHandler(enabled = pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    // ViewModel State bindings
    val history by viewModel.scanHistory.collectAsState()
    val dashboardData by viewModel.dashboardData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentUrl by viewModel.currentUrl.collectAsState()
    val currentScanSource by viewModel.currentScanSource.collectAsState()
    var activityFilter by remember { mutableStateOf("All") }

    val userProfile by viewModel.userProfile.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val selectedResult by viewModel.selectedScanResult.collectAsState()

    val securityAlerts by viewModel.securityAlerts.collectAsState()
    val unreadAlertsCount by viewModel.unreadAlertsCount.collectAsState()
    val radarMonitoringStatus by viewModel.radarMonitoringStatus.collectAsState()
    val myReports by viewModel.myReports.collectAsState()
    val scannerInitialMode by viewModel.scannerInitialMode.collectAsState()
    val messageScanResult by viewModel.messageScanResult.collectAsState()
    val isMessageScanning by viewModel.isMessageScanning.collectAsState()
    val messageScanError by viewModel.messageScanError.collectAsState()

    // Notification Link Interception
    val latestCapturedLink by viewModel.latestDetectedNotificationLink.collectAsState()
    val detectedNotificationLinks by viewModel.detectedNotificationLinks.collectAsState()
    val isNotificationAccessEnabled by viewModel.isNotificationAccessEnabled.collectAsState()
    val isUserMonitoringEnabled by viewModel.isUserMonitoringEnabled.collectAsState()
    val lastMonitoringActivity by viewModel.lastMonitoringActivity.collectAsState()
    val pendingIncomingCount by viewModel.pendingIncomingCount.collectAsState()

    // Real-time continuous float for 1:1 fluid tracking with dragging / swiping
    val continuousPosition = (pagerState.currentPage.toFloat() + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, 4f)

    val currentRoute = when (pagerState.currentPage) {
        0 -> Screen.Home.route
        1 -> Screen.Scanner.route
        2 -> Screen.ScanHistory.route
        3 -> Screen.Alerts.route
        4 -> Screen.Settings.route
        else -> Screen.Home.route
    }

    Scaffold(
        bottomBar = {
            LinkSafeBottomBar(
                currentRoute = currentRoute,
                continuousPosition = continuousPosition,
                unreadAlertsCount = unreadAlertsCount,
                onTabSelected = { targetPage ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(targetPage)
                    }
                },
                onNavigate = { route ->
                    val page = when (route) {
                        Screen.Home.route -> 0
                        Screen.Scanner.route -> 1
                        Screen.ScanHistory.route -> 2
                        Screen.Alerts.route -> 3
                        Screen.Settings.route -> 4
                        else -> 0
                    }
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(page)
                    }
                }
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 0
            ) { page ->
                when (page) {
                    0 -> {
                        HomeScreen(
                            history = history,
                            dashboardData = dashboardData,
                            latestCapturedLink = latestCapturedLink,
                            securityAlerts = securityAlerts,
                            isLoading = isLoading,
                            onNavigateToAlerts = {
                                coroutineScope.launch { pagerState.animateScrollToPage(3) }
                            },
                            onReviewThreat = { threat ->
                                viewModel.selectScanItem(threat)
                                navController.navigate(Screen.SuspiciousResult.route)
                            },
                            onScanUrlClicked = { url ->
                                viewModel.updateCurrentUrl(url, "Manual")
                                navController.navigate(Screen.ScanningProgress.route)
                            },
                            onNavigateToScanner = {
                                viewModel.setScannerMode("url")
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            onNavigateToHistory = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            },
                            onNavigateToSaved = {
                                navController.navigate(Screen.SavedLinks.route)
                            },
                            onNavigateToTips = { navController.navigate(Screen.SecurityTips.route) },
                            onNavigateToSettings = {
                                coroutineScope.launch { pagerState.animateScrollToPage(4) }
                            },
                            onNavigateToThreatRadar = {
                                navController.navigate(Screen.ThreatRadar.route)
                            },
                            onNavigateToWeeklyReport = {
                                navController.navigate(Screen.WeeklySecurityReport.route)
                            },
                            radarMonitoringStatus = radarMonitoringStatus,
                            lastMonitoringActivity = lastMonitoringActivity,
                            myReports = myReports,
                            onNavigateToMessageScanner = {
                                viewModel.setScannerMode("message")
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            onNavigateToIncomingLinks = {
                                navController.navigate(Screen.IncomingLinks.route)
                            },
                            pendingIncomingCount = pendingIncomingCount,
                            onNavigateToReports = {
                                viewModel.clearReportPrefill()
                                navController.navigate(Screen.ReportLink.route)
                            },
                            onNavigateToPrivacy = {
                                navController.navigate(Screen.PrivacyData.route)
                            },
                            onAnalyseCapturedLink = { url ->
                                viewModel.analyseCapturedLink(url) { item ->
                                    val route = when {
                                        item.status.equals("Safe", ignoreCase = true) -> Screen.SafeResult.route
                                        item.status.equals("Unable to Verify", ignoreCase = true) -> Screen.UnableToVerifyResult.route
                                        else -> Screen.SuspiciousResult.route
                                    }
                                    navController.navigate(route)
                                }
                            },
                            onOpenScannerWithUrl = { url ->
                                viewModel.updateCurrentUrl(url)
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            onDismissCapturedLink = {
                                viewModel.dismissLatestDetectedLink()
                            },
                            onItemClick = { item ->
                                viewModel.selectScanItem(item)
                                navController.navigate(Screen.HistoryDetails.route)
                            }
                        )
                    }
                    1 -> {
                        UrlScannerScreen(
                            initialUrl = currentUrl,
                            scanSource = currentScanSource,
                            initialMode = scannerInitialMode,
                            onModeConsumed = { /* preserved while user stays on Scan tab */ },
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            onStartScan = { url ->
                                val sourceForScan = if (url.trim() == currentUrl.trim() && currentScanSource != "Manual") currentScanSource else "Manual"
                                viewModel.updateCurrentUrl(url, sourceForScan)
                                navController.navigate(Screen.ScanningProgress.route)
                            },
                            onStartScanWithSource = { url, source ->
                                val resolvedSource = source.ifBlank { "Manual" }
                                viewModel.updateCurrentUrl(url, resolvedSource)
                                navController.navigate(Screen.ScanningProgress.route)
                            },
                            recentScans = history,
                            messageScanResult = messageScanResult,
                            isMessageScanning = isMessageScanning,
                            messageScanError = messageScanError,
                            onScanMessage = { msg -> viewModel.scanMessage(msg) },
                            onClearMessageScan = { viewModel.clearMessageScan() },
                            onInspectUrlResult = { item ->
                                viewModel.selectScanItem(item)
                                val route = when {
                                    item.isSafe -> Screen.SafeResult.route
                                    item.isUnableToVerify -> Screen.UnableToVerifyResult.route
                                    else -> Screen.SuspiciousResult.route
                                }
                                navController.navigate(route)
                            },
                            onReportUrl = { item ->
                                viewModel.prepareReportForUrl(item.url, item.id)
                                navController.navigate(Screen.ReportLink.route)
                            }
                        )
                    }
                    2 -> {
                        ScanHistoryScreen(
                            history = history,
                            selectedFilter = activityFilter,
                            onFilterChange = {
                                activityFilter = it
                                viewModel.fetchScanHistory(it)
                            },
                            isLoading = isLoading,
                            showBackButton = true,
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            onClearHistory = { viewModel.clearHistory() },
                            onItemClick = { item ->
                                viewModel.selectScanItem(item)
                                navController.navigate(Screen.HistoryDetails.route)
                            }
                        )
                    }
                    3 -> {
                        SecurityAlertsScreen(
                            alerts = securityAlerts,
                            unreadCount = unreadAlertsCount,
                            isUserMonitoringEnabled = isUserMonitoringEnabled,
                            lastMonitoringActivity = lastMonitoringActivity,
                            showBackButton = true,
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            onAlertClick = { alert ->
                                viewModel.selectScanItem(alert.toLinkItem())
                                navController.navigate(Screen.ScanDetails.route)
                            },
                            onMarkAsRead = { alertId ->
                                viewModel.markAlertAsRead(alertId)
                            },
                            onMarkAllAsRead = {
                                viewModel.markAllAlertsAsRead()
                            },
                            onClearAllAlerts = {
                                viewModel.clearAllSecurityAlerts()
                            },
                            onNavigateToNotificationSetup = {
                                navController.navigate(Screen.NotificationMonitoringSetup.route)
                            },
                            onNavigateToPrivacy = {
                                navController.navigate(Screen.PrivacyData.route)
                            }
                        )
                    }
                    4 -> {
                        SettingsScreen(
                            profile = userProfile,
                            settings = userSettings,
                            currentThemeMode = themeMode,
                            isNotificationAccessGranted = isNotificationAccessEnabled,
                            isUserMonitoringEnabled = isUserMonitoringEnabled,
                            lastMonitoringActivity = lastMonitoringActivity,
                            detectedNotificationLinks = detectedNotificationLinks,
                            myReportsCount = myReports.size,
                            onUpdateSettings = { notif, auto, dark ->
                                viewModel.updateSettings(notif, auto, dark)
                            },
                            onToggleCyberDark = { isDark ->
                                viewModel.setCyberDarkTheme(isDark)
                            },
                            onThemeModeSelected = { mode ->
                                viewModel.setThemeMode(mode)
                            },
                            onToggleUserMonitoring = { enabled ->
                                viewModel.toggleUserMonitoring(context, enabled)
                            },
                            onClearHistory = { viewModel.clearHistory() },
                            onNavigateToEditProfile = { navController.navigate(Screen.EditProfile.route) },
                            onNavigateToNotificationSetup = { navController.navigate(Screen.NotificationMonitoringSetup.route) },
                            onClearCapturedLinks = { viewModel.clearCapturedLinks() },
                            onAnalyseCapturedLink = { url ->
                                viewModel.analyseCapturedLink(url) { item ->
                                    val route = when {
                                        item.status.equals("Safe", ignoreCase = true) -> Screen.SafeResult.route
                                        item.status.equals("Unable to Verify", ignoreCase = true) -> Screen.UnableToVerifyResult.route
                                        else -> Screen.SuspiciousResult.route
                                    }
                                    navController.navigate(route)
                                }
                            },
                            onNavigateToReports = {
                                viewModel.clearReportPrefill()
                                navController.navigate(Screen.ReportLink.route)
                            },
                            onNavigateToFaq = { navController.navigate(Screen.HelpFaq.route) },
                            onNavigateToPrivacy = { navController.navigate(Screen.PrivacyData.route) },
                            onNavigateToAbout = { navController.navigate(Screen.AboutLinkSafe.route) },
                            onNavigateToHistory = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            },
                            onHistoryItemClick = { item ->
                                viewModel.selectScanItem(item)
                                navController.navigate(Screen.HistoryDetails.route)
                            },
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            onLogout = {
                                viewModel.logout()
                                navController.navigate(Screen.Login.route) {
                                    popUpTo(Screen.Home.route) { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
