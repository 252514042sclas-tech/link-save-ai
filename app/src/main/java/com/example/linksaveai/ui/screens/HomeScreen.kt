package com.example.linksaveai.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.data.DashboardDto
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.SecurityAlert
import com.example.linksaveai.data.SecurityReportItemDto
import com.example.linksaveai.data.SessionManager
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.UrlExtractor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    history: List<LinkItem>,
    dashboardData: DashboardDto? = null,
    latestCapturedLink: CapturedLinkItem? = null,
    securityAlerts: List<SecurityAlert> = emptyList(),
    isLoading: Boolean = false,
    onScanUrlClicked: (String) -> Unit,
    onNavigateToScanner: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSaved: () -> Unit,
    onNavigateToTips: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToThreatRadar: () -> Unit = {},
    onNavigateToAlerts: () -> Unit = {},
    onReviewThreat: (LinkItem) -> Unit = {},
    radarMonitoringStatus: String = "Permission Required",
    lastMonitoringActivity: String? = null,
    myReports: List<SecurityReportItemDto> = emptyList(),
    onNavigateToMessageScanner: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToWeeklyReport: () -> Unit = {},
    onAnalyseCapturedLink: (String) -> Unit = {},
    onOpenScannerWithUrl: (String) -> Unit = {},
    onDismissCapturedLink: () -> Unit = {},
    onItemClick: (LinkItem) -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var showScoreExplanationDialog by remember { mutableStateOf(false) }
    var selectedThreatForDialog by remember { mutableStateOf<LinkItem?>(null) }
    var showAllThreatsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val themeColors = CyberTheme.colors

    val userName = SessionManager.getUserName() ?: "Security Operator"

    // ─── 1. Unified Shared Scan-History Statistics ─────────────────────────
    // A single source of truth guarantees totalCount == safeCount + suspiciousCount + unverifiedCount
    val totalCount = if (history.isNotEmpty()) {
        history.size
    } else {
        val dt = dashboardData?.totalScans ?: 0
        val sum = (dashboardData?.safeScans ?: 0) + (dashboardData?.suspiciousScans ?: 0) + (dashboardData?.unverifiedScans ?: 0)
        maxOf(dt, sum)
    }

    val safeCount = if (history.isNotEmpty()) {
        history.count { it.isSafe }
    } else {
        dashboardData?.safeScans ?: 0
    }

    val suspiciousCount = if (history.isNotEmpty()) {
        history.count { it.isSuspicious }
    } else {
        dashboardData?.suspiciousScans ?: 0
    }

    val unverifiedCount = if (history.isNotEmpty()) {
        history.count { it.isUnableToVerify }
    } else {
        maxOf(0, totalCount - (safeCount + suspiciousCount))
    }

    // ─── 2. Authentic Security Score ───────────────────────────────────────
    // Formula: (Safe Scans * 1.0 + Unverified Scans * 0.5) / Total Scans * 100
    // If totalCount == 0, defaults to pristine baseline 100%. Suspicious links penalize score directly.
    val securityScore = if (totalCount == 0) {
        100
    } else {
        val raw = ((safeCount.toDouble() * 1.0 + unverifiedCount.toDouble() * 0.5) / totalCount.toDouble()) * 100.0
        raw.toInt().coerceIn(0, 100)
    }

    val displayRecentScans = if (history.isNotEmpty()) {
        history.take(3)
    } else if (dashboardData != null && dashboardData.recentScans.isNotEmpty()) {
        dashboardData.recentScans.take(3).map { it.toLinkItem() }
    } else {
        emptyList()
    }

    val detectedThreats = remember(history, securityAlerts) {
        val fromHistory = history.filter { it.isSuspicious }
        if (fromHistory.isNotEmpty()) {
            fromHistory
        } else {
            securityAlerts.map { it.toLinkItem() }.filter { it.isSuspicious }
        }
    }

    // ─── Threat Details Dialog (Issue #3) ──────────────────────────────────
    if (selectedThreatForDialog != null) {
        val threat = selectedThreatForDialog!!
        ThreatDetailsDialog(
            threat = threat,
            onDismiss = { selectedThreatForDialog = null },
            onViewFullReport = {
                selectedThreatForDialog = null
                onReviewThreat(threat)
            }
        )
    }

    // ─── Multiple Threat Review Selection Dialog ───────────────────────────
    if (showAllThreatsDialog) {
        ThreatListSelectionDialog(
            threats = detectedThreats,
            onDismiss = { showAllThreatsDialog = false },
            onSelectThreat = { item ->
                showAllThreatsDialog = false
                selectedThreatForDialog = item
            }
        )
    }

    // ─── Security Score Explanation Dialog (Issue #2) ──────────────────────
    if (showScoreExplanationDialog) {
        SecurityScoreExplanationDialog(
            score = securityScore,
            totalCount = totalCount,
            safeCount = safeCount,
            suspiciousCount = suspiciousCount,
            unverifiedCount = unverifiedCount,
            onDismiss = { showScoreExplanationDialog = false }
        )
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // ─── 1. Welcome Header ──────────────────────────────────────────────
            DashboardHeader(
                userName = userName,
                monitoringStatus = radarMonitoringStatus,
                isDark = themeColors.isDark,
                onSettingsClick = onNavigateToSettings
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ─── Main Scrollable Dashboard Content ──────────────────────────
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // 0. Auto-Captured Notification Link (if available)
                if (latestCapturedLink != null) {
                    item {
                        CapturedNotificationAlertCard(
                            capturedLink = latestCapturedLink,
                            onAnalyse = { onAnalyseCapturedLink(latestCapturedLink.url) },
                            onOpenScanner = { onOpenScannerWithUrl(latestCapturedLink.url) },
                            onDismiss = onDismissCapturedLink
                        )
                    }
                }

                // 1. Circular Security Score Component (Issue #2)
                item {
                    CircularSecurityScoreCard(
                        score = securityScore,
                        totalCount = totalCount,
                        safeCount = safeCount,
                        suspiciousCount = suspiciousCount,
                        unverifiedCount = unverifiedCount,
                        onInfoClick = { showScoreExplanationDialog = true }
                    )
                }

                // 2. Threat Alert Card (Issue #3)
                item {
                    ThreatAlertCard(
                        suspiciousCount = suspiciousCount,
                        securityAlertsCount = securityAlerts.size,
                        onReviewClick = {
                            if (detectedThreats.size == 1) {
                                selectedThreatForDialog = detectedThreats.first()
                            } else if (detectedThreats.size > 1) {
                                showAllThreatsDialog = true
                            } else {
                                onNavigateToAlerts()
                            }
                        }
                    )
                }

                // 3. Autonomous URL Scanner Card (Issue #4)
                item {
                    AutonomousScannerCard(
                        urlInput = urlInput,
                        inputError = inputError,
                        isLoading = isLoading,
                        onUrlChange = {
                            urlInput = it
                            if (inputError != null) inputError = null
                        },
                        onClearInput = {
                            urlInput = ""
                            inputError = null
                        },
                        onPaste = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()
                            if (!clip.isNullOrBlank()) {
                                val extracted = UrlExtractor.extractUrls(clip).firstOrNull() ?: clip.trim()
                                urlInput = extracted
                                inputError = null
                            } else {
                                inputError = "Clipboard is empty"
                            }
                        },
                        onScanClick = {
                            val raw = urlInput.trim()
                            if (raw.isBlank()) {
                                inputError = "Please enter or paste a valid URL to scan."
                                return@AutonomousScannerCard
                            }
                            val normalized = if (!raw.startsWith("http://", ignoreCase = true) && !raw.startsWith("https://", ignoreCase = true)) {
                                if (raw.contains(".") && !raw.contains(" ")) {
                                    "https://$raw"
                                } else {
                                    inputError = "Please enter a valid web domain or URL (e.g. https://example.com)"
                                    return@AutonomousScannerCard
                                }
                            } else {
                                raw
                            }
                            if (!UrlExtractor.isValidWebUrl(normalized)) {
                                inputError = "Please enter a valid web URL with a host domain."
                                return@AutonomousScannerCard
                            }
                            if (isLoading) {
                                inputError = "Scan already in progress. Please wait..."
                                return@AutonomousScannerCard
                            }
                            inputError = null
                            urlInput = ""
                            onScanUrlClicked(normalized)
                        }
                    )
                }

                // 4. Statistics Counters (Issue #1: All-Time vs 7-day kept separate, includes unverified)
                item {
                    DashboardStatisticsRow(
                        totalCount = totalCount,
                        safeCount = safeCount,
                        suspiciousCount = suspiciousCount,
                        unverifiedCount = unverifiedCount,
                        todayScans = dashboardData?.todayScans ?: 0,
                        weekScans = dashboardData?.weekScans ?: 0,
                        httpsPercentage = dashboardData?.httpsPercentage ?: (
                            if (history.isNotEmpty()) ((history.count { it.isHttps } * 100) / history.size) else 0
                        )
                    )
                }

                // 5. Quick Action Cards (Message Scanner, URL Scanner, Saved Links, Reports, Tips, Privacy, History)
                item {
                    DashboardQuickActionsRow(
                        onNavigateToScanner = onNavigateToScanner,
                        onNavigateToMessageScanner = onNavigateToMessageScanner,
                        onNavigateToSaved = onNavigateToSaved,
                        onNavigateToTips = onNavigateToTips,
                        onNavigateToHistory = onNavigateToHistory,
                        onNavigateToReports = onNavigateToReports,
                        onNavigateToPrivacy = onNavigateToPrivacy
                    )
                }

                // 5b. Privacy & Monitoring Status Card + Recent Reports + Security Recommendations
                item {
                    PrivacyMonitoringStatusCard(
                        monitoringStatus = radarMonitoringStatus,
                        lastActivity = lastMonitoringActivity,
                        lastCapturedUrl = latestCapturedLink?.url,
                        onManageClick = onNavigateToPrivacy
                    )
                }

                item {
                    val displayReports = if (myReports.isNotEmpty()) myReports else (dashboardData?.recentReports ?: emptyList())
                    RecentSecurityReportsCard(
                        reports = displayReports,
                        totalReportsCount = maxOf(displayReports.size, dashboardData?.reportsCount ?: 0),
                        onClick = onNavigateToReports
                    )
                }

                item {
                    SecurityRecommendationBanner(
                        suspiciousCount = suspiciousCount,
                        monitoringStatus = radarMonitoringStatus,
                        onOpenTips = onNavigateToTips
                    )
                }

                // 6. Security Report Bar Chart with 7D/30D/All-Time filters (Issue #5)
                item {
                    WeeklySecurityReportCard(
                        history = history,
                        onClick = onNavigateToWeeklyReport
                    )
                }

                // 8. Recent Scan Activity Timeline Header & Items (Design Improvement #8)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = if (themeColors.isDark) Color(0xFF0284C7).copy(alpha = 0.22f) else Color(0xFFE0F2FE),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Timeline,
                                        contentDescription = null,
                                        tint = if (themeColors.isDark) CyanAccent else Color(0xFF0284C7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recent Scan Activity",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = themeColors.textPrimary
                            )
                        }

                        TextButton(onClick = onNavigateToHistory) {
                            Text(
                                text = "View All (${totalCount})",
                                color = if (themeColors.isDark) CyanAccent else Color(0xFF0284C7),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                if (displayRecentScans.isEmpty()) {
                    item {
                        EmptyScanActivityCard()
                    }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            displayRecentScans.forEach { item ->
                                CompactRecentScanCard(
                                    item = item,
                                    onClick = { onItemClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 1. WELCOME HEADER COMPONENT
// ============================================================================

@Composable
private fun DashboardHeader(
    userName: String,
    monitoringStatus: String,
    isDark: Boolean,
    onSettingsClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isMonitoringActive = monitoringStatus.equals("Active", ignoreCase = true) ||
        monitoringStatus.equals("Monitoring", ignoreCase = true)
    val statusColor = when {
        isMonitoringActive -> Color(0xFF10B981)
        monitoringStatus.equals("Paused", ignoreCase = true) -> Color(0xFF94A3B8)
        else -> Color(0xFFF59E0B)
    }
    val statusText = when {
        isMonitoringActive -> "REAL-TIME MONITORING ACTIVE"
        monitoringStatus.equals("Paused", ignoreCase = true) -> "MONITORING PAUSED BY USER"
        else -> "MONITORING PERMISSION NEEDED"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF13223D) else Color(0xFFE0F2FE),
                border = BorderStroke(1.5.dp, if (isDark) CyanAccent else Color(0xFF0284C7)),
                modifier = Modifier.size(46.dp),
                shadowElevation = if (!isDark) 3.dp else 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Shield",
                        tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "Hello, $userName",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor,
                        modifier = Modifier.size(7.dp)
                    ) {}
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        letterSpacing = 0.4.sp
                    )
                }
            }
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF13223D) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF1E3252) else Color(0xFFE2E8F0), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ============================================================================
// 2. CIRCULAR SECURITY SCORE COMPONENT (Design Improvement #2)
// ============================================================================

@Composable
private fun CircularSecurityScoreCard(
    score: Int,
    totalCount: Int,
    safeCount: Int,
    suspiciousCount: Int,
    unverifiedCount: Int = 0,
    onInfoClick: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    val gradeColor = when {
        score >= 90 -> Color(0xFF10B981) // Emerald Green
        score >= 70 -> if (isDark) CyanAccent else Color(0xFF0284C7) // Sky Blue
        score >= 50 -> Color(0xFFF59E0B) // Amber
        else -> Color(0xFFEF4444) // Red
    }

    val gradeLabel = when {
        score >= 90 -> "OPTIMAL DEFENSE"
        score >= 70 -> "GOOD STANDING"
        score >= 50 -> "ATTENTION NEEDED"
        else -> "HIGH RISK DETECTED"
    }

    val statusHeadline = when {
        score >= 90 -> "System Posture: Secure"
        score >= 70 -> "Security Posture: Normal"
        score >= 50 -> "Elevated Risk Detected"
        else -> "Urgent: Malicious Activity"
    }

    val statusExplanation = if (totalCount == 0) {
        "Baseline cybersecurity guard active. Scan URLs to generate detailed telemetry."
    } else {
        "$safeCount safe, $unverifiedCount unverified, $suspiciousCount threat(s) of $totalCount scans."
    }

    val animatedScoreProgress by animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        label = "scoreProgress"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 4.dp else 0.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.2.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Score Canvas Gauge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(96.dp)
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val strokeWidth = 8.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Background Track
                    drawCircle(
                        color = if (isDark) Color(0xFF16253D) else Color(0xFFE2E8F0),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeWidth)
                    )

                    // Foreground Animated Sweep Progress Arc
                    val sweepAngle = 360f * animatedScoreProgress
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                gradeColor.copy(alpha = 0.7f),
                                gradeColor,
                                gradeColor
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = score.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "/100",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textMuted,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = "SCORE",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = gradeColor,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Score Information & Posture Details
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = gradeColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                    ) {
                        Text(
                            text = gradeLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = gradeColor,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    IconButton(
                        onClick = onInfoClick,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Score Formula Explanation",
                            tint = themeColors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = statusHeadline,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = statusExplanation,
                    fontSize = 11.5.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (suspiciousCount > 0) "$suspiciousCount suspicious link(s) detected" else "0 security threats detected",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (suspiciousCount > 0) Color(0xFFEF4444) else Color(0xFF10B981)
                )
            }
        }
    }
}


