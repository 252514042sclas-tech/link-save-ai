package com.example.linksaveai.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.SecurityAlert
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.NotificationPermissionHelper
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThreatRadarScreen(
    radarStatus: String = "Active",
    isNotificationAccessGranted: Boolean = false,
    detectedLinks: List<CapturedLinkItem> = emptyList(),
    recentDetections: List<LinkItem> = emptyList(),
    securityAlerts: List<SecurityAlert> = emptyList(),
    onCheckNotificationAccess: () -> Unit = {},
    onSimulateTest: () -> Unit = {},
    onItemClick: (LinkItem) -> Unit = {},
    onBack: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh permission when user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onCheckNotificationAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Rotating sweep animation
    val infiniteTransition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val isInactive = !isNotificationAccessGranted
    val effectiveStatus = if (isInactive) "Inactive" else radarStatus
    val statusColor = when (effectiveStatus.lowercase()) {
        "active" -> themeColors.success
        "monitoring" -> themeColors.accentCyan
        else -> themeColors.warning
    }

    val totalScanned = recentDetections.size
    val threatsBlocked = computeUniqueBlockedThreatsCount(recentDetections, securityAlerts)
    val safeVerified = recentDetections.count { it.isSafe }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Autonomous Threat Radar",
                onBack = onBack,
                actions = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = statusColor,
                                modifier = Modifier.size(6.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = effectiveStatus.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                // 1. Interactive Sweeping Radar Hero Visualizer
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (!themeColors.isDark) 3.dp else 0.dp, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val maxRadius = size.minDimension / 2f

                                    // Outer Concentric Rings
                                    val rings = listOf(0.25f, 0.50f, 0.75f, 1.0f)
                                    rings.forEach { factor ->
                                        drawCircle(
                                            color = statusColor.copy(alpha = if (factor == 1.0f) 0.35f else 0.18f),
                                            radius = maxRadius * factor,
                                            center = center,
                                            style = Stroke(width = if (factor == 1.0f) 1.5.dp.toPx() else 1.dp.toPx())
                                        )
                                    }

                                    // Crosshair Coordinates
                                    drawLine(
                                        color = statusColor.copy(alpha = 0.25f),
                                        start = Offset(center.x, center.y - maxRadius),
                                        end = Offset(center.x, center.y + maxRadius),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawLine(
                                        color = statusColor.copy(alpha = 0.25f),
                                        start = Offset(center.x - maxRadius, center.y),
                                        end = Offset(center.x + maxRadius, center.y),
                                        strokeWidth = 1.dp.toPx()
                                    )

                                    // Rotating Sweep Beam (when Active or Monitoring)
                                    if (!isInactive) {
                                        val rad = Math.toRadians(sweepAngle.toDouble())
                                        val beamEndX = center.x + (maxRadius * cos(rad)).toFloat()
                                        val beamEndY = center.y + (maxRadius * sin(rad)).toFloat()

                                        drawLine(
                                            brush = Brush.linearGradient(
                                                colors = listOf(statusColor, statusColor.copy(alpha = 0.05f)),
                                                start = center,
                                                end = Offset(beamEndX, beamEndY)
                                            ),
                                            start = center,
                                            end = Offset(beamEndX, beamEndY),
                                            strokeWidth = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )

                                        // Blips on radar representing detected threats / targets
                                        val blipAngles = listOf(45.0, 130.0, 220.0, 310.0)
                                        val blipDistances = listOf(0.40f, 0.65f, 0.85f, 0.55f)
                                        blipAngles.forEachIndexed { i, angle ->
                                            val bRad = Math.toRadians(angle)
                                            val bx = center.x + (maxRadius * blipDistances[i] * cos(bRad)).toFloat()
                                            val by = center.y + (maxRadius * blipDistances[i] * sin(bRad)).toFloat()

                                            // Draw target blip
                                            drawCircle(
                                                color = if (i % 2 == 0) themeColors.danger else themeColors.accentCyan,
                                                radius = 3.5.dp.toPx(),
                                                center = Offset(bx, by)
                                            )
                                        }
                                    }

                                    // Core Radar Hub
                                    drawCircle(
                                        color = statusColor,
                                        radius = 6.dp.toPx(),
                                        center = center
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = when (effectiveStatus.lowercase()) {
                                    "active" -> "REAL-TIME MONITORING ARMED"
                                    "monitoring" -> "ANALYZING INTERCEPTED PAYLOAD"
                                    else -> "RADAR LISTENER INACTIVE"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor,
                                letterSpacing = 1.2.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (isInactive) {
                                    "Notification Listener is currently disabled. Continuous threat radar cannot intercept links from messages without notification permission."
                                } else {
                                    "Autonomous threat interception actively tokenizes incoming URLs across WhatsApp, SMS, and Telegram to neutralize zero-day phishing before click."
                                },
                                fontSize = 11.5.sp,
                                color = themeColors.textSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // 2. Permission Call-to-Action Card (if Inactive)
                if (isInactive) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = themeColors.warning.copy(alpha = 0.12f)),
                            border = BorderStroke(1.5.dp, themeColors.warning.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = themeColors.warning,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Permission Action Required",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = themeColors.textPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "To allow the Threat Radar to intercept phishing links automatically in the background, grant Notification Access in Android Settings.",
                                    fontSize = 12.sp,
                                    color = themeColors.textSecondary,
                                    lineHeight = 17.sp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                CyberButton(
                                    text = "Enable Notification Access",
                                    onClick = {
                                        NotificationPermissionHelper.openNotificationAccessSettings(context)
                                    },
                                    icon = Icons.Default.Security,
                                    containerColor = themeColors.warning,
                                    contentColor = Color.Black
                                )
                            }
                        }
                    }
                }

                // 3. Telemetry KPI Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = themeColors.card,
                            border = BorderStroke(1.dp, themeColors.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${totalScanned + detectedLinks.size}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Total Intercepted",
                                    fontSize = 10.5.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = themeColors.card,
                            border = BorderStroke(1.dp, themeColors.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$threatsBlocked",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = themeColors.danger
                                )
                                Text(
                                    text = "Threats Blocked",
                                    fontSize = 10.5.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = themeColors.card,
                            border = BorderStroke(1.dp, themeColors.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$safeVerified",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = themeColors.success
                                )
                                Text(
                                    text = "Safe Verified",
                                    fontSize = 10.5.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }
                    }
                }

                // 4. Monitored Channels Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Hub,
                                    contentDescription = null,
                                    tint = themeColors.accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Monitored Ingestion Channels",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = themeColors.textPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val channels = listOf("WhatsApp", "SMS / RCS", "Telegram", "Email", "Clipboard", "Android Share")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                channels.take(3).forEach { ch ->
                                    ChannelChip(ch, themeColors.accentCyan, Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                channels.drop(3).forEach { ch ->
                                    ChannelChip(ch, themeColors.accentCyan, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 5. Test Radar Interception Simulation Button
                item {
                    CyberOutlinedButton(
                        text = "Simulate Phishing Interception Test",
                        onClick = onSimulateTest,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 6. Recent Radar Detections Feed
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Radar Analysis Feed",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "${recentDetections.size} Genuine Scans",
                            fontSize = 11.sp,
                            color = themeColors.textSecondary
                        )
                    }
                }

                if (recentDetections.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = themeColors.surface,
                            border = BorderStroke(1.dp, themeColors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    tint = themeColors.textMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No Detections Yet",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "URLs analyzed by the Linear SVM ONNX model or intercepted from messages will stream into this feed automatically.",
                                    fontSize = 11.5.sp,
                                    color = themeColors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(recentDetections.take(15)) { item ->
                        val isSafe = item.isSafe
                        val isThreat = item.isThreat
                        val badgeColor = when {
                            isSafe -> themeColors.success
                            isThreat -> themeColors.danger
                            else -> themeColors.warning
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = themeColors.card,
                            border = BorderStroke(1.dp, themeColors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onItemClick(item) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = badgeColor.copy(alpha = 0.14f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isSafe) Icons.Default.Shield else Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(
                                            text = item.domain.ifBlank { item.url },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = themeColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (item.isHttps) "HTTPS SSL" else "INSECURE HTTP",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (item.isHttps) themeColors.success else themeColors.warning
                                            )
                                            Text(
                                                text = " • ${item.timestamp}",
                                                fontSize = 9.5.sp,
                                                color = themeColors.textSecondary
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.12f),
                                    border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = item.status.uppercase(),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelChip(name: String, tint: Color, modifier: Modifier = Modifier) {
    val themeColors = CyberTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = themeColors.surface,
        border = BorderStroke(1.dp, themeColors.borderSubtle),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
        ) {
            Text(
                text = name,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = themeColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Counts unique threat URLs across scan history and security alerts so detections
 * recorded in both lists are never double-counted.
 */
internal fun computeUniqueBlockedThreatsCount(
    recentDetections: List<LinkItem>,
    securityAlerts: List<SecurityAlert>
): Int {
    return buildSet {
        recentDetections.filter { it.isThreat }.forEach { item ->
            val key = item.url.trim().trimEnd('/').lowercase()
            if (key.isNotBlank()) add(key)
        }
        securityAlerts.filter { it.isSuspiciousLink }.forEach { alert ->
            val key = alert.detectedUrl.trim().trimEnd('/').lowercase()
            if (key.isNotBlank()) add(key) else add("alert:${alert.id}")
        }
    }.size
}
