package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun IncomingLinksScreen(
    items: List<CapturedLinkItem>,
    pendingCount: Int,
    isLoading: Boolean,
    scanningItemKey: String?,
    isPermissionGranted: Boolean,
    isMonitoringEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onScanItem: (CapturedLinkItem) -> Unit,
    onSaveItem: (CapturedLinkItem) -> Unit,
    onDeleteItem: (CapturedLinkItem) -> Unit,
    onClearAll: () -> Unit,
    onOpenMonitoringSetup: () -> Unit,
    onToggleMonitoring: (Boolean) -> Unit
) {
    val themeColors = CyberTheme.colors
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var expandedMap by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }

    val filteredItems = remember(items, selectedFilter, searchQuery) {
        items.filter { item ->
            val matchesFilter = when (selectedFilter) {
                "Pending" -> item.status.equals("Pending", ignoreCase = true)
                "Safe" -> item.status.equals("Safe", ignoreCase = true)
                "Suspicious" -> item.status.equals("Suspicious", ignoreCase = true) ||
                    item.status.equals("Malicious", ignoreCase = true)
                else -> true
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.url.contains(q, ignoreCase = true) ||
                item.sourceApp.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Incoming Links",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = themeColors.accentCyan
                        )
                    }
                    IconButton(onClick = onOpenMonitoringSetup) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Monitoring Setup",
                            tint = themeColors.accentCyan
                        )
                    }
                    if (items.isNotEmpty()) {
                        IconButton(onClick = onClearAll) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear All",
                                tint = themeColors.danger
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                // Status & Privacy Banner
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (isPermissionGranted && isMonitoringEnabled) themeColors.success else themeColors.warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = when {
                                                !isPermissionGranted -> "Notification Access Needed"
                                                !isMonitoringEnabled -> "Monitoring Paused"
                                                else -> "Monitoring Active ($pendingCount Pending)"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = themeColors.textPrimary
                                        )
                                        Text(
                                            text = "URLs only • No private chat text stored • Never auto-opened",
                                            fontSize = 11.sp,
                                            color = themeColors.textSecondary
                                        )
                                    }
                                }

                                Switch(
                                    checked = isMonitoringEnabled,
                                    onCheckedChange = onToggleMonitoring,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = themeColors.accentCyan
                                    )
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onOpenMonitoringSetup,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPermissionGranted) "Monitored Apps & Settings" else "Enable Access",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter Chips & Search
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Pending", "Safe", "Suspicious").forEach { filter ->
                                val selected = selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFilter = filter },
                                    label = {
                                        val suffix = if (filter == "Pending" && pendingCount > 0) " ($pendingCount)" else ""
                                        Text("$filter$suffix", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search URL or app (WhatsApp, Instagram...)", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                if (isLoading && items.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = themeColors.accentCyan)
                        }
                    }
                } else if (filteredItems.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = themeColors.card),
                            border = BorderStroke(1.dp, themeColors.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Inbox,
                                    contentDescription = null,
                                    tint = themeColors.accentCyan,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No $selectedFilter Incoming Links",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = themeColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Notifications containing HTTP/HTTPS links from selected apps appear here automatically for on-demand ML scanning.",
                                    fontSize = 12.sp,
                                    color = themeColors.textSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredItems, key = { it.id }) { item ->
                        val isScanningThis = scanningItemKey == item.id
                        val isPending = item.status.equals("Pending", ignoreCase = true)
                        val isSafe = item.status.equals("Safe", ignoreCase = true)
                        val isExpanded = expandedMap[item.id] ?: false

                        val statusColor = when {
                            isPending -> themeColors.accentCyan
                            isSafe -> themeColors.success
                            item.status.equals("Unable to Verify", ignoreCase = true) -> themeColors.warning
                            else -> themeColors.danger
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = themeColors.card),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Top Badges: Status + Source App + Received Time
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = statusColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = item.status,
                                                color = statusColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = themeColors.surface
                                        ) {
                                            Text(
                                                text = item.sourceApp,
                                                color = themeColors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = item.formattedTime,
                                        fontSize = 11.sp,
                                        color = themeColors.textMuted
                                    )
                                }

                                // Selectable URL box (never clickable / never auto-opened)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = themeColors.surface,
                                    border = BorderStroke(1.dp, themeColors.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = item.url,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            color = themeColors.textPrimary,
                                            modifier = Modifier.padding(10.dp),
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Confidence & Explainable Reasoning after Scan
                                if (!isPending) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedMap = expandedMap + (item.id to !isExpanded)
                                            },
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val confText = if (item.confidenceCalibrated && (item.confidence ?: 0f) > 0f) {
                                                "Linear SVM: ${((item.confidence ?: 0f) * 100f).roundToInt()}% confidence"
                                            } else {
                                                item.detectionMethod ?: "Linear SVM (ONNX)"
                                            }
                                            Text(
                                                text = confText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor
                                            )
                                            Text(
                                                text = if (isExpanded) "Hide Why ▲" else "Why? (${item.xaiReasons.size}) ▼",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = themeColors.accentCyan
                                            )
                                        }

                                        if (!item.explanation.isNullOrBlank()) {
                                            Text(
                                                text = item.explanation,
                                                fontSize = 12.sp,
                                                color = themeColors.textSecondary,
                                                lineHeight = 16.sp
                                            )
                                        }

                                        if ((isExpanded || item.xaiReasons.isNotEmpty()) && item.xaiReasons.isNotEmpty()) {
                                            val displayedReasons = if (isExpanded) item.xaiReasons else item.xaiReasons.take(2)
                                            displayedReasons.forEach { reason ->
                                                Row(verticalAlignment = Alignment.Top) {
                                                    Icon(
                                                        imageVector = if (isSafe) Icons.Default.CheckCircle else Icons.Default.Warning,
                                                        contentDescription = null,
                                                        tint = if (isSafe) themeColors.success else themeColors.warning,
                                                        modifier = Modifier
                                                            .padding(top = 2.dp)
                                                            .size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = reason,
                                                        fontSize = 11.sp,
                                                        color = themeColors.textSecondary,
                                                        lineHeight = 15.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Scan / Save / Delete Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onScanItem(item) },
                                        enabled = !isScanningThis,
                                        modifier = Modifier.weight(1.2f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = themeColors.accentCyan)
                                    ) {
                                        if (isScanningThis) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isPending) "Scan" else "Re-Scan",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onSaveItem(item) },
                                        enabled = item.remoteId != null,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.isSaved) Icons.Default.BookmarkAdded else Icons.Default.BookmarkBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (item.isSaved) "Saved" else "Save", fontSize = 12.sp)
                                    }

                                    IconButton(
                                        onClick = { onDeleteItem(item) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .align(Alignment.CenterVertically)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = themeColors.danger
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
}