// ============================================================================
// 4. THREAT ALERT CARD (Design Improvement #4)
// ============================================================================

@Composable
private fun ThreatAlertCard(
    suspiciousCount: Int,
    securityAlertsCount: Int,
    onReviewClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark
    val hasThreats = suspiciousCount > 0 || securityAlertsCount > 0

    val alertColor = if (hasThreats) Color(0xFFEF4444) else Color(0xFF10B981)
    val alertBg = if (hasThreats) {
        if (isDark) Color(0xFF1E1420) else Color(0xFFFEF2F2)
    } else {
        if (isDark) Color(0xFF0E1A2E) else Color.White
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 3.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = alertBg),
        border = BorderStroke(
            1.2.dp,
            if (hasThreats) alertColor.copy(alpha = 0.5f) else (if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = alertColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                border = BorderStroke(1.dp, alertColor.copy(alpha = 0.35f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (hasThreats) Icons.Default.Warning else Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = alertColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (hasThreats) "Threat Alert" else "Shield Clear",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (hasThreats) alertColor else themeColors.textPrimary
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = alertColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                    ) {
                        Text(
                            text = if (hasThreats) "HIGH RISK" else "LOW RISK",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = alertColor,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (hasThreats) {
                        "$suspiciousCount suspicious link(s) detected by AI lexical analysis."
                    } else {
                        "Zero active threats. All scanned domains verified clean."
                    },
                    fontSize = 11.5.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 16.sp
                )
            }

            if (hasThreats) {
                TextButton(
                    onClick = onReviewClick,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = "Review",
                        color = alertColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
// ============================================================================
// 5. AUTONOMOUS URL SCANNER CARD (Design Improvement #5)
// ============================================================================

@Composable
private fun AutonomousScannerCard(
    urlInput: String,
    inputError: String?,
    isLoading: Boolean = false,
    onUrlChange: (String) -> Unit,
    onClearInput: () -> Unit,
    onPaste: () -> Unit,
    onScanClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 4.dp else 0.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.2.dp,
            if (isDark) CyanAccent.copy(alpha = 0.40f) else Color(0xFFBAE6FD)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) CyanAccent.copy(alpha = 0.15f) else Color(0xFFE0F2FE),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = null,
                                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Autonomous URL Scanner",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = themeColors.textPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDark) CyanAccent.copy(alpha = 0.14f) else Color(0xFFE0F2FE)
                ) {
                    Text(
                        text = "LINEAR SVM (ONNX)",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) CyanAccent else Color(0xFF0284C7),
                        letterSpacing = 0.4.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Analyze any web link in real-time with on-device machine learning inference and SSL domain validation.",
                fontSize = 12.sp,
                color = themeColors.textSecondary,
                lineHeight = 16.5.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // URL input field with clear and paste
            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                isError = inputError != null,
                placeholder = {
                    Text(
                        "Paste or type URL to verify (e.g. https://...)",
                        color = themeColors.textMuted,
                        fontSize = 12.5.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isDark) CyanAccent else Color(0xFF0284C7),
                    unfocusedBorderColor = if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0),
                    focusedTextColor = themeColors.textPrimary,
                    unfocusedTextColor = themeColors.textPrimary,
                    focusedContainerColor = if (isDark) Color(0xFF091220) else Color(0xFFF8FAFC),
                    unfocusedContainerColor = if (isDark) Color(0xFF091220) else Color(0xFFF8FAFC)
                ),
                trailingIcon = {
                    if (urlInput.isNotEmpty()) {
                        IconButton(onClick = onClearInput) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Input",
                                tint = themeColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onPaste,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = null,
                                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "PASTE",
                                color = if (isDark) CyanAccent else Color(0xFF0284C7),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )

            if (inputError != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = inputError,
                    color = Color(0xFFEF4444),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Modern Gradient Button with Loading State
            Button(
                onClick = onScanClick,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .shadow(4.dp, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                ),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isLoading) {
                                    listOf(Color(0xFF64748B), Color(0xFF475569))
                                } else {
                                    listOf(
                                        Color(0xFF0284C7),
                                        Color(0xFF0EA5E9),
                                        if (isDark) CyanAccent else Color(0xFF38BDF8)
                                    )
                                }
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Running AI Inference...",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Analyze Link with AI",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.3.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. STATISTICS CARDS ROW (Issue #1: Complete 4-Metric Unified Classifications)
// ============================================================================

@Composable
private fun DashboardStatisticsRow(
    totalCount: Int,
    safeCount: Int,
    suspiciousCount: Int,
    unverifiedCount: Int,
    todayScans: Int = 0,
    weekScans: Int = 0,
    httpsPercentage: Int = 0
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    val safePercent = if (totalCount > 0) ((safeCount.toDouble() / totalCount.toDouble()) * 100).toInt() else 100

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row 1: Total Scans & Safe Links
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModernMetricCard(
                title = "Total Scans",
                count = totalCount.toString(),
                subtitle = "$todayScans today • $weekScans 7d",
                icon = Icons.Default.Radar,
                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                modifier = Modifier.weight(1f)
            )

            ModernMetricCard(
                title = "Safe Links",
                count = safeCount.toString(),
                subtitle = "$safePercent% clean • $httpsPercentage% HTTPS",
                icon = Icons.Default.Shield,
                tint = Color(0xFF10B981),
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Threats Flagged & Unable to Verify
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModernMetricCard(
                title = "Threats",
                count = suspiciousCount.toString(),
                subtitle = if (suspiciousCount > 0) "Flagged threats" else "0 threats",
                icon = Icons.Default.Warning,
                tint = if (suspiciousCount > 0) Color(0xFFEF4444) else themeColors.textMuted,
                modifier = Modifier.weight(1f)
            )

            ModernMetricCard(
                title = "Unverified",
                count = unverifiedCount.toString(),
                subtitle = if (unverifiedCount > 0) "Needs review" else "0 unverified",
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                tint = if (unverifiedCount > 0) Color(0xFFF59E0B) else themeColors.textMuted,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModernMetricCard(
    title: String,
    count: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    Card(
        modifier = modifier.shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = if (isDark) 0.16f else 0.10f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = count,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = themeColors.textPrimary
            )

            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = themeColors.textSecondary,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                color = tint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

// ============================================================================
// 7. QUICK ACTION CARDS (Design Improvement #7)
// ============================================================================

@Composable
private fun DashboardQuickActionsRow(
    onNavigateToScanner: () -> Unit,
    onNavigateToMessageScanner: () -> Unit,
    onNavigateToSaved: () -> Unit,
    onNavigateToTips: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToPrivacy: () -> Unit
) {
    val isDark = CyberTheme.colors.isDark

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModernQuickActionCard(
                icon = Icons.Default.Search,
                label = "URL Scanner",
                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                onClick = onNavigateToScanner,
                modifier = Modifier.weight(1f)
            )
            ModernQuickActionCard(
                icon = Icons.Default.Sms,
                label = "Msg Scanner",
                tint = Color(0xFF0EA5E9),
                onClick = onNavigateToMessageScanner,
                modifier = Modifier.weight(1f)
            )
            ModernQuickActionCard(
                icon = Icons.Default.Bookmark,
                label = "Saved Links",
                tint = Color(0xFF6366F1),
                onClick = onNavigateToSaved,
                modifier = Modifier.weight(1f)
            )
            ModernQuickActionCard(
                icon = Icons.Default.Flag,
                label = "My Reports",
                tint = Color(0xFFEF4444),
                onClick = onNavigateToReports,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModernQuickActionCard(
                icon = Icons.Default.Lightbulb,
                label = "Security Tips",
                tint = Color(0xFFF59E0B),
                onClick = onNavigateToTips,
                modifier = Modifier.weight(1f)
            )
            ModernQuickActionCard(
                icon = Icons.Default.PrivacyTip,
                label = "Privacy",
                tint = Color(0xFF8B5CF6),
                onClick = onNavigateToPrivacy,
                modifier = Modifier.weight(1f)
            )
            ModernQuickActionCard(
                icon = Icons.Default.History,
                label = "All Activity",
                tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                onClick = onNavigateToHistory,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModernQuickActionCard(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    Card(
        modifier = modifier
            .shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = if (isDark) 0.16f else 0.10f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ============================================================================
// 8. SECURITY REPORT BAR CHART (Issue #5: 7D, 30D, All-Time Filters & Accurate Math)
// ============================================================================

@Composable
fun WeeklySecurityReportCard(
    history: List<LinkItem>,
    onClick: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark
    var selectedFilter by remember { mutableStateOf("7 Days") }
    val filterTabs = listOf("7 Days", "30 Days", "All-Time")

    val reportData = remember(history, selectedFilter) {
        computePeriodScanReport(history, selectedFilter)
    }
    val maxCount = reportData.buckets.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 3.dp else 0.dp, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) CyanAccent.copy(alpha = 0.16f) else Color(0xFFE0F2FE),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = when (selectedFilter) {
                                "30 Days" -> "Monthly Security Report"
                                "All-Time" -> "All-Time Security Report"
                                else -> "Weekly Security Report"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = reportData.subtitle,
                            fontSize = 10.5.sp,
                            color = themeColors.textSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isDark) Color(0xFF15263F) else Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = "${reportData.totalScans} Total",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) CyanAccent else Color(0xFF0284C7),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Detailed Report",
                        tint = themeColors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Timeframe Filter Selector Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (isDark) Color(0xFF091220) else Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                filterTabs.forEach { tab ->
                    val isSelected = selectedFilter == tab
                    val tabBg = if (isSelected) {
                        if (isDark) Color(0xFF1E3352) else Color.White
                    } else Color.Transparent
                    val tabColor = if (isSelected) {
                        if (isDark) CyanAccent else Color(0xFF0284C7)
                    } else themeColors.textMuted

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tabBg)
                            .clickable { selectedFilter = tab }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = tabColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bar Chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                reportData.buckets.forEach { (label, count) ->
                    val fraction = if (maxCount > 0) (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f) else 0.08f
                    val animatedHeight by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                        label = "barHeight_$label"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (count > 0) count.toString() else "-",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (count > 0) themeColors.textPrimary else themeColors.textMuted
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Vertical Bar Canvas
                        Canvas(
                            modifier = Modifier
                                .width(14.dp)
                                .height(60.dp)
                        ) {
                            val barWidth = size.width
                            val totalBarHeight = size.height
                            val fillHeight = totalBarHeight * animatedHeight

                            // Background Track Bar
                            drawRoundRect(
                                color = if (isDark) Color(0xFF16253D) else Color(0xFFE2E8F0),
                                size = Size(barWidth, totalBarHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )

                            // Active Fill Bar
                            if (count > 0) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            if (isDark) CyanAccent else Color(0xFF38BDF8),
                                            Color(0xFF0284C7)
                                        )
                                    ),
                                    topLeft = Offset(0f, totalBarHeight - fillHeight),
                                    size = Size(barWidth, fillHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Classification breakdown badges for the selected timeframe
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (isDark) Color(0xFF091220) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF10B981)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Safe: ${reportData.safeScans}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Threats: ${reportData.suspiciousScans}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Unverified: ${reportData.unverifiedScans}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalDivider(color = if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0), thickness = 0.8.dp)

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Clean Rate: ${reportData.cleanRate}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )

                Text(
                    text = "Model: Linear SVM (ONNX)",
                    fontSize = 10.sp,
                    color = themeColors.textMuted
                )
            }
        }
    }
}

// ─── Period Report Calculation Helper (Issue #1 & #5) ───────────────────────
data class PeriodReportResult(
    val buckets: List<Pair<String, Int>>,
    val totalScans: Int,
    val safeScans: Int,
    val suspiciousScans: Int,
    val unverifiedScans: Int,
    val cleanRate: Int,
    val subtitle: String,
    val items: List<LinkItem> = emptyList()
)

fun computePeriodScanReport(history: List<LinkItem>, filter: String): PeriodReportResult {
    val sdfCandidates = listOf(
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()),
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()),
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
        SimpleDateFormat("MMM dd, yyyy, hh:mm a", Locale.getDefault()),
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()),
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()),
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    )

    fun parseDate(item: LinkItem): Date {
        for (sdf in sdfCandidates) {
            try {
                val d = sdf.parse(item.timestamp)
                if (d != null) return d
            } catch (_: Exception) {}
        }
        return Date()
    }

    val now = Calendar.getInstance()

    return when (filter) {
        "30 Days" -> {
            // Group into 5 6-day intervals across past 30 days
            val bucketCounts = IntArray(5) { 0 }
            val bucketLabels = listOf("W1", "W2", "W3", "W4", "W5")
            val thirtyDaysAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }.time

            val filtered = history.filter { parseDate(it).after(thirtyDaysAgo) }
            for (item in filtered) {
                val itemDate = parseDate(item)
                val diffDays = ((now.timeInMillis - itemDate.time) / (1000 * 60 * 60 * 24)).toInt().coerceIn(0, 29)
                val bucketIndex = (4 - (diffDays / 6)).coerceIn(0, 4)
                bucketCounts[bucketIndex]++
            }

            val total = filtered.size
            val safe = filtered.count { it.isSafe }
            val suspicious = filtered.count { it.isSuspicious }
            val unverified = filtered.count { it.isUnableToVerify }
            val cleanRate = if (total > 0) ((safe.toDouble() / total.toDouble()) * 100).toInt() else 100

            PeriodReportResult(
                buckets = bucketLabels.mapIndexed { idx, name -> Pair(name, bucketCounts[idx]) },
                totalScans = total,
                safeScans = safe,
                suspiciousScans = suspicious,
                unverifiedScans = unverified,
                cleanRate = cleanRate,
                subtitle = "Weekly distribution across the past 30 days",
                items = filtered
            )
        }
        "All-Time" -> {
            // All recorded scan history grouped into 5 equal buckets or months
            val total = history.size
            val safe = history.count { it.isSafe }
            val suspicious = history.count { it.isSuspicious }
            val unverified = history.count { it.isUnableToVerify }
            val cleanRate = if (total > 0) ((safe.toDouble() / total.toDouble()) * 100).toInt() else 100

            val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())
            val buckets = if (history.isEmpty()) {
                listOf(Pair("M1", 0), Pair("M2", 0), Pair("M3", 0), Pair("M4", 0), Pair("Now", 0))
            } else {
                // Group scans into 5 chronological slices
                val chunkLabels = listOf("Past", "Recent", "Prior", "Prev", "Current")
                val counts = IntArray(5) { 0 }
                history.forEachIndexed { index, _ ->
                    val bucketIndex = (index * 5 / total).coerceIn(0, 4)
                    counts[bucketIndex]++
                }
                chunkLabels.mapIndexed { idx, label -> Pair(label, counts[idx]) }
            }

            PeriodReportResult(
                buckets = buckets,
                totalScans = total,
                safeScans = safe,
                suspiciousScans = suspicious,
                unverifiedScans = unverified,
                cleanRate = cleanRate,
                subtitle = "Lifetime record of link inspections",
                items = history
            )
        }
        else -> {
            // "7 Days": Mon-Sun over the past 7 days ending today
            val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val counts = IntArray(7) { 0 }

            val sevenDaysAgoCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -6)
            }
            val sevenDaysAgo = sevenDaysAgoCal.time

            val filtered = history.filter { !parseDate(it).before(sevenDaysAgo) }
            val cal = Calendar.getInstance()

            for (item in filtered) {
                cal.time = parseDate(item)
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val index = when (dayOfWeek) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> 0
                }
                counts[index]++
            }

            // Fallback: If dates could not be parsed relative to now, assign to current day index
            if (counts.all { it == 0 } && filtered.isNotEmpty()) {
                cal.time = Date()
                val todayIndex = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> 0
                }
                counts[todayIndex] = filtered.size
            }

            val total = filtered.size
            val safe = filtered.count { it.isSafe }
            val suspicious = filtered.count { it.isSuspicious }
            val unverified = filtered.count { it.isUnableToVerify }
            val cleanRate = if (total > 0) ((safe.toDouble() / total.toDouble()) * 100).toInt() else 100

            PeriodReportResult(
                buckets = dayNames.mapIndexed { idx, name -> Pair(name, counts[idx]) },
                totalScans = total,
                safeScans = safe,
                suspiciousScans = suspicious,
                unverifiedScans = unverified,
                cleanRate = cleanRate,
                subtitle = "Daily link inspections over the past 7 days",
                items = filtered
            )
        }
    }
}

// ============================================================================
// 9. RECENT SCAN ACTIVITY COMPACT CARD (Issue #6: Clean 3-Row Cybersecurity Card)
// ============================================================================

@Composable
private fun CompactRecentScanCard(
    item: LinkItem,
    onClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    val isSafe = item.isSafe
    val isSuspicious = item.isSuspicious

    val statusColor = when {
        isSafe -> Color(0xFF10B981)
        isSuspicious -> Color(0xFFEF4444)
        else -> Color(0xFFF59E0B)
    }

    val badgeText = when {
        isSafe -> "Safe"
        isSuspicious -> "Suspicious"
        else -> "Unable to Verify"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            // ROW 1: URL on the left, Status badge on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            isSafe -> Icons.Default.CheckCircle
                            isSuspicious -> Icons.Default.Warning
                            else -> Icons.AutoMirrored.Filled.Help
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = item.url,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                    )
                }
            }

            // ROW 2: ML model name and confidence score (only when actual data is available)
            val hasModel = item.detectionMethod.isNotBlank()
            val hasConfidence = item.confidence > 0f
            if (hasModel || hasConfidence) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasModel) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = (if (isDark) CyanAccent else Color(0xFF0284C7)).copy(alpha = if (isDark) 0.14f else 0.08f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Memory,
                                    contentDescription = null,
                                    tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = item.detectionMethod,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) CyanAccent else Color(0xFF0284C7)
                                )
                            }
                        }
                    }

                    if (hasConfidence) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = statusColor.copy(alpha = if (isDark) 0.14f else 0.08f)
                        ) {
                            Text(
                                text = "${(item.confidence * 100).toInt()}% confidence",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // ROW 3: Scan date and time in smaller typography (+ optional HTTPS badge)
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = themeColors.textMuted,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = item.timestamp.ifBlank { "Recently scanned" },
                        fontSize = 10.5.sp,
                        color = themeColors.textMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.isHttps) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "SSL Encrypted",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(2.5.dp))
                        Text(
                            text = "HTTPS",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Details",
                        tint = themeColors.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyScanActivityCard() {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF16253D) else Color(0xFFF1F5F9),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = themeColors.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "No scan activity yet",
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Scan or paste any link above to inspect its cybersecurity rating.",
                color = themeColors.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ============================================================================
// 10. CAPTURED NOTIFICATION ALERT CARD (Preserved Integration)
// ============================================================================

@Composable
private fun CapturedNotificationAlertCard(
    capturedLink: CapturedLinkItem,
    onAnalyse: () -> Unit,
    onOpenScanner: () -> Unit,
    onDismiss: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 4.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.5.dp,
            if (isDark) CyanAccent else Color(0xFF0284C7)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = (if (isDark) CyanAccent else Color(0xFF0284C7)).copy(alpha = 0.15f),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "INTERCEPTED LINK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) CyanAccent else Color(0xFF0284C7),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isDark) Color(0xFF16253D) else Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = capturedLink.sourceApp,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = themeColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = capturedLink.url,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAnalyse,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) CyanAccent else Color(0xFF0284C7)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Analyse with AI",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = onOpenScanner,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(
                        1.dp,
                        (if (isDark) CyanAccent else Color(0xFF0284C7)).copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Scanner",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) CyanAccent else Color(0xFF0284C7)
                    )
                }
            }
        }
    }
}

