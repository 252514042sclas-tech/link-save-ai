package com.example.linksaveai.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun WeeklySecurityReportScreen(
    history: List<LinkItem>,
    onBack: () -> Unit,
    onItemClick: (LinkItem) -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    val isDark = themeColors.isDark
    var selectedFilter by remember { mutableStateOf("7 Days") }
    val filterTabs = listOf("7 Days", "30 Days", "All-Time")

    // Derive deterministic report data from the single scan-history source
    val reportData = remember(history, selectedFilter) {
        computePeriodScanReport(history, selectedFilter)
    }
    val maxCount = reportData.buckets.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    CyberBackground {
        Scaffold(
            topBar = {
                CyberTopAppBar(
                    title = when (selectedFilter) {
                        "30 Days" -> "Monthly Security Report"
                        "All-Time" -> "All-Time Security Report"
                        else -> "Weekly Security Report"
                    },
                    onBack = onBack
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                // 1. Timeframe Filter Selector Tabs
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (isDark) Color(0xFF091220) else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tabBg)
                                    .clickable { selectedFilter = tab }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tabColor
                                )
                            }
                        }
                    }
                }

                // 2. Clean Rate Hero Card
                item {
                    val cleanRate = reportData.cleanRate
                    val (postureTitle, postureColor) = when {
                        cleanRate >= 90 -> "EXCELLENT POSTURE" to Color(0xFF10B981)
                        cleanRate >= 70 -> "MODERATE POSTURE" to Color(0xFFF59E0B)
                        else -> "ELEVATED RISK" to Color(0xFFEF4444)
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (!isDark) 4.dp else 0.dp, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
                        )
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "SECURITY CLEAN RATE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = themeColors.textMuted
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "$cleanRate%",
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = postureColor
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = postureColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                    border = BorderStroke(1.dp, postureColor.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = postureTitle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = postureColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = reportData.subtitle,
                                fontSize = 12.sp,
                                color = themeColors.textSecondary
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0),
                                thickness = 0.8.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Memory,
                                        contentDescription = null,
                                        tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Linear SVM (ONNX) + Heuristics",
                                        fontSize = 11.sp,
                                        color = themeColors.textSecondary
                                    )
                                }

                                Text(
                                    text = "${reportData.totalScans} links evaluated",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = themeColors.textPrimary
                                )
                            }
                        }
                    }
                }

                // 3. Four-Metric Statistics Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReportMetricTile(
                                modifier = Modifier.weight(1f),
                                label = "Total Scanned",
                                count = reportData.totalScans,
                                icon = Icons.Default.AllInclusive,
                                tint = if (isDark) CyanAccent else Color(0xFF0284C7),
                                isDark = isDark
                            )
                            ReportMetricTile(
                                modifier = Modifier.weight(1f),
                                label = "Safe & Clean",
                                count = reportData.safeScans,
                                icon = Icons.Default.CheckCircle,
                                tint = Color(0xFF10B981),
                                isDark = isDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReportMetricTile(
                                modifier = Modifier.weight(1f),
                                label = "Threats Flagged",
                                count = reportData.suspiciousScans,
                                icon = Icons.Default.Warning,
                                tint = Color(0xFFEF4444),
                                isDark = isDark
                            )
                            ReportMetricTile(
                                modifier = Modifier.weight(1f),
                                label = "Unable to Verify",
                                count = reportData.unverifiedScans,
                                icon = Icons.AutoMirrored.Filled.Help,
                                tint = Color(0xFFF59E0B),
                                isDark = isDark
                            )
                        }
                    }
                }

                // 4. Daily / Interval Activity Bar Chart
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (!isDark) 3.dp else 0.dp, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
                        )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Scanning Volume & Distribution",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = "Activity aggregated per time slice",
                                        fontSize = 11.sp,
                                        color = themeColors.textSecondary
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDark) Color(0xFF15263F) else Color(0xFFF1F5F9)
                                ) {
                                    Text(
                                        text = "Max: $maxCount / bucket",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) CyanAccent else Color(0xFF0284C7),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Interactive Vertical Bar Chart
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                reportData.buckets.forEach { (label, count) ->
                                    val fraction = if (maxCount > 0) {
                                        (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                                    } else 0.08f

                                    val animatedHeight by animateFloatAsState(
                                        targetValue = fraction,
                                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                                        label = "detailedBarHeight_$label"
                                    )

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (count > 0) count.toString() else "-",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (count > 0) themeColors.textPrimary else themeColors.textMuted
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Canvas(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .height(84.dp)
                                        ) {
                                            val barWidth = size.width
                                            val totalBarHeight = size.height
                                            val fillHeight = totalBarHeight * animatedHeight

                                            // Track
                                            drawRoundRect(
                                                color = if (isDark) Color(0xFF16253D) else Color(0xFFE2E8F0),
                                                size = Size(barWidth, totalBarHeight),
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                            )

                                            // Fill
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

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Text(
                                            text = label,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = themeColors.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Breakdown Summary Legend
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = if (isDark) Color(0xFF091220) else Color(0xFFF8FAFC),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF10B981)))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(text = "Safe: ${reportData.safeScans}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(text = "Threats: ${reportData.suspiciousScans}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(text = "Unverified: ${reportData.unverifiedScans}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                                }
                            }
                        }
                    }
                }

                // 5. Scanned Links in Selected Period
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Scanned Links in this Period",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "${reportData.items.size} links",
                            fontSize = 12.sp,
                            color = themeColors.textMuted
                        )
                    }
                }

                if (reportData.items.isEmpty()) {
                    item {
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
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = themeColors.textMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No scan records found for $selectedFilter",
                                    fontSize = 13.sp,
                                    color = themeColors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(reportData.items) { item ->
                        ReportLinkItemCard(
                            item = item,
                            isDark = isDark,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricTile(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    isDark: Boolean
) {
    val themeColors = CyberTheme.colors
    Card(
        modifier = modifier.shadow(if (!isDark) 2.dp else 0.dp, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E3352) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = if (isDark) 0.16f else 0.12f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = count.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    color = themeColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReportLinkItemCard(
    item: LinkItem,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val (statusColor, statusBg, iconVector) = when {
        item.isSafe -> Triple(
            Color(0xFF10B981),
            Color(0xFF10B981).copy(alpha = if (isDark) 0.16f else 0.12f),
            Icons.Default.CheckCircle
        )
        item.isSuspicious -> Triple(
            Color(0xFFEF4444),
            Color(0xFFEF4444).copy(alpha = if (isDark) 0.16f else 0.12f),
            Icons.Default.Warning
        )
        else -> Triple(
            Color(0xFFF59E0B),
            Color(0xFFF59E0B).copy(alpha = if (isDark) 0.16f else 0.12f),
            Icons.AutoMirrored.Filled.Help
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0E1A2E) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1A2B45) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = statusBg,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.url,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.timestamp,
                    fontSize = 10.sp,
                    color = themeColors.textMuted
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusBg
            ) {
                Text(
                    text = item.status,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = themeColors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
