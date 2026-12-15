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
import com.example.linksaveai.data.SessionManager
import com.example.linksaveai.ui.components.LinkSafeBottomBar
import com.example.linksaveai.ui.screens.*
import com.example.linksaveai.viewmodel.LinkSafeViewModel

@Composable
fun LinkSafeNavGraph() {
    val navController = rememberNavController()
    val viewModel: LinkSafeViewModel = viewModel()
    val context = LocalContext.current

    // Trigger asynchronous Keystore & local storage initialization off the main thread once
    LaunchedEffect(Unit) {
        viewModel.initializeAppState(context)
    }

    val isAuthenticated by viewModel.isAuthenticated.collectAsState()
    val isSessionReady by viewModel.isSessionReady.collectAsState()
    val isAuthLoading by viewModel.isAuthLoading.collectAsState()
    val selectedResult by viewModel.selectedScanResult.collectAsState()
    val currentUrl by viewModel.currentUrl.collectAsState()
    val currentScanSource by viewModel.currentScanSource.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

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

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                isReady = isSessionReady,
                onNavigateToWelcome = {
                    val pending = viewModel.pendingAlertScanResult.value
                    if (pending != null) {
                        viewModel.selectScanItem(pending)
                        val target = when {
                            pending.isSafe -> Screen.SafeResult.route
                            pending.isUnableToVerify -> Screen.UnableToVerifyResult.route
                            else -> Screen.SuspiciousResult.route
                        }
                        navController.navigate(target) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                        viewModel.clearPendingAlertScanResult()
                    } else {
                        val destination = if (isAuthenticated || SessionManager.isLoggedIn()) {
                            Screen.Home.route
                        } else {
                            Screen.Welcome.route
                        }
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
            val rememberedEmail = remember(isSessionReady) { SessionManager.getRememberedEmail().orEmpty() }
            val rememberedFlag = remember(isSessionReady) { SessionManager.isRememberMeEnabled() }
            LoginScreen(
                initialEmail = rememberedEmail,
                initialRememberMe = rememberedFlag,
                isLoading = isAuthLoading,
                errorMessage = loginError,
                onClearError = {
                    loginError = null
                    viewModel.clearError()
                },
                onLoginClick = { email, pass, rememberMe, onSuccess, onFailure ->
                    loginError = null
                    viewModel.clearError()
                    viewModel.login(
                        email = email,
                        pass = pass,
                        rememberMe = rememberMe,
                        onSuccess = { userName ->
                            loginError = null
                            onSuccess(userName)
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
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Screen.SignUp.route) {
            var signUpError by remember { mutableStateOf<String?>(null) }
            SignUpScreen(
                isLoading = isAuthLoading,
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
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                isLoading = isAuthLoading,
                onBack = { navController.popBackStack() },
                onNavigateToOtpVerification = { emailArg, cooldownArg, infoArg ->
                    navController.currentBackStackEntry?.savedStateHandle?.apply {
                        set("otp_email", emailArg)
                        set("otp_cooldown", cooldownArg)
                        set("otp_info", infoArg)
                    }
                    navController.navigate(Screen.OtpVerification.route)
                },
                onSubmitReset = { email, onSuccess, onError ->
                    viewModel.forgotPassword(
                        email = email,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                }
            )
        }
        composable(Screen.OtpVerification.route) {
            val prevHandle = navController.previousBackStackEntry?.savedStateHandle
            val otpEmail = prevHandle?.get<String>("otp_email") ?: ""
            val otpCooldown = prevHandle?.get<Int>("otp_cooldown") ?: 60
            val otpInfo = prevHandle?.get<String>("otp_info")
            OTPVerificationScreen(
                email = otpEmail,
                initialCooldownSeconds = otpCooldown,
                infoMessage = otpInfo,
                isLoading = isAuthLoading,
                onBack = { navController.popBackStack() },
                onVerifyOtp = { emailArg, otpCode, onSuccess, onError ->
                    viewModel.verifyOtp(
                        email = emailArg,
                        otp = otpCode,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                },
                onResendOtp = { emailArg, onSuccess, onError ->
                    viewModel.forgotPassword(
                        email = emailArg,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                },
                onOtpVerified = { verifiedEmail, grant ->
                    navController.currentBackStackEntry?.savedStateHandle?.apply {
                        set("reset_email", verifiedEmail)
                        set("reset_grant", grant)
                    }
                    navController.navigate(Screen.ResetPassword.route)
                }
            )
        }
        composable(Screen.ResetPassword.route) {
            val prevHandle = navController.previousBackStackEntry?.savedStateHandle
            val resetEmail = prevHandle?.get<String>("reset_email") ?: ""
            val resetGrant = prevHandle?.get<String>("reset_grant") ?: ""
            ResetPasswordScreen(
                email = resetEmail,
                resetGrant = resetGrant,
                isLoading = isAuthLoading,
                onBack = { navController.popBackStack() },
                onSubmitNewPassword = { emailArg, grantArg, newPassword, onSuccess, onError ->
                    viewModel.resetPassword(
                        email = emailArg,
                        resetGrant = grantArg,
                        newPassword = newPassword,
                        onSuccess = onSuccess,
                        onError = onError
                    )
                },
                onResetComplete = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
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
                    viewModel.scanUrl(currentUrl, source = currentScanSource) { item ->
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
            val savedLinks by viewModel.savedLinks.collectAsState()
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
            val securityTips by viewModel.securityTips.collectAsState()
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
            val history by viewModel.scanHistory.collectAsState()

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
                            val route = when {
                                res.status.equals("Safe", ignoreCase = true) || res.status.equals("Low Risk", ignoreCase = true) -> Screen.SafeResult.route
                                res.status.equals("Unable to Verify", ignoreCase = true) -> Screen.UnableToVerifyResult.route
                                else -> Screen.SuspiciousResult.route
                            }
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
                            val route = when {
                                res.status.equals("Safe", ignoreCase = true) || res.status.equals("Low Risk", ignoreCase = true) -> Screen.SafeResult.route
                                res.status.equals("Unable to Verify", ignoreCase = true) -> Screen.UnableToVerifyResult.route
                                else -> Screen.SuspiciousResult.route
                            }
                            navController.navigate(route)
                        }
                    },
                    onRemoveBookmark = { viewModel.toggleSaveLink(it) }
                )
            }
        }
        composable(Screen.NotificationCenter.route) {
            val notifications by viewModel.notifications.collectAsState()
            LaunchedEffect(Unit) { viewModel.fetchNotifications() }
            NotificationCenterScreen(
                notifications = notifications,
                onClearAll = { viewModel.clearNotifications() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.IncomingLinks.route) {
            val incomingItems by viewModel.incomingLinks.collectAsState()
            val pendingIncomingCount by viewModel.pendingIncomingCount.collectAsState()
            val isIncomingLoading by viewModel.isIncomingLoading.collectAsState()
            val scanningKey by viewModel.scanningIncomingKey.collectAsState()
            val isUserMonitoringEnabled by viewModel.isUserMonitoringEnabled.collectAsState()
            val isNotificationAccessEnabled by viewModel.isNotificationAccessEnabled.collectAsState()

            LaunchedEffect(Unit) {
                viewModel.checkNotificationAccess(context)
                viewModel.fetchIncomingLinks()
            }

            IncomingLinksScreen(
                items = incomingItems,
                pendingCount = pendingIncomingCount,
                isLoading = isIncomingLoading,
                scanningItemKey = scanningKey,
                isPermissionGranted = isNotificationAccessEnabled,
                isMonitoringEnabled = isUserMonitoringEnabled,
                onBack = { navController.popBackStack() },
                onRefresh = { viewModel.fetchIncomingLinks() },
                onScanItem = { item ->
                    viewModel.scanIncomingItem(item)
                },
                onSaveItem = { item ->
                    viewModel.saveIncomingItem(item)
                },
                onDeleteItem = { item ->
                    viewModel.deleteIncomingItem(item)
                },
                onClearAll = { viewModel.clearAllIncomingLinks() },
                onOpenMonitoringSetup = {
                    navController.navigate(Screen.NotificationMonitoringSetup.route)
                },
                onToggleMonitoring = { enabled ->
                    viewModel.toggleUserMonitoring(context, enabled)
                }
            )
        }
        composable(Screen.NotificationMonitoringSetup.route) {
            NotificationMonitoringSetupScreen(
                onBack = { navController.popBackStack() },
                onOpenIncomingLinks = { navController.navigate(Screen.IncomingLinks.route) }
            )
        }
        composable(Screen.DetectedLinkAlert.route) {
            DetectedLinkAlertScreen(
                onCheckLink = { url ->
                    viewModel.updateCurrentUrl(url)
                    viewModel.scanUrl(url) { item ->
                        val route = when {
                            item.isSafe -> Screen.SafeResult.route
                            item.isUnableToVerify -> Screen.UnableToVerifyResult.route
                            else -> Screen.SuspiciousResult.route
                        }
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
            val learningArticles by viewModel.learningArticles.collectAsState()
            val learningCategories by viewModel.learningCategories.collectAsState()
            LaunchedEffect(Unit) { viewModel.fetchLearningArticles() }
            LearningCenterScreen(
                articles = learningArticles,
                categories = learningCategories,
                onCategoryFilter = { cat -> viewModel.fetchLearningArticles(cat) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.EditProfile.route) {
            val userProfile by viewModel.userProfile.collectAsState()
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
            val isNotificationAccessEnabled by viewModel.isNotificationAccessEnabled.collectAsState()
            val latestCapturedLink by viewModel.latestDetectedNotificationLink.collectAsState()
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
            val faqs by viewModel.faqs.collectAsState()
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
            val history by viewModel.scanHistory.collectAsState()
            ScanSummaryScreen(
                history = history,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.WeeklySecurityReport.route) {
            val history by viewModel.scanHistory.collectAsState()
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