// ============================================================================
// 11. THREAT DETAILS & EXPLANATION DIALOGS (Issue #2 & #3)
// ============================================================================

@Composable
private fun ThreatDetailsDialog(
    threat: LinkItem,
    onDismiss: () -> Unit,
    onViewFullReport: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark
    val confPercent = (threat.confidence * 100).toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFEF4444).copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Threat Alert Details",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "QUARANTINED MALICIOUS LINK",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        color = Color(0xFFEF4444),
                        letterSpacing = 0.5.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Target URL Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0xFF16101E) else Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "FLAGGED URL",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444),
                            letterSpacing = 0.4.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = threat.url,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Detection Meta & Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = themeColors.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Detected: ${threat.timestamp.ifBlank { "Recent" }}",
                            fontSize = 11.sp,
                            color = themeColors.textSecondary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$confPercent% Confidence",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Model Analysis findings
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF152238) else Color(0xFFF1F5F9)
                    ),
                    border = BorderStroke(0.8.dp, if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "AI Model Inspection Analysis",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isDark) CyanAccent else Color(0xFF0284C7)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Engine: ${threat.detectionMethod.ifBlank { "Linear SVM (ONNX)" }}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = threat.details.ifBlank {
                                "High-risk lexical signatures and anomalous redirection patterns detected by on-device Linear SVM classifier."
                            },
                            fontSize = 11.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Safety Recommendations (Issue #3)
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF16101E) else Color(0xFFFFFBEB)
                    ),
                    border = BorderStroke(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Safety Recommendations",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFFF59E0B)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Do not open or click this link in any browser.\n• Never enter passwords, banking data, or phone numbers.\n• Block the sender and delete the suspicious message.",
                            fontSize = 10.5.sp,
                            color = themeColors.textPrimary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewFullReport,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Deep Forensic Report", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = themeColors.textSecondary, fontSize = 12.sp)
            }
        }
    )
}

