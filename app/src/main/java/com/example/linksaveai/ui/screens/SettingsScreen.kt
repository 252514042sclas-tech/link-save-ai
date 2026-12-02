package com.example.linksaveai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.AppThemeMode
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.ProfileDto
import com.example.linksaveai.data.SettingsDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.components.LogoutConfirmationDialog
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.NotificationPermissionHelper

@Composable
fun SettingsScreen(
    profile: ProfileDto? = null,
    settings: SettingsDto? = null,
    currentThemeMode: AppThemeMode = AppThemeMode.DARK,
    isNotificationAccessGranted: Boolean = false,
    isUserMonitoringEnabled: Boolean = true,
    lastMonitoringActivity: String? = null,
    detectedNotificationLinks: List<CapturedLinkItem> = emptyList(),
    myReportsCount: Int = 0,
    onUpdateSettings: (Boolean, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onToggleCyberDark: (Boolean) -> Unit = {},
    onThemeModeSelected: (AppThemeMode) -> Unit = {},
    onToggleUserMonitoring: (Boolean) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToNotificationSetup: () -> Unit = {},
    onClearCapturedLinks: () -> Unit = {},
    onAnalyseCapturedLink: (String) -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToFaq: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onHistoryItemClick: (LinkItem) -> Unit = {},
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    var notificationsEnabled by remember(settings) {
        mutableStateOf(settings?.notificationsEnabled ?: true)
    }
    var autoScanEnabled by remember(settings) {
        mutableStateOf(settings?.autoScanClipboard ?: false)
    }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    val effectiveMonitoringActive = isNotificationAccessGranted && isUserMonitoringEnabled
    val monitoringStatusText = when {
        !isNotificationAccessGranted -> "Permission Not Granted"
        !isUserMonitoringEnabled -> "Paused (Disabled)"
        else -> "Active"
    }

    val displayName = profile?.name ?: com.example.linksaveai.data.SessionManager.getUserName() ?: "Security Operator"
    val displayEmail = profile?.email ?: com.example.linksaveai.data.SessionManager.getUserEmail() ?: "operator@linksafeai.edu"
    val themeColors = CyberTheme.colors

    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onConfirmLogout = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = {
                showLogoutDialog = false
            }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = themeColors.cardElevated,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text("Clear Scan History?", fontWeight = FontWeight.Bold, color = themeColors.textPrimary)
            },
            text = {
                Text(
                    "This deletes all saved URL scan records from your account and clears cached captured links on this device.",
                    color = themeColors.textSecondary,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        onClearCapturedLinks()
                        showClearHistoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.danger)
                ) {
                    Text("Clear History", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel", color = themeColors.textSecondary)
                }
            }
        )
    }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            CyberTopAppBar(
                title = "Security & Profile",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Profile Hero Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp))
                        .clickable(onClick = onNavigateToEditProfile),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = themeColors.accentCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, themeColors.accentCyan),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.accentCyan
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = themeColors.textPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = themeColors.success.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "PROTECTED",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.success,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = displayEmail,
                                fontSize = 13.sp,
                                color = themeColors.textSecondary
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = themeColors.surface,
                            border = BorderStroke(1.dp, themeColors.border),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Profile",
                                    tint = themeColors.accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Defense Preferences Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.accentCyan.copy(alpha = 0.12f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Defense Preferences",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Automated background scanning & threat alerts",
                                    fontSize = 12.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        SettingSwitchRow(
                            title = "Push Notification Alerts",
                            subtitle = "Real-time warnings when threats are intercepted",
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                onUpdateSettings(notificationsEnabled, autoScanEnabled, themeColors.isDark)
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = themeColors.borderSubtle
                        )

                        SettingSwitchRow(
                            title = "Auto-Scan Clipboard Links",
                            subtitle = "Analyze links immediately upon copying",
                            checked = autoScanEnabled,
                            onCheckedChange = {
                                autoScanEnabled = it
                                onUpdateSettings(notificationsEnabled, autoScanEnabled, themeColors.isDark)
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = themeColors.borderSubtle
                        )

                        SettingSwitchRow(
                            title = "Cyber Dark Theme",
                            subtitle = "High-contrast cybersecurity color scheme",
                            checked = themeColors.isDark,
                            onCheckedChange = { checked ->
                                onToggleCyberDark(checked)
                            }
                        )
                    }
                }

                // 3. Privacy & Monitoring Dashboard Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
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
                                    color = themeColors.accentCyan.copy(alpha = 0.12f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = themeColors.accentCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Privacy & Monitoring",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = "URLs only • OTPs & messages excluded",
                                        fontSize = 12.sp,
                                        color = themeColors.textSecondary
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (effectiveMonitoringActive) themeColors.success.copy(alpha = 0.15f) else themeColors.warning.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (effectiveMonitoringActive) "ON" else "OFF",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (effectiveMonitoringActive) themeColors.success else themeColors.warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Notification Access Permission Status Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(themeColors.surface)
                                .border(1.dp, themeColors.borderSubtle, RoundedCornerShape(10.dp))
                                .clickable(onClick = onNavigateToNotificationSetup)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notification Access Permission",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = if (isNotificationAccessGranted) "Permission granted • Status: $monitoringStatusText" else "Permission required to extract links from notifications",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isNotificationAccessGranted) themeColors.success.copy(alpha = 0.15f) else themeColors.warning.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isNotificationAccessGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (isNotificationAccessGranted) themeColors.success else themeColors.warning,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isNotificationAccessGranted) "GRANTED" else "REQUIRED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNotificationAccessGranted) themeColors.success else themeColors.warning
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Master Monitoring ON/OFF Switch
                        SettingSwitchRow(
                            title = "Monitoring ON / OFF",
                            subtitle = if (isNotificationAccessGranted) {
                                "Disable anytime to pause background URL extraction"
                            } else {
                                "Grant Android Notification Access to enable monitoring"
                            },
                            checked = effectiveMonitoringActive,
                            onCheckedChange = { enabled ->
                                if (isNotificationAccessGranted) {
                                    onToggleUserMonitoring(enabled)
                                } else {
                                    NotificationPermissionHelper.openNotificationAccessSettings(context)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Last Captured URL & Last Activity telemetry
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = themeColors.surface,
                            border = BorderStroke(1.dp, themeColors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Last Captured URL: ${detectedNotificationLinks.firstOrNull()?.url ?: "None"}",
                                    fontSize = 11.5.sp,
                                    color = themeColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Last Monitoring Activity: ${lastMonitoringActivity ?: "No activity yet"}",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                                Text(
                                    text = "Privacy: Only extracted HTTP/HTTPS URLs are inspected. OTPs, passwords, and message bodies are never captured.",
                                    fontSize = 10.5.sp,
                                    color = themeColors.textMuted,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        if (!isNotificationAccessGranted) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    NotificationPermissionHelper.openNotificationAccessSettings(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeColors.accentCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (themeColors.isDark) Color(0xFF0B111E) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Manage Notification Permission",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (themeColors.isDark) Color(0xFF0B111E) else Color.White
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { NotificationPermissionHelper.openNotificationAccessSettings(context) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Permissions", fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { showClearHistoryDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Clear History", fontSize = 11.5.sp, color = themeColors.danger)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Supported Messaging Apps
                        Text(
                            text = "Supported Messaging Apps:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("WhatsApp", "SMS / RCS", "Telegram", "Messenger", "Gmail").forEach { app ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = themeColors.surface,
                                    border = BorderStroke(1.dp, themeColors.borderSubtle)
                                ) {
                                    Text(
                                        text = app,
                                        fontSize = 10.sp,
                                        color = themeColors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Number of Detected Links & Clear Action
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Captured Links: ${detectedNotificationLinks.size}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.textPrimary
                            )
                            if (detectedNotificationLinks.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearCapturedLinks,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = themeColors.danger,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Clear Links",
                                        fontSize = 11.sp,
                                        color = themeColors.danger,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Recently Detected Links List
                        if (detectedNotificationLinks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                detectedNotificationLinks.take(3).forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = themeColors.surface,
                                        border = BorderStroke(1.dp, themeColors.borderSubtle),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = themeColors.accentCyan.copy(alpha = 0.12f)
                                                    ) {
                                                        Text(
                                                            text = item.sourceApp,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = themeColors.accentCyan,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = item.formattedTime,
                                                        fontSize = 10.sp,
                                                        color = themeColors.textMuted
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = item.url,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = themeColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            IconButton(
                                                onClick = { onAnalyseCapturedLink(item.url) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bolt,
                                                    contentDescription = "Analyse",
                                                    tint = themeColors.accentCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No links intercepted yet. Incoming links with URLs will appear here automatically.",
                                fontSize = 11.sp,
                                color = themeColors.textMuted
                            )
                        }
                    }
                }

                // 4. Privacy, FAQ & About Navigation Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Privacy & System Information",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = themeColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        SettingNavRow(
                            icon = Icons.Default.Flag,
                            title = "My Suspicious Link Reports ($myReportsCount)",
                            onClick = onNavigateToReports
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = themeColors.borderSubtle)

                        SettingNavRow(
                            icon = Icons.Default.PrivacyTip,
                            title = "Privacy & Monitoring Dashboard",
                            onClick = onNavigateToPrivacy
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = themeColors.borderSubtle)

                        SettingNavRow(
                            icon = Icons.Default.HelpOutline,
                            title = "Security Help & Threat FAQ",
                            onClick = onNavigateToFaq
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = themeColors.borderSubtle)

                        SettingNavRow(
                            icon = Icons.Default.Info,
                            title = "About LinkSafe AI",
                            onClick = onNavigateToAbout
                        )
                    }
                }

                // 5. App Version & Engine Information Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.success.copy(alpha = 0.12f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = themeColors.success,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "LinkSafe AI Edition",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Linear SVM (ONNX) • pirocheto/phishing-url-detection",
                                    fontSize = 12.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = themeColors.surface,
                            border = BorderStroke(1.dp, themeColors.border)
                        ) {
                            Text(
                                text = "v1.0.0 Pro",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.accentCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 6. Sign Out Button
                CyberOutlinedButton(
                    text = "Sign Out from Device",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    textColor = themeColors.danger,
                    borderColor = themeColors.danger.copy(alpha = 0.5f),
                    onClick = { showLogoutDialog = true }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}


@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val themeColors = CyberTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = themeColors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = themeColors.textSecondary,
                lineHeight = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = themeColors.accentCyan,
                uncheckedThumbColor = themeColors.textMuted,
                uncheckedTrackColor = themeColors.surface
            )
        )
    }
}

@Composable
private fun SettingNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = themeColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = themeColors.textPrimary
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = themeColors.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
