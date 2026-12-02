package com.example.linksaveai.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.linksaveai.data.SecurityAlert
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.NotificationPermissionHelper

@Composable
fun SecurityAlertsScreen(
    alerts: List<SecurityAlert> = emptyList(),
    unreadCount: Int = 0,
    isUserMonitoringEnabled: Boolean = true,
    lastMonitoringActivity: String? = null,
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    onAlertClick: (SecurityAlert) -> Unit = {},
    onMarkAsRead: (String) -> Unit = {},
    onMarkAllAsRead: () -> Unit = {},
    onClearAllAlerts: () -> Unit = {},
    onNavigateToNotificationSetup: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isNotificationAccessGranted by remember {
        mutableStateOf(NotificationPermissionHelper.isNotificationAccessGranted(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotificationAccessGranted = NotificationPermissionHelper.isNotificationAccessGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var selectedFilter by remember { mutableStateOf("All Alerts") }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val themeColors = CyberTheme.colors

    val filterOptions = listOf(
        "All Alerts",
        "High Risk",
        "Suspicious Links",
        "Spam Messages"
    )

    val filteredAlerts = remember(alerts, selectedFilter) {
        when (selectedFilter) {
            "High Risk" -> alerts.filter { it.isHighRisk }
            "Suspicious Links" -> alerts.filter { it.isSuspiciousLink }
            "Spam Messages" -> alerts.filter { it.isSpamMessage }
            else -> alerts
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = themeColors.cardElevated,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = themeColors.danger,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Clear All Alerts?",
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently clear all security alert records? Newly intercepted threats will continue to trigger fresh alerts.",
                    color = themeColors.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearAllAlerts()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.danger),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = themeColors.textSecondary)
                }
            }
        )
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(themeColors.surface)
                                .border(1.dp, themeColors.border, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Security Alerts",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = themeColors.textPrimary
                            )
                            if (unreadCount > 0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = themeColors.danger,
                                    modifier = Modifier.size(8.dp)
                                ) {}
                            }
                        }
                        Text(
                            text = if (unreadCount > 0) "$unreadCount Unread Threats" else "All Detected Threats Inspected",
                            fontSize = 12.sp,
                            color = if (unreadCount > 0) themeColors.accentCyan else themeColors.textSecondary
                        )
                    }
                }

                // Top Actions
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllAsRead,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Mark All Read",
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Mark Read",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.accentCyan
                            )
                        }
                    }

                    if (alerts.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearConfirmDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear All Alerts",
                                tint = themeColors.textMuted
                            )
                        }
                    }
                }
            }

            // Overview Summary Badge Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(themeColors.card)
                    .border(1.dp, themeColors.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (unreadCount > 0) themeColors.danger.copy(alpha = 0.15f) else themeColors.success.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, if (unreadCount > 0) themeColors.danger else themeColors.success),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (unreadCount > 0) Icons.Default.NotificationsActive else Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (unreadCount > 0) themeColors.danger else themeColors.success,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        val effectiveActive = isNotificationAccessGranted && isUserMonitoringEnabled
                        Text(
                            text = when {
                                !isNotificationAccessGranted -> "PERMISSION REQUIRED"
                                !isUserMonitoringEnabled -> "MONITORING PAUSED"
                                unreadCount > 0 -> "REAL-TIME THREAT RADAR"
                                else -> "MONITORING ACTIVE"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                !effectiveActive -> themeColors.warning
                                unreadCount > 0 -> themeColors.danger
                                else -> themeColors.success
                            },
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${alerts.size} alerts • ${lastMonitoringActivity ?: "URLs only (OTPs excluded)"}",
                            fontSize = 11.sp,
                            color = themeColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = themeColors.surface,
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Text(
                        text = "${alerts.count { it.isHighRisk }} HIGH RISK",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.danger,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Notification Monitoring Activation Banner (shown when permission is disabled)
            if (!isNotificationAccessGranted) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.warning.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, themeColors.warning.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.warning.copy(alpha = 0.15f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = themeColors.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notification Monitoring Inactive",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.warning
                                )
                                Text(
                                    text = "Grant notification access to automatically intercept phishing links in WhatsApp & SMS.",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    NotificationPermissionHelper.openNotificationAccessSettings(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeColors.warning),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(
                                    text = "Enable Notification Access",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }

            // Filter Tabs Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterOptions) { filter ->
                    val selected = selectedFilter == filter
                    val count = when (filter) {
                        "High Risk" -> alerts.count { it.isHighRisk }
                        "Suspicious Links" -> alerts.count { it.isSuspiciousLink }
                        "Spam Messages" -> alerts.count { it.isSpamMessage }
                        else -> alerts.size
                    }

                    val chipBg by animateColorAsState(
                        targetValue = if (selected) themeColors.accentCyan.copy(alpha = 0.16f) else themeColors.surface,
                        label = "chipBg"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (selected) themeColors.accentCyan else themeColors.border,
                        label = "chipBorder"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) themeColors.accentCyan else themeColors.textSecondary,
                        label = "textColor"
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = chipBg,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, chipBorder),
                        modifier = Modifier.clickable { selectedFilter = filter }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = filter,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) themeColors.accentCyan.copy(alpha = 0.25f) else themeColors.borderSubtle
                            ) {
                                Text(
                                    text = count.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Alerts Content List
            if (filteredAlerts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.surface,
                                border = BorderStroke(1.5.dp, themeColors.accentCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = if (alerts.isEmpty()) "No Security Alerts" else "No Matching Alerts",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = if (alerts.isEmpty()) {
                                    "Your device has not intercepted any malicious links or spam threats. When suspicious URLs are detected in notifications or scans, they will appear here immediately."
                                } else {
                                    "No alerts currently match the \"$selectedFilter\" filter. Select \"All Alerts\" to inspect all records."
                                },
                                fontSize = 12.5.sp,
                                color = themeColors.textSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)
                ) {
                    items(filteredAlerts, key = { it.id }) { alert ->
                        SecurityAlertCard(
                            alert = alert,
                            onClick = {
                                onMarkAsRead(alert.id)
                                onAlertClick(alert)
                            },
                            onMarkRead = { onMarkAsRead(alert.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityAlertCard(
    alert: SecurityAlert,
    onClick: () -> Unit,
    onMarkRead: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isHigh = alert.isHighRisk
    val riskColor = when (alert.riskLevel.lowercase()) {
        "high" -> themeColors.danger
        "medium" -> themeColors.warning
        else -> themeColors.accentCyan
    }

    val sourceIcon = when {
        alert.sourceApp.contains("WhatsApp", ignoreCase = true) -> Icons.AutoMirrored.Filled.Chat
        alert.sourceApp.contains("SMS", ignoreCase = true) -> Icons.Default.Sms
        alert.sourceApp.contains("Telegram", ignoreCase = true) -> Icons.AutoMirrored.Filled.Send
        else -> Icons.Default.Radar
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!alert.isRead) themeColors.cardElevated else themeColors.card
        ),
        border = BorderStroke(
            width = if (!alert.isRead) 1.5.dp else 1.dp,
            color = if (!alert.isRead) riskColor.copy(alpha = 0.5f) else themeColors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header: Source, Risk Level, Unread Status Dot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = themeColors.surface,
                        border = BorderStroke(1.dp, themeColors.borderSubtle)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = sourceIcon,
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = alert.sourceApp,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = riskColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, riskColor.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${alert.riskLevel.uppercase()} RISK",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = riskColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!alert.isRead) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = themeColors.danger.copy(alpha = 0.15f),
                            border = BorderStroke(0.5.dp, themeColors.danger)
                        ) {
                            Text(
                                text = "UNREAD",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = themeColors.danger,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Text(
                            text = "READ",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = themeColors.textMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Details",
                        tint = themeColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Detected URL / Domain
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = riskColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isHigh) Icons.Default.Warning else Icons.Default.Shield,
                            contentDescription = null,
                            tint = riskColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.domain.ifBlank { alert.detectedUrl },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = alert.detectedUrl,
                        fontSize = 11.sp,
                        color = themeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Message Preview snippet (when available, e.g. from SMS / WhatsApp)
            if (alert.originalMessage.isNotBlank() && !alert.originalMessage.equals(alert.detectedUrl, ignoreCase = true)) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = themeColors.surface,
                    border = BorderStroke(1.dp, themeColors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${alert.originalMessage}\"",
                        fontSize = 11.sp,
                        color = themeColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer: Timestamp & Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = themeColors.textMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = alert.timestamp,
                        fontSize = 10.5.sp,
                        color = themeColors.textMuted
                    )
                }

                if (!alert.isRead) {
                    Text(
                        text = "Mark read",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.accentCyan,
                        modifier = Modifier
                            .clickable(onClick = onMarkRead)
                            .padding(4.dp)
                    )
                }
            }
        }
    }
}