@Composable
private fun ThreatListSelectionDialog(
    threats: List<LinkItem>,
    onDismiss: () -> Unit,
    onSelectThreat: (LinkItem) -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Detected Threats (${threats.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = themeColors.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Select any suspicious link below to review its forensic analysis and safety guidance:",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(threats) { threat ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectThreat(threat) },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) Color(0xFF152238) else Color(0xFFF8FAFC)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = threat.domain.ifBlank { "Suspicious Target" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = threat.url,
                                        fontSize = 11.sp,
                                        color = Color(0xFFEF4444),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = threat.timestamp.ifBlank { "Recent" },
                                        fontSize = 9.5.sp,
                                        color = themeColors.textMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Review",
                                    tint = themeColors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = themeColors.textSecondary)
            }
        }
    )
}

@Composable
private fun SecurityScoreExplanationDialog(
    score: Int,
    totalCount: Int,
    safeCount: Int,
    suspiciousCount: Int,
    unverifiedCount: Int,
    onDismiss: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    val gradeColor = when {
        score >= 90 -> Color(0xFF10B981)
        score >= 70 -> if (isDark) CyanAccent else Color(0xFF0284C7)
        score >= 50 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = gradeColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = gradeColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Security Score Model",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "TRANSPARENT FORMULA SPECIFICATION",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        color = gradeColor,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Security Scores are 100% deterministic and derived directly from your verified scan history. Scores are never randomly generated or hardcoded.",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 16.sp
                )

                // Formula Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0xFF152238) else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Score Formulation:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (isDark) CyanAccent else Color(0xFF0284C7)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Score = ((Safe × 1.0) + (Unverified × 0.5)) / Total × 100%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Safe Scans: 100% security weight\n• Unverified: 50% neutral security weight\n• Quarantined Threats: 0% weight (directly penalizes score)",
                            fontSize = 10.5.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Current Telemetry Breakdown
                Text(
                    text = "Current Telemetry Breakdown:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Total Inspected Links:", fontSize = 11.5.sp, color = themeColors.textSecondary)
                    Text(text = "$totalCount", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = themeColors.textPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Safe & Authentic:", fontSize = 11.5.sp, color = themeColors.textSecondary)
                    Text(text = "$safeCount", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Unable to Verify (Neutral):", fontSize = 11.5.sp, color = themeColors.textSecondary)
                    Text(text = "$unverifiedCount", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Quarantined Threats:", fontSize = 11.5.sp, color = themeColors.textSecondary)
                    Text(text = "$suspiciousCount", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = gradeColor),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Understood", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    )
}

@Composable
private fun PrivacyMonitoringStatusCard(
    monitoringStatus: String,
    lastActivity: String?,
    lastCapturedUrl: String?,
    onManageClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark
    val isActive = monitoringStatus.equals("Active", true) || monitoringStatus.equals("Monitoring", true)
    val accent = if (isActive) Color(0xFF10B981) else Color(0xFFF59E0B)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp))
            .clickable(onClick = onManageClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.NotificationsActive else Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Privacy & Monitoring: $monitoringStatus",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Text(
                    text = lastCapturedUrl?.let { "Last URL: $it" }
                        ?: lastActivity?.let { "Last activity: $it" }
                        ?: "URL-only extraction • OTPs & message bodies excluded",
                    fontSize = 11.5.sp,
                    color = themeColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Manage",
                tint = themeColors.textMuted
            )
        }
    }
}

