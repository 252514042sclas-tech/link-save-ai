package com.example.linksaveai.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.MessageScanResponseDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun UrlScannerScreen(
    initialUrl: String = "",
    initialMode: String = "url", // "url" or "message"
    onModeConsumed: () -> Unit = {},
    onBack: () -> Unit = {},
    onStartScan: (String) -> Unit = {},
    recentScans: List<LinkItem> = emptyList(),
    messageScanResult: MessageScanResponseDto? = null,
    isMessageScanning: Boolean = false,
    messageScanError: String? = null,
    onScanMessage: (String) -> Unit = {},
    onClearMessageScan: () -> Unit = {},
    onInspectUrlResult: (LinkItem) -> Unit = {},
    onReportUrl: (LinkItem) -> Unit = {}
) {
    var selectedMode by remember { mutableStateOf(initialMode) }
    LaunchedEffect(initialMode) {
        if (initialMode == "message" || initialMode == "url") {
            selectedMode = initialMode
            onModeConsumed()
        }
    }

    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var messageText by remember { mutableStateOf("") }
    var msgValidationError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val themeColors = CyberTheme.colors

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radarScale"
    )

    fun validateAndScan() {
        val trimmed = urlText.trim()
        if (trimmed.isBlank()) {
            validationError = "Please enter or paste a URL to inspect."
            return
        }
        if (!trimmed.contains(".") || trimmed.length < 4) {
            validationError = "Please enter a valid web domain or URL (e.g. example.com or https://...)"
            return
        }
        validationError = null
        focusManager.clearFocus()
        onStartScan(trimmed)
    }

    CyberBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CyberTopAppBar(
                title = if (selectedMode == "message") "Message & Link Scanner" else "Autonomous URL Scanner",
                onBack = onBack
            )

            // Mode Switcher Pill (URL Scanner vs Message Scanner)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .background(
                        color = themeColors.card,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScannerModeTab(
                    label = "URL Scanner",
                    icon = Icons.Default.Language,
                    selected = selectedMode == "url",
                    onClick = { selectedMode = "url" },
                    modifier = Modifier.weight(1f)
                )
                ScannerModeTab(
                    label = "Message Scanner",
                    icon = Icons.Default.Sms,
                    selected = selectedMode == "message",
                    onClick = { selectedMode = "message" },
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedMode == "url") {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        // Hero Scanner Radar Badge
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.08f else 0.12f),
                                border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(pulseScale)
                            ) {}

                            Surface(
                                shape = CircleShape,
                                color = themeColors.card,
                                border = BorderStroke(2.dp, themeColors.accentCyan),
                                modifier = Modifier.size(68.dp),
                                shadowElevation = if (!themeColors.isDark) 6.dp else 4.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Radar,
                                        contentDescription = "Radar",
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Inspect Any Web Link",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Paste or enter any web address to execute pre-trained Linear SVM (ONNX) AI inference, domain structure evaluation, and SSL/TLS verification.",
                            fontSize = 13.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = urlText,
                            onValueChange = {
                                urlText = it
                                if (validationError != null) validationError = null
                            },
                            isError = validationError != null,
                            placeholder = { Text("https://example.com/login", color = themeColors.textMuted) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = themeColors.accentCyan
                                )
                            },
                            trailingIcon = {
                                if (urlText.isNotEmpty()) {
                                    IconButton(onClick = {
                                        urlText = ""
                                        validationError = null
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear",
                                            tint = themeColors.textSecondary
                                        )
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()
                                            if (!clip.isNullOrBlank()) {
                                                urlText = clip.trim()
                                                validationError = null
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = null,
                                            tint = themeColors.accentCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "PASTE",
                                            color = themeColors.accentCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = themeColors.accentCyan,
                                unfocusedBorderColor = themeColors.border,
                                focusedTextColor = themeColors.textPrimary,
                                unfocusedTextColor = themeColors.textPrimary,
                                focusedContainerColor = themeColors.inputContainer,
                                unfocusedContainerColor = themeColors.inputContainer
                            )
                        )

                        if (validationError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = themeColors.danger,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = validationError!!,
                                    color = themeColors.danger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (recentScans.isNotEmpty()) {
                            Text(
                                text = "Recent Scans (Tap to re-populate):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                recentScans.take(3).forEach { scan ->
                                    SampleTestChip(
                                        label = scan.domain.take(18).ifBlank { scan.url.take(18) },
                                        sample = scan.url
                                    ) {
                                        urlText = it
                                        validationError = null
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = themeColors.card),
                            border = BorderStroke(1.dp, themeColors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Automated Checks Performed:",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                InspectionCheckItem(Icons.Default.VerifiedUser, "Domain Structure & Compound TLD Verification")
                                InspectionCheckItem(Icons.Default.Lock, "TLS/SSL Certificate & Encryption Evaluation")
                                InspectionCheckItem(Icons.Default.Security, "Linear SVM ONNX Phishing Threat Classification")
                                InspectionCheckItem(Icons.AutoMirrored.Filled.CallSplit, "Shortener Masking & Homoglyph Spoofing Detection")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CyberOutlinedButton(
                            text = "Clear",
                            onClick = {
                                urlText = ""
                                validationError = null
                            },
                            modifier = Modifier.weight(1f)
                        )

                        CyberButton(
                            text = "Scan Link",
                            onClick = { validateAndScan() },
                            icon = Icons.Default.Search,
                            enabled = urlText.isNotBlank(),
                            useGradient = true,
                            modifier = Modifier.weight(1.5f)
                        )
                    }
                }
            } else {
                // ─── FEATURE 1: MESSAGE SCANNER (SMS / WhatsApp text analysis) ───
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Scan SMS or WhatsApp Message",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "Paste a suspicious message below. LinkSafe AI extracts all HTTP/HTTPS links, routes each URL through the Linear SVM (ONNX) model, and checks message wording separately.",
                        fontSize = 12.5.sp,
                        color = themeColors.textSecondary,
                        lineHeight = 17.5.sp
                    )

                    // Privacy Guarantee Chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = themeColors.accentCyan.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Privacy protected: Message text is inspected in memory only and is never stored on our servers.",
                                fontSize = 11.sp,
                                color = themeColors.textSecondary,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = {
                            messageText = it
                            if (msgValidationError != null) msgValidationError = null
                        },
                        placeholder = {
                            Text(
                                "Paste suspicious SMS or WhatsApp text here...\nExample: Urgent: Your bank account is suspended. Verify at http://...",
                                color = themeColors.textMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = themeColors.accentCyan,
                            unfocusedBorderColor = themeColors.border,
                            focusedTextColor = themeColors.textPrimary,
                            unfocusedTextColor = themeColors.textPrimary,
                            focusedContainerColor = themeColors.inputContainer,
                            unfocusedContainerColor = themeColors.inputContainer
                        )
                    )

                    if (msgValidationError != null || messageScanError != null) {
                        Text(
                            text = msgValidationError ?: messageScanError ?: "",
                            color = themeColors.danger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CyberOutlinedButton(
                            text = "Paste",
                            icon = Icons.Default.ContentPaste,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()
                                if (!clip.isNullOrBlank()) {
                                    messageText = clip.trim()
                                    msgValidationError = null
                                } else {
                                    msgValidationError = "Clipboard is empty."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CyberOutlinedButton(
                            text = "Clear",
                            icon = Icons.Default.Close,
                            onClick = {
                                messageText = ""
                                msgValidationError = null
                                onClearMessageScan()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    CyberButton(
                        text = if (isMessageScanning) "Analyzing Message & URLs..." else "Scan Message",
                        icon = Icons.Default.Security,
                        enabled = messageText.isNotBlank() && !isMessageScanning,
                        useGradient = true,
                        onClick = {
                            if (messageText.isBlank()) {
                                msgValidationError = "Please paste message text to scan."
                            } else {
                                msgValidationError = null
                                focusManager.clearFocus()
                                onScanMessage(messageText)
                            }
                        }
                    )

                    if (isMessageScanning) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = themeColors.accentCyan, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Extracting URLs & running Linear SVM ONNX...", fontSize = 12.5.sp, color = themeColors.textSecondary)
                        }
                    }

                    // Message Scan Results
                    if (messageScanResult != null && !isMessageScanning) {
                        MessageScanResultsSection(
                            result = messageScanResult,
                            onInspectUrlResult = onInspectUrlResult,
                            onReportUrl = onReportUrl
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerModeTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val bg = if (selected) themeColors.accentCyan else Color.Transparent
    val fg = if (selected) {
        if (themeColors.isDark) CyberDark else Color.White
    } else themeColors.textSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MessageScanResultsSection(
    result: MessageScanResponseDto,
    onInspectUrlResult: (LinkItem) -> Unit,
    onReportUrl: (LinkItem) -> Unit
) {
    val themeColors = CyberTheme.colors
    val overallColor = when {
        result.overallStatus.equals("Safe", true) -> themeColors.success
        result.overallStatus.equals("Suspicious", true) -> themeColors.danger
        else -> themeColors.warning
    }

    // 1. Overall Assessment Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, overallColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Overall Assessment",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = themeColors.textPrimary
                )
                CyberBadge(status = result.overallStatus)
            }
            Text(
                text = "Extracted ${result.extractedUrlsCount} HTTP/HTTPS URL(s) • Message indicator level: ${result.messageRiskLevel}",
                fontSize = 12.sp,
                color = themeColors.textSecondary
            )
        }
    }

    // 2. Extracted URLs (Linear SVM ONNX Predictions)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Extracted URLs (Linear SVM ONNX)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = themeColors.textPrimary
            )

            if (result.urlResults.isEmpty()) {
                Text(
                    text = "No HTTP or HTTPS links were detected in this message.",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary
                )
            } else {
                result.urlResults.forEach { dto ->
                    val linkItem = dto.toLinkItem()
                    val statusColor = when {
                        linkItem.isSafe -> themeColors.success
                        linkItem.isSuspicious -> themeColors.danger
                        else -> themeColors.warning
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = themeColors.surface,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = linkItem.domain.ifBlank { linkItem.url },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = themeColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CyberBadge(status = linkItem.status)
                            }
                            Text(
                                text = linkItem.url,
                                fontSize = 11.5.sp,
                                color = themeColors.accentCyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val confNote = if (linkItem.hasVerifiedConfidence) {
                                " • ${(linkItem.confidence * 100).toInt()}% confidence"
                            } else ""
                            Text(
                                text = "${linkItem.detectionMethod}$confNote",
                                fontSize = 11.sp,
                                color = themeColors.textMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onInspectUrlResult(linkItem) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text("Inspect Details", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { onReportUrl(linkItem) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text("Report URL", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = themeColors.warning)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Message-Level Scam Indicators (Separate from URL ML Predictions)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Message Wording Indicators",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = themeColors.textPrimary
                )
                Text(
                    text = "Risk: ${result.messageRiskLevel}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (result.messageRiskLevel) {
                        "High" -> themeColors.danger
                        "Medium" -> themeColors.warning
                        else -> themeColors.success
                    }
                )
            }

            if (result.messageWarnings.isEmpty()) {
                Text(
                    text = "No multi-signal scam phrasing patterns detected in message text.",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary
                )
            } else {
                result.messageWarnings.forEach { warning ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = themeColors.surface,
                        border = BorderStroke(1.dp, themeColors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${warning.category} (${warning.severity})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (warning.severity == "High") themeColors.danger else themeColors.warning
                            )
                            Text(text = warning.indicator, fontSize = 11.sp, color = themeColors.accentCyan)
                            Text(text = warning.detail, fontSize = 11.5.sp, color = themeColors.textSecondary, lineHeight = 16.sp)
                        }
                    }
                }
            }
        }
    }

    // 4. Safety Recommendations
    if (result.recommendations.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = themeColors.card),
            border = BorderStroke(1.dp, themeColors.border)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Safety Recommendations",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = themeColors.textPrimary
                )
                result.recommendations.forEach { rec ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = overallColor,
                            modifier = Modifier
                                .size(15.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = rec, fontSize = 12.sp, color = themeColors.textSecondary, lineHeight = 17.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SampleTestChip(
    label: String,
    sample: String,
    onClick: (String) -> Unit
) {
    val themeColors = CyberTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = themeColors.surface,
        border = BorderStroke(1.dp, themeColors.border),
        modifier = Modifier.clickable { onClick(sample) }
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = themeColors.textSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun InspectionCheckItem(icon: ImageVector, label: String) {
    val themeColors = CyberTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = themeColors.accentCyan,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = themeColors.textSecondary
        )
    }
}
