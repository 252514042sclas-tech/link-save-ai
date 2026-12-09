package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.linksaveai.data.CapturedLinkStorage
import com.example.linksaveai.data.MonitoringPreferences
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.NotificationPermissionHelper
import com.example.linksaveai.util.UrlExtractor

@Composable
fun NotificationMonitoringSetupScreen(
    onBack: () -> Unit,
    onOpenIncomingLinks: (() -> Unit)? = null
) {
    val themeColors = CyberTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()

    var isPermissionGranted by remember {
        mutableStateOf(NotificationPermissionHelper.isNotificationAccessGranted(context))
    }
    var capturedLinksCount by remember {
        mutableStateOf(CapturedLinkStorage.getCapturedLinks(context).size)
    }
    var isMonitoringEnabled by remember {
        mutableStateOf(MonitoringPreferences.isMonitoringEnabled(context))
    }
    var appToggleStates by remember {
        mutableStateOf(
            MonitoringPreferences.MONITORED_APP_CATEGORIES.associate { cat ->
                cat.key to MonitoringPreferences.isAppCategoryEnabled(cat.key, context)
            }
        )
    }
    var customServerUrl by remember {
        mutableStateOf(MonitoringPreferences.getCustomServerHttpsUrl(context) ?: "")
    }
    var serverSavedMessage by remember { mutableStateOf<String?>(null) }

    // Refresh permission status whenever screen resumes (e.g. returning from Android Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isPermissionGranted = NotificationPermissionHelper.isNotificationAccessGranted(context)
                capturedLinksCount = CapturedLinkStorage.getCapturedLinks(context).size
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Notification Link Defense",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Hero Icon & Heading
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = themeColors.card,
                        border = BorderStroke(2.dp, themeColors.accentCyan),
                        modifier = Modifier.size(76.dp),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Automatic URL Interception",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = themeColors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "LinkSafe AI automatically detects web links inside incoming WhatsApp, SMS, and chat notifications so you never have to copy-paste.",
                        fontSize = 13.sp,
                        color = themeColors.textSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }

                // 2. Dynamic Permission Status Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPermissionGranted) themeColors.success.copy(alpha = 0.08f) else themeColors.warning.copy(alpha = 0.08f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isPermissionGranted) themeColors.success.copy(alpha = 0.4f) else themeColors.warning.copy(alpha = 0.4f)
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
                            color = if (isPermissionGranted) themeColors.success.copy(alpha = 0.15f) else themeColors.warning.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPermissionGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (isPermissionGranted) themeColors.success else themeColors.warning,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPermissionGranted) "Notification Access: ENABLED" else "Notification Access: DISABLED",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isPermissionGranted) themeColors.success else themeColors.warning
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isPermissionGranted)
                                    "LinkSafe AI is actively monitoring incoming notifications. Intercepted: $capturedLinksCount link(s)."
                                else
                                    "Tap the button below to enable notification listener access in Android Settings.",
                                fontSize = 12.sp,
                                color = themeColors.textSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // 3. Why Notification Access is Needed (Privacy First)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "How It Works & Privacy Guarantees",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = themeColors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        PrivacyPointItem(
                            icon = Icons.Default.Link,
                            title = "Only URLs are Extracted",
                            description = "Only web links (http:// and https://) are read. Private chat text, messages, photos, and contacts are completely ignored."
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PrivacyPointItem(
                            icon = Icons.Default.PhonelinkLock,
                            title = "On-Device Privacy Filtering",
                            description = "Notification message bodies are filtered on-device and discarded. Only extracted HTTP/HTTPS URLs, source app name, and timestamp are synced to your LinkSafe AI backend."
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PrivacyPointItem(
                            icon = Icons.Default.Block,
                            title = "Zero Auto-Execution",
                            description = "Detected links are never automatically opened. They are queued safely for you to analyse with our ML model."
                        )
                    }
                }

                // 4. Master Monitoring Toggle & Select Apps to Monitor
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Notification Monitoring",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Turn monitoring ON/OFF at any time without revoking permission.",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                            Switch(
                                checked = isMonitoringEnabled,
                                onCheckedChange = { enabled ->
                                    isMonitoringEnabled = enabled
                                    MonitoringPreferences.setMonitoringEnabled(enabled, context)
                                }
                            )
                        }

                        HorizontalDivider(color = themeColors.borderSubtle)

                        Text(
                            text = "Select Apps to Monitor",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "Choose which apps LinkSafe AI may inspect for HTTP/HTTPS URLs:",
                            fontSize = 11.sp,
                            color = themeColors.textSecondary
                        )

                        MonitoringPreferences.MONITORED_APP_CATEGORIES.forEach { category ->
                            val enabled = appToggleStates[category.key] ?: true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = category.description,
                                        fontSize = 11.sp,
                                        color = themeColors.textMuted
                                    )
                                }
                                Checkbox(
                                    checked = enabled,
                                    onCheckedChange = { checked ->
                                        appToggleStates = appToggleStates + (category.key to checked)
                                        MonitoringPreferences.setAppCategoryEnabled(category.key, checked, context)
                                    }
                                )
                            }
                        }
                    }
                }

                // 5. Optional HTTPS Server Endpoint Configuration
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Production HTTPS API Server (Optional)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "Leave blank for local XAMPP development endpoints, or enter your production https:// URL.",
                            fontSize = 11.sp,
                            color = themeColors.textSecondary
                        )
                        OutlinedTextField(
                            value = customServerUrl,
                            onValueChange = {
                                customServerUrl = it
                                serverSavedMessage = null
                            },
                            placeholder = { Text("https://api.example.com/linksafe_api/", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clean = customServerUrl.trim()
                                    if (clean.isNotEmpty() && !clean.startsWith("https://", ignoreCase = true)) {
                                        serverSavedMessage = "Production endpoint must use HTTPS."
                                    } else {
                                        MonitoringPreferences.setCustomServerHttpsUrl(clean.ifBlank { null }, context)
                                        serverSavedMessage = if (clean.isBlank()) "Reset to default local endpoints." else "HTTPS server saved."
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Save Endpoint", fontSize = 12.sp)
                            }
                            if (onOpenIncomingLinks != null) {
                                OutlinedButton(
                                    onClick = onOpenIncomingLinks,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Open Incoming Links", fontSize = 12.sp)
                                }
                            }
                        }
                        if (serverSavedMessage != null) {
                            Text(
                                text = serverSavedMessage!!,
                                fontSize = 11.sp,
                                color = if (serverSavedMessage!!.contains("must use HTTPS")) themeColors.danger else themeColors.success
                            )
                        }
                    }
                }

                // 5. Setup Step Instructions
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Setup Instructions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = themeColors.accentCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StepItem("1", "Tap 'Open Notification Access Settings' below.")
                        StepItem("2", "In the Android system list, find 'LinkSafe AI'.")
                        StepItem("3", "Toggle the switch to Allow notification access.")
                        StepItem("4", "Return to LinkSafe AI; the status will turn green immediately.")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 6. Action Button
                CyberButton(
                    text = if (isPermissionGranted) "Manage Notification Settings" else "Enable Notification Access",
                    onClick = {
                        NotificationPermissionHelper.openNotificationAccessSettings(context)
                    },
                    icon = Icons.Default.Settings,
                    useGradient = true
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PrivacyPointItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    val themeColors = CyberTheme.colors
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = themeColors.surface,
            border = BorderStroke(1.dp, themeColors.borderSubtle),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = themeColors.accentCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = themeColors.textPrimary
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = themeColors.textSecondary,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun StepItem(step: String, text: String) {
    val themeColors = CyberTheme.colors
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = themeColors.accentCyan.copy(alpha = 0.15f),
            modifier = Modifier.size(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = step,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.accentCyan
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = themeColors.textSecondary,
            lineHeight = 16.sp
        )
    }
}