@Composable
private fun RecentSecurityReportsCard(
    reports: List<SecurityReportItemDto>,
    totalReportsCount: Int,
    onClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Recent Security Reports ($totalReportsCount)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textPrimary
                    )
                }
                Text(
                    text = "Manage",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) CyanAccent else Color(0xFF0284C7)
                )
            }

            if (reports.isEmpty()) {
                Text(
                    text = "No suspicious links reported yet. Tap to submit a link or view report statuses.",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary
                )
            } else {
                reports.take(2).forEach { rep ->
                    val stColor = when (rep.status) {
                        "Confirmed" -> themeColors.danger
                        "Under Review" -> themeColors.warning
                        "Rejected" -> themeColors.textMuted
                        else -> themeColors.accentCyan
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rep.domain.ifBlank { rep.url },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = themeColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = stColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = rep.status,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = stColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityRecommendationBanner(
    suspiciousCount: Int,
    monitoringStatus: String,
    onOpenTips: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark
    val recommendation = when {
        suspiciousCount > 0 -> "Review your $suspiciousCount flagged link(s) in Alerts and report phishing domains to prevent repeat attacks."
        !monitoringStatus.equals("Active", true) -> "Enable Notification Access in Privacy & Monitoring to detect suspicious SMS and WhatsApp links before tapping."
        else -> "Keep 2FA enabled with an authenticator app and verify shortened links before signing into accounts."
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TipsAndUpdates,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Security Recommendation",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textPrimary
                    )
                }
                TextButton(onClick = onOpenTips, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("Security Tips", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isDark) CyanAccent else Color(0xFF0284C7))
                }
            }
            Text(
                text = recommendation,
                fontSize = 12.sp,
                color = themeColors.textSecondary,
                lineHeight = 17.sp
            )
        }
    }
}


