package com.example.linksaveai.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.text.font.FontFamily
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
import com.example.linksaveai.util.UrlExtractor
import kotlin.math.roundToInt

private val SCAN_SOURCES = listOf("Manual", "SMS", "WhatsApp", "Telegram", "Instagram", "Chrome", "Email")

@Composable
fun UrlScannerScreen(
    initialUrl: String = "",
    scanSource: String = "Manual",
    initialMode: String = "url", // "url" or "message"
    onModeConsumed: () -> Unit = {},
    onBack: () -> Unit = {},
    onStartScan: (String) -> Unit = {},
    onStartScanWithSource: (String, String) -> Unit = { url, _ -> onStartScan(url) },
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

    var selectedSource by remember(scanSource) {
        mutableStateOf(scanSource.takeIf { it.isNotBlank() } ?: "Manual")
    }
    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var messageText by remember { mutableStateOf("") }
    var msgValidationError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val themeColors = CyberTheme.colors

    val urlInputDetection = remember(urlText) {
        UrlExtractor.detectScannerInput(urlText)
    }
    val isPastedMessageInUrlBox = remember(urlText, urlInputDetection) {
        val trimmed = urlText.trim()
        trimmed.any { it.isWhitespace() } && urlInputDetection.kind == UrlExtractor.ScannerInputKind.MESSAGE
    }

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

    fun switchToMessageAndScan(rawMessage: String) {
        messageText = rawMessage.trim()
        msgValidationError = null
        validationError = null
        selectedMode = "message"
        if (selectedSource == "Manual") selectedSource = "SMS"
        focusManager.clearFocus()
        onScanMessage(messageText)
    }

    fun validateAndScan() {
        val raw = urlText.trim()
        if (raw.isBlank()) {
            validationError = "Please enter or paste a URL to inspect."
            return
        }
        if (isPastedMessageInUrlBox && urlInputDetection.detectedUrls.isNotEmpty()) {
            switchToMessageAndScan(raw)
            return
        }
        val normalized = UrlExtractor.normalizeUrl(raw)
        val isSchemeTypo = normalized.startsWith("htp://", true) || normalized.startsWith("htps://", true)
        if (isSchemeTypo || !UrlExtractor.isValidUniversalInput(normalized)) {
            validationError = "Invalid URL. Enter a valid http/https URL, domain, IP, or .onion address."
            return
        }
        validationError = null
        focusManager.clearFocus()
        onStartScanWithSource(normalized, selectedSource)
    }

    CyberBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CyberTopAppBar(
                title = if (selectedMode == "message") "Message & Link Scanner" else "Universal URL Scanner",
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
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                .size(84.dp)
                                .scale(pulseScale)
                        ) {}

                        Surface(
                            shape = CircleShape,
                            color = themeColors.card,
                            border = BorderStroke(2.dp, themeColors.accentCyan),
                            modifier = Modifier.size(62.dp),
                            shadowElevation = if (!themeColors.isDark) 6.dp else 4.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = "Radar",
                                    tint = themeColors.accentCyan,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "Inspect Any Web Link",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Paste or type any URL, .onion address, or shared link for Linear SVM ONNX, SSL/TLS, Redirect & Threat Intelligence checks.",
                            fontSize = 12.5.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 17.5.sp
                        )
                    }

                    // Privacy Guarantee Chip
                    ScannerPrivacyBanner(
                        text = "Links are inspected passively without auto-opening. Redirect parameters and domains are verified safely."
                    )

                    // Source Selector
                    SourceSelectorRow(
                        selectedSource = selectedSource,
                        onSelectSource = { selectedSource = it }
                    )

                    // Large URL / Link Input Field
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = {
                            urlText = it
                            if (validationError != null) validationError = null
                        },
                        isError = validationError != null,
                        placeholder = {
                            Text(
                                "Paste a website URL (e.g. https://example.com/login) or paste an SMS / WhatsApp message...",
                                color = themeColors.textMuted,
                                fontSize = 12.5.sp
                            )
                        },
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
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp, max = 160.dp),
                        shape = RoundedCornerShape(14.dp),
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = themeColors.accentCyan,
                            unfocusedBorderColor = themeColors.border,
                            focusedTextColor = themeColors.textPrimary,
                            unfocusedTextColor = themeColors.textPrimary,
                            focusedContainerColor = themeColors.inputContainer,
                            unfocusedContainerColor = themeColors.inputContainer
                        )
                    )

                    // Smart message auto-detection banner
                    if (isPastedMessageInUrlBox) {
                        val urlCount = urlInputDetection.detectedUrls.size
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = themeColors.primary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, themeColors.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (urlCount > 0) "Message with $urlCount link(s) detected" else "Full message text detected (0 links)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.primary
                                    )
                                    Text(
                                        text = "Switch to Message Scanner to inspect wording & all URLs separately.",
                                        fontSize = 11.sp,
                                        color = themeColors.textSecondary
                                    )
                                }
                                TextButton(onClick = { switchToMessageAndScan(urlText) }) {
                                    Text("Scan Message", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (validationError != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = themeColors.danger,
                                modifier = Modifier.size(15.dp)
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

                    // Paste & Clear Row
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
                                    urlText = clip.trim()
                                    validationError = null
                                } else {
                                    validationError = "Clipboard is empty."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CyberOutlinedButton(
                            text = "Clear",
                            icon = Icons.Default.Close,
                            onClick = {
                                urlText = ""
                                validationError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Prominent Scan Link CTA
                    CyberButton(
                        text = "Scan Link",
                        onClick = { validateAndScan() },
                        icon = Icons.Default.Search,
                        enabled = urlText.isNotBlank(),
                        useGradient = true
                    )

                    // Test Samples Row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Test Samples:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SampleTestChip("Safe URL", "https://www.google.com") {
                                urlText = it; validationError = null
                            }
                            SampleTestChip("Suspicious URL", "http://secure-paypa1-verify.com/login") {
                                urlText = it; validationError = null
                            }
                            SampleTestChip("Redirect Link", "https://portal.example.org/out?redirect=http://evil-phish.xyz/login") {
                                urlText = it; validationError = null
                            }
                            SampleTestChip("Invalid URL", "invalid-link-without-tld") {
                                urlText = it; validationError = null
                            }
                        }
                    }

                    if (recentScans.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Recent Scans (Tap to re-populate):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                recentScans.take(4).forEach { scan ->
                                    SampleTestChip(
                                        label = scan.domain.take(20).ifBlank { scan.url.take(20) },
                                        sample = scan.url
                                    ) {
                                        urlText = it
                                        validationError = null
                                    }
                                }
                            }
                        }
                    }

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
                            Spacer(modifier = Modifier.height(8.dp))
                            InspectionCheckItem(Icons.Default.VerifiedUser, "Domain Structure & Compound TLD Verification")
                            InspectionCheckItem(Icons.Default.Lock, "TLS/SSL Certificate & Encryption Evaluation")
                            InspectionCheckItem(Icons.Default.Security, "Linear SVM ONNX Phishing Threat Classification")
                            InspectionCheckItem(Icons.AutoMirrored.Filled.CallSplit, "Redirect Parameter & Homoglyph Spoofing Analysis")
                            InspectionCheckItem(Icons.Default.Verified, "Threat Intelligence & Risk Score Synthesis")
                        }
                    }
                }
            } else {
                // ─── MESSAGE SCANNER (SMS / WhatsApp / Telegram multi-URL & wording analysis) ───
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(
                            text = "Scan SMS, WhatsApp or Telegram Message",
                            fontSize = 18.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Paste an entire message below. LinkSafe AI extracts every embedded link for individual Linear SVM ONNX inspection and checks message wording separately.",
                            fontSize = 12.5.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 17.5.sp
                        )
                    }

                    ScannerPrivacyBanner(
                        text = "Privacy protected: Complete message text is analyzed in memory only and is never stored on our servers."
                    )

                    SourceSelectorRow(
                        selectedSource = selectedSource,
                        onSelectSource = { selectedSource = it }
                    )

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = {
                            messageText = it
                            if (msgValidationError != null) msgValidationError = null
                        },
                        placeholder = {
                            Text(
                                "Paste suspicious SMS, WhatsApp, or Telegram message...\nExample: URGENT! Verify account at https://example.com or http://...",
                                color = themeColors.textMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 230.dp),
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = themeColors.danger.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, themeColors.danger.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = themeColors.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msgValidationError ?: messageScanError ?: "",
                                    color = themeColors.danger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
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

                    // Test Samples for Message Mode
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Message Test Samples:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SampleTestChip(
                                "Multi-URL SMS",
                                "Check official portal https://www.google.com or verify login immediately at http://secure-paypa1-verify.com/login"
                            ) { messageText = it; msgValidationError = null }
                            SampleTestChip(
                                "WhatsApp Prize Scam",
                                "Congratulations! You have won a free cash reward. Reply with your OTP urgently!"
                            ) { messageText = it; msgValidationError = null }
                            SampleTestChip(
                                "Telegram Link Alert",
                                "[Telegram] Urgent: Confirm wallet recovery at https://example.com within 10 minutes."
                            ) { messageText = it; msgValidationError = null }
                            SampleTestChip(
                                "Clean Text (No URL)",
                                "Hey, let us catch up tomorrow at 4 PM near the main campus."
                            ) { messageText = it; msgValidationError = null }
                        }
                    }

                    // Animated Scanning Progress Indicator
                    if (isMessageScanning) {
                        MessageScanningProgressCard()
                    }

                    // Complete Multi-URL + Wording Results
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
private fun ScannerPrivacyBanner(text: String) {
    val themeColors = CyberTheme.colors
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
                text = text,
                fontSize = 11.sp,
                color = themeColors.textSecondary,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun SourceSelectorRow(
    selectedSource: String,
    onSelectSource: (String) -> Unit
) {
    val themeColors = CyberTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Scan Source:",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = themeColors.textSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SCAN_SOURCES.forEach { source ->
                val isSelected = selectedSource.equals(source, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) themeColors.accentCyan else themeColors.card,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) themeColors.accentCyan else themeColors.border
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectSource(source) }
                ) {
                    Text(
                        text = source,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else themeColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageScanningProgressCard() {
    val themeColors = CyberTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = themeColors.accentCyan,
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Scanning Message & Extracted Links...",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Text(
                    text = "Analyzing wording pressure, normalizing links & running Linear SVM ONNX + Threat Intel",
                    fontSize = 11.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 15.sp
                )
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
        result.overallStatus.equals("Low Risk", true) || result.overallStatus.equals("Safe", true) -> themeColors.success
        result.overallStatus.equals("Suspicious", true) || result.overallStatus.equals("Malicious", true) -> themeColors.danger
        else -> themeColors.warning
    }

    // 1. Overall Security Assessment Card + Reasons for Final Assessment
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
                    text = "Overall Security Assessment",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = themeColors.textPrimary
                )
                CyberBadge(status = result.overallStatus)
            }
            Text(
                text = "Message Risk Level: ${result.messageRiskLevel} • Extracted URLs: ${result.extractedUrlsCount}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = themeColors.textSecondary
            )
            if (!result.assessmentReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = overallColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, overallColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Reason for Final Assessment",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = overallColor
                        )
                        Text(
                            text = result.assessmentReason,
                            fontSize = 12.sp,
                            color = themeColors.textPrimary,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }

    // 2. Extracted URLs (Every extracted URL displays Original URL, Domain, Classification, Risk Score, AI Explanation, Security Findings, Recommended Action)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Extracted URLs (${result.extractedUrlsCount})",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = themeColors.textPrimary
            )

            if (result.urlResults.isEmpty()) {
                Text(
                    text = "No scannable URLs were detected in this message. Wording analysis above evaluates message-only scam indicators without inventing a URL verdict.",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 17.sp
                )
            } else {
                result.urlResults.forEach { dto ->
                    val linkItem = dto.toLinkItem()
                    val statusColor = when {
                        linkItem.isSafe -> themeColors.success
                        linkItem.isMalicious || linkItem.isSuspicious -> themeColors.danger
                        else -> themeColors.warning
                    }
                    val riskPercent = linkItem.riskScore?.let { raw ->
                        (if (raw <= 1f) raw * 100f else raw).roundToInt().coerceIn(0, 100)
                    }
                    val findings = (linkItem.xaiReasons.ifEmpty { linkItem.riskIndicators }).distinct()
                    val recommendedAction = when {
                        linkItem.isSafe -> "Low risk detected. Verify exact domain spelling before entering credentials."
                        linkItem.isMalicious -> "Do NOT open this link or download payloads. Block the sender and report immediately."
                        linkItem.isSuspicious -> "Do NOT open or enter passwords/OTPs. Report and discard this link."
                        else -> "Verification could not confirm safety. Avoid entering sensitive information."
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeColors.surface,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            // Domain + Classification Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = linkItem.domain.ifBlank { linkItem.url },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = themeColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CyberBadge(status = linkItem.status)
                            }

                            // Non-clickable Original URL
                            SelectionContainer {
                                Text(
                                    text = linkItem.url,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    color = themeColors.accentCyan,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Risk Score + Verification Status + Transport
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = statusColor.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (riskPercent != null) "Risk Score: $riskPercent/100" else "Risk Score: N/A",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = (if (linkItem.isHttps) themeColors.success else themeColors.warning).copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (linkItem.isHttps) "HTTPS" else "HTTP",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (linkItem.isHttps) themeColors.success else themeColors.warning,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                if (linkItem.resolvedCharacteristics.hasRedirectParam) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = themeColors.warning.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "Redirect Param",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = themeColors.warning,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            val confNote = if (linkItem.hasVerifiedConfidence) {
                                " (${(linkItem.confidence * 100).toInt()}% confidence)"
                            } else ""
                            Text(
                                text = "ML Prediction: ${linkItem.mlPredictionLabel}$confNote • ${linkItem.verificationStatus}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textPrimary
                            )

                            // AI Explanation
                            Text(
                                text = linkItem.details,
                                fontSize = 11.5.sp,
                                color = themeColors.textSecondary,
                                lineHeight = 16.sp
                            )

                            // Security Findings
                            if (findings.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Security Findings:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.textPrimary
                                    )
                                    findings.take(4).forEach { reason ->
                                        Text(
                                            text = "• $reason",
                                            fontSize = 11.sp,
                                            color = themeColors.textSecondary,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }

                            // Recommended Action
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Recommended Action: $recommendedAction",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor,
                                    lineHeight = 15.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }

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
                    text = "No suspicious wording indicators detected in message text.",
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
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick(sample) }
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
