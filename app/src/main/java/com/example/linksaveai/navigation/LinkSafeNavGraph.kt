package com.example.linksaveai.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.linksaveai.ui.components.LinkSafeBottomBar
import com.example.linksaveai.ui.screens.*
import com.example.linksaveai.viewmodel.LinkSafeViewModel

@Composable
fun LinkSafeNavGraph() {
    val navController = rememberNavController()
    val viewModel: LinkSafeViewModel = viewModel()
    val context = LocalContext.current

    val isAuthenticated by viewModel.isAuthenticated.collectAsState()
    val history by viewModel.scanHistory.collectAsState()
    val savedLinks by viewModel.savedLinks.collectAsState()
    val dashboardData by viewModel.dashboardData.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val selectedResult by viewModel.selectedScanResult.collectAsState()
    val currentUrl by viewModel.currentUrl.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Notification Link Interception
    val latestCapturedLink by viewModel.latestDetectedNotificationLink.collectAsState()
    val detectedNotificationLinks by viewModel.detectedNotificationLinks.collectAsState()
    val isNotificationAccessEnabled by viewModel.isNotificationAccessEnabled.collectAsState()

    // Notifications, Tips, Learning, FAQs
    val notifications by viewModel.notifications.collectAsState()
    val securityTips by viewModel.securityTips.collectAsState()
    val learningArticles by viewModel.learningArticles.collectAsState()
    val learningCategories by viewModel.learningCategories.collectAsState()
    val faqs by viewModel.faqs.collectAsState()

    var historyFilter by remember { mutableStateOf("All") }

    val pendingAlertScanResult by viewModel.pendingAlertScanResult.collectAsState()
    LaunchedEffect(pendingAlertScanResult) {
        pendingAlertScanResult?.let { item ->
            val route = when {
                item.status.equals("Safe", ignoreCase = true) -> Screen.SafeResult.route
                item.status.equals("Unable to Verify", ignoreCase = true) -> Screen.UnableToVerifyResult.route
                else -> Screen.SuspiciousResult.route
            }
            navController.navigate(route) {
                popUpTo(Screen.Home.route) { saveState = true }
                launchSingleTop = true
            }
            viewModel.clearPendingAlertScanResult()
        }
    }

    val navigateToBottomTab: (String) -> Unit = { route ->
        val target = when (route) {
            Screen.Home.route -> 0
            Screen.Scanner.route -> 1
            Screen.ScanHistory.route -> 2
            Screen.Alerts.route -> 3
            Screen.Settings.route -> 4
            else -> 0
        }
        viewModel.selectMainTab(target)
        navController.navigate(Screen.Home.route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToWelcome = {
                    val pending = viewModel.pendingAlertScanResult.value
                    if (pending != null) {
                        viewModel.selectScanItem(pending)
                        val target = if (pending.status == "Safe") Screen.SafeResult.route else Screen.SuspiciousResult.route
                        navController.navigate(target) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                        viewModel.clearPendingAlertScanResult()
                    } else {
                        // If already logged in, skip welcome/login and go straight to home
                        val destination = if (isAuthenticated) Screen.Home.route else Screen.Welcome.route
                        navController.navigate(destination) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onGetStarted = { navController.navigate(Screen.HowItWorks.route) },
                onLogin = { navController.navigate(Screen.Login.route) }
            )
        }
        composable(Screen.HowItWorks.route) {
            HowItWorksScreen(
                onNext = { navController.navigate(Screen.Login.route) }
            )
        }
        composable(Screen.Login.route) {
            var loginError by remember { mutableStateOf<String?>(null) }
            LoginScreen(
                isLoading = isLoading,
                errorMessage = loginError ?: errorMessage,
                onClearError = {
                    loginError = null
                    viewModel.clearError()
                },
                onLoginClick = { email, pass, onSuccess, onFailure ->
                    loginError = null
                    viewModel.clearError()
                    viewModel.login(
                        email = email,
                        pass = pass,
                        onSuccess = {
                            loginError = null
                            onSuccess()
                        },
                        onError = { err ->
                            loginError = err
                            onFailure(err)
                        }
                    )
                },
                onNavigateToSignUp = { navController.navigate(Screen.SignUp.route) },
                onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.SignUp.route) {
            var signUpError by remember { mutableStateOf<String?>(null) }
            SignUpScreen(
                isLoading = isLoading,
                errorMessage = signUpError ?: errorMessage,
                onSignUpClick = { name, email, pass, onSuccess, onFailure ->
                    signUpError = null
                    viewModel.clearError()
                    viewModel.register(
                        name = name,
                        email = email,
                        pass = pass,
                        onSuccess = {
                            signUpError = null
                            onSuccess()
                        },
                        onError = { err ->
                            signUpError = err
                            onFailure(err)
                        }
                    )
                },
                onNavigateToLogin = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.SignUp.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                isLoading = isLoading,
                onBack = { navController.popBackStack() },
                onSubmitReset = { email, onSuccess, onError ->
                    viewModel.forgotPassword(
                        email = email,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                }
            )
        }
        composable(Screen.Home.route) {
            MainPagerScreen(
                navController = navController,
                viewModel = viewModel,
                initialPage = 0
            )
        }
        composable(Screen.Scanner.route) {
            LaunchedEffect(Unit) {
                viewModel.selectMainTab(1)
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
        composable(Screen.ScanningProgress.route) {
            ScanningProgressScreen(
                url = currentUrl,
                onScanFinished = {
                    viewModel.scanUrl(currentUrl) { item ->
                        val route = when {
                            item.status.equals("Safe", ignoreCase = true) -> Screen.SafeResult.route
                            item.status.equals("Unable to Verify", ignoreCase = true) -> Screen.UnableToVerifyResult.route
                            else -> Screen.SuspiciousResult.route
                        }
                        navController.navigate(route) {
                            popUpTo(Screen.ScanningProgress.route) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(Screen.SafeResult.route) {
            val item = selectedResult
            if (item != null) {
                SafeResultScreen(
                    linkItem = item,
                    onToggleSave = { viewModel.toggleSaveLink(it) },
                    onViewDetails = { navController.navigate(Screen.ScanDetails.route) },
                    onReportLink = { scanItem ->
                        viewModel.prepareReportForUrl(scanItem.url, scanItem.id)
                        navController.navigate(Screen.ReportLink.route)
                    },
                    onHome = {
                        viewModel.selectMainTab(0)
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            }
        }
        composable(Screen.SuspiciousResult.route) {
            val item = selectedResult
            if (item != null) {
                SuspiciousResultScreen(
                    linkItem = item,
                    onToggleSave = { viewModel.toggleSaveLink(it) },
                    onViewDetails = { navController.navigate(Screen.ScanDetails.route) },
                    onReportLink = { scanItem ->
                        viewModel.prepareReportForUrl(scanItem.url, scanItem.id)
                        navController.navigate(Screen.ReportLink.route)
                    },
                    onHome = {
                        viewModel.selectMainTab(0)
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            }
        }
        composable(Screen.UnableToVerifyResult.route) {
            val item = selectedResult
            if (item != null) {
                UnableToVerifyResultScreen(
                    linkItem = item,
                    onToggleSave = { viewModel.toggleSaveLink(it) },
                    onViewDetails = { navController.navigate(Screen.ScanDetails.route) },
                    onReportLink = { scanItem ->
                        viewModel.prepareReportForUrl(scanItem.url, scanItem.id)
                        navController.navigate(Screen.ReportLink.route)
                    },
                    onHome = {
                        viewModel.selectMainTab(0)
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            }
        }
        composable(Screen.ScanDetails.route) {
            val item = selectedResult
            if (item != null) {
                ScanDetailsScreen(
                    linkItem = item,
                    onReportLink = { scanItem ->
                        viewModel.prepareReportForUrl(scanItem.url, scanItem.id)
                        navController.navigate(Screen.ReportLink.route)
                    },
                    onBack = { navController.popBackStack() }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.popBackStack()
                }
            }
        }
        composable(Screen.ScanHistory.route) {
            LaunchedEffect(Unit) {
                viewModel.selectMainTab(2)
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
        composable(Screen.SpamHistory.route) {
            val spamHistory by viewModel.spamHistory.collectAsState()
            SpamHistoryScreen(
                spamRecords = spamHistory,
                isLoading = isLoading,
                showBackButton = true,
                onBack = { navController.popBackStack() },
                onClearSpamHistory = { viewModel.clearSpamHistory() },
                onItemClick = { record ->
                    viewModel.selectScanItem(record.toLinkItem())
                    navController.navigate(Screen.ScanDetails.route)
                }
            )
        }
        composable(Screen.SavedLinks.route) {
            SavedLinksScreen(
                savedLinks = savedLinks,
                onBack = { navController.popBackStack() },
                onItemClick = { item ->
                    viewModel.selectScanItem(item)
                    navController.navigate(Screen.SavedLinkDetails.route)
                }
            )
        }
        composable(Screen.SecurityTips.route) {
            // Fetch tips from API when screen opens; falls back to cached state
            LaunchedEffect(Unit) { viewModel.fetchSecurityTips() }
            SecurityTipsScreen(
                tips = securityTips,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Alerts.route) {
            LaunchedEffect(Unit) {
                viewModel.selectMainTab(3)
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
        composable(Screen.ThreatRadar.route) {
            val radarStatus by viewModel.radarMonitoringStatus.collectAsState()
            val isAccessGranted by viewModel.isNotificationAccessEnabled.collectAsState()
            val detectedLinks by viewModel.detectedNotificationLinks.collectAsState()
            val securityAlerts by viewModel.securityAlerts.collectAsState()

            ThreatRadarScreen(
                radarStatus = radarStatus,
                isNotificationAccessGranted = isAccessGranted,
                detectedLinks = detectedLinks,
                recentDetections = history,
                securityAlerts = securityAlerts,
                onCheckNotificationAccess = {
                    viewModel.checkNotificationAccess(context)
                },
                onSimulateTest = {
                    viewModel.simulateRadarNotificationDetection(context)
                },
                onItemClick = { item ->
                    viewModel.selectScanItem(item)
                    navController.navigate(Screen.ScanDetails.route)
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            LaunchedEffect(Unit) {
                viewModel.selectMainTab(4)
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
        composable(Screen.HistoryDetails.route) {
            selectedResult?.let { item ->
                HistoryDetailsScreen(
                    linkItem = item,
                    onBack = { navController.popBackStack() },
                    onScanAgain = { url ->
                        viewModel.updateCurrentUrl(url)
                        viewModel.scanUrl(url) { res ->
                            val route = if (res.status == "Safe") Screen.SafeResult.route else Screen.SuspiciousResult.route
                            navController.navigate(route)
                        }
                    }
                )
            }
        }
        composable(Screen.SavedLinkDetails.route) {
            selectedResult?.let { item ->
                SavedLinkDetailsScreen(
                    linkItem = item,
                    onBack = { navController.popBackStack() },
                    onScanAgain = { url ->
                        viewModel.updateCurrentUrl(url)
                        viewModel.scanUrl(url) { res ->
                            val route = if (res.status == "Safe") Screen.SafeResult.route else Screen.SuspiciousResult.route
                            navController.navigate(route)
                        }
                    },
                    onRemoveBookmark = { viewModel.toggleSaveLink(it) }
                )
            }
        }
        composable(Screen.NotificationCenter.route) {
            LaunchedEffect(Unit) { viewModel.fetchNotifications() }
            NotificationCenterScreen(
                notifications = notifications,
                onClearAll = { viewModel.clearNotifications() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.NotificationMonitoringSetup.route) {
            NotificationMonitoringSetupScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.DetectedLinkAlert.route) {
            DetectedLinkAlertScreen(
                onCheckLink = { url ->
                    viewModel.updateCurrentUrl(url)
                    viewModel.scanUrl(url) { item ->
                        val route = if (item.status == "Safe") Screen.SafeResult.route else Screen.SuspiciousResult.route
                        navController.navigate(route)
                    }
                },
                onDismiss = { navController.popBackStack() }
            )
        }
        composable(Screen.ReportLink.route) {
            val prefillUrl by viewModel.prefillReportUrl.collectAsState()
            val prefillScanId by viewModel.prefillReportScanId.collectAsState()
            val myReports by viewModel.myReports.collectAsState()
            val isReportsLoading by viewModel.isReportsLoading.collectAsState()
            ReportLinkScreen(
                initialUrl = prefillUrl,
                scanId = prefillScanId,
                isLoading = isLoading,
                isReportsLoading = isReportsLoading,
                errorMessage = errorMessage,
                myReports = myReports,
                onRefreshReports = { viewModel.fetchMyReports() },
                onBack = {
                    viewModel.clearError()
                    navController.popBackStack()
                },
                onSubmitReport = { url, reason, desc, scanId, onSuccess ->
                    viewModel.submitReport(url, reason, desc, scanId) {
                        onSuccess()
                    }
                }
            )
        }
        composable(Screen.SecurityTipsDetails.route) {
            SecurityTipsDetailsScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.LearningCenter.route) {
            LaunchedEffect(Unit) { viewModel.fetchLearningArticles() }
            LearningCenterScreen(
                articles = learningArticles,
                categories = learningCategories,
                onCategoryFilter = { cat -> viewModel.fetchLearningArticles(cat) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.EditProfile.route) {
            EditProfileScreen(
                currentProfile = userProfile,
                isLoading = isLoading,
                errorMessage = errorMessage,
                onBack = { navController.popBackStack() },
                onSaveProfile = { name, email ->
                    viewModel.updateProfile(name, email) {
                        navController.popBackStack()
                    }
                }
            )
        }
        composable(Screen.PrivacyData.route) {
            val userMonitoringEnabled by viewModel.isUserMonitoringEnabled.collectAsState()
            val lastMonitoringActivity by viewModel.lastMonitoringActivity.collectAsState()
            LaunchedEffect(Unit) { viewModel.checkNotificationAccess(context) }
            PrivacyDataScreen(
                isNotificationAccessGranted = isNotificationAccessEnabled,
                isUserMonitoringEnabled = userMonitoringEnabled,
                latestCapturedLink = latestCapturedLink,
                lastMonitoringActivity = lastMonitoringActivity,
                onToggleMonitoring = { enabled -> viewModel.toggleUserMonitoring(context, enabled) },
                onClearCapturedLinks = { viewModel.clearCapturedLinks() },
                onBack = { navController.popBackStack() },
                onClearHistory = { viewModel.clearHistory() }
            )
        }
        composable(Screen.AboutLinkSafe.route) {
            AboutLinkSafeScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.HelpFaq.route) {
            LaunchedEffect(Unit) { viewModel.fetchFaqs() }
            HelpFaqScreen(
                faqs = faqs,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.ErrorOffline.route) {
            ErrorOfflineScreen(
                onRetry = {
                    viewModel.refreshAll()
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.ScanSummary.route) {
            ScanSummaryScreen(
                history = history,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.WeeklySecurityReport.route) {
            WeeklySecurityReportScreen(
                history = history,
                onBack = { navController.popBackStack() },
                onItemClick = { item ->
                    viewModel.selectScanItem(item)
                    navController.navigate(Screen.HistoryDetails.route)
                }
            )
        }
    }
}
