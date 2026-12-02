package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberCard
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.NotificationPermissionHelper

@Composable
fun PrivacyDataScreen(
    isNotificationAccessGranted: Boolean = false,
    isUserMonitoringEnabled: Boolean = true,
    latestCapturedLink: CapturedLinkItem? = null,
    lastMonitoringActivity: String? = null,
    onToggleMonitoring: (Boolean) -> Unit = {},
    onClearCapturedLinks: () -> Unit = {},
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    val themeColors = CyberTheme.colors
    var showDialog by remember { mutableStateOf(false) }
    var clearedNotice by remember { mutableStateOf(false) }

    val effectiveActive = isNotificationAccessGranted && isUserMonitoringEnabled
    val monitoringLabel = when {
        !isNotificationAccessGranted -> "OFF (Permission Not Granted)"
        !isUserMonitoringEnabled -> "OFF (Paused by User)"
        else -> "ON (Active)"
    }
    val monitoringColor = if (effectiveActive) themeColors.success else themeColors.warning

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clear Scan History",
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textPrimary,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to delete all stored scan logs and captured link records? This action cannot be undone.",
                    color = themeColors.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        onClearCapturedLinks()
                        showDialog = false
                        clearedNotice = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.danger),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Delete All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel", color = themeColors.textSecondary)
                }
            }
        )
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Privacy & Monitoring",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Live Monitoring & Permission Status Card
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = monitoringColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, monitoringColor),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (effectiveActive) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                        contentDescription = null,
                                        tint = monitoringColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PRIVACY & MONITORING STATUS",
                                    color = themeColors.accentCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = monitoringLabel,
                                    color = monitoringColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = themeColors.borderSubtle)

                        InfoRow(
                            label = "Android Notification Access",
                            value = if (isNotificationAccessGranted) "Granted" else "Not Granted",
                            valueColor = if (isNotificationAccessGranted) themeColors.success else themeColors.warning
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Link Monitoring Switch",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = if (isNotificationAccessGranted) {
                                        "Turn OFF anytime to pause automatic URL checks"
                                    } else {
                                        "Requires Notification Access permission first"
                                    },
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                            Switch(
                                checked = isUserMonitoringEnabled && isNotificationAccessGranted,
                                enabled = isNotificationAccessGranted,
                                onCheckedChange = { onToggleMonitoring(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = themeColors.accentCyan
                                )
                            )
                        }

                        InfoRow(
                            label = "Last Captured URL",
                            value = latestCapturedLink?.url ?: "None captured",
                            valueColor = if (latestCapturedLink != null) themeColors.accentCyan else themeColors.textMuted
                        )

                        InfoRow(
                            label = "Last Monitoring Activity",
                            value = lastMonitoringActivity ?: "No activity recorded yet",
                            valueColor = themeColors.textPrimary
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        CyberButton(
                            text = if (isNotificationAccessGranted) "Manage Android Permission" else "Grant Notification Access",
                            icon = Icons.Default.AdminPanelSettings,
                            useGradient = !isNotificationAccessGranted,
                            containerColor = if (isNotificationAccessGranted) themeColors.cardElevated else themeColors.accentCyan,
                            contentColor = if (isNotificationAccessGranted) themeColors.textPrimary else Color.White,
                            onClick = {
                                NotificationPermissionHelper.openNotificationAccessSettings(context)
                            }
                        )
                    }
                }

                if (clearedNotice) {
                    Surface(
                        color = themeColors.successContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, themeColors.success),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "All scan history and captured link records have been cleared.",
                            color = themeColors.textPrimary,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // 2. Privacy & Data Collection Information Card
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "WHAT DATA IS COLLECTED & WHY",
                            color = themeColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        HorizontalDivider(color = themeColors.borderSubtle)

                        PrivacyBullet(
                            title = "URLs Only — No Message Bodies",
                            description = "When monitoring is enabled, LinkSafe AI extracts only HTTP/HTTPS URLs and the source app name. Full SMS or WhatsApp message text is never saved.",
                            themeColors = themeColors
                        )
                        PrivacyBullet(
                            title = "OTPs & Passwords Excluded",
                            description = "Notifications containing OTPs, 2FA verification codes, PINs, or password alerts are automatically skipped and never captured.",
                            themeColors = themeColors
                        )
                        PrivacyBullet(
                            title = "Why Scan Data Is Stored",
                            description = "Scanned URLs, verdicts, and timestamps are stored under your account so you can review Scan History, Weekly Reports, and AI explanations.",
                            themeColors = themeColors
                        )
                    }
                }

                // 3. Data Deletion Information & Clear Controls
                CyberCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = themeColors.card
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "DATA DELETION CONTROLS",
                            color = themeColors.danger,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Clearing Scan History removes your saved scan records from the MySQL backend and clears cached captured URLs on this device. Submitted threat reports remain separate under My Reports.",
                            fontSize = 12.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 17.sp
                        )

                        CyberOutlinedButton(
                            text = "Clear Scan History",
                            onClick = { showDialog = true },
                            icon = Icons.Default.DeleteForever,
                            color = themeColors.danger,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color) {
    val themeColors = CyberTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = themeColors.textSecondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 190.dp)
        )
    }
}

@Composable
private fun PrivacyBullet(title: String, description: String, themeColors: CyberPalette) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = themeColors.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = description, fontSize = 12.sp, color = themeColors.textSecondary, lineHeight = 17.sp)
    }
}
