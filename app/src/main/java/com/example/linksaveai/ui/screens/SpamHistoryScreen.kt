package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.SpamRecord
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun SpamHistoryScreen(
    spamRecords: List<SpamRecord> = emptyList(),
    isLoading: Boolean = false,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onClearSpamHistory: () -> Unit = {},
    onItemClick: (SpamRecord) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedThreatFilter by remember { mutableStateOf("All") }
    var showClearDialog by remember { mutableStateOf(false) }
    val themeColors = CyberTheme.colors

    val filteredRecords = remember(spamRecords, searchQuery, selectedThreatFilter) {
        spamRecords.filter { record ->
            val matchesThreat = selectedThreatFilter == "All" ||
                record.threatLevel.equals(selectedThreatFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesSearch = q.isBlank() ||
                record.detectedUrl.contains(q, ignoreCase = true) ||
                record.domain.contains(q, ignoreCase = true) ||
                record.originalMessage.contains(q, ignoreCase = true) ||
                record.sourceApp.contains(q, ignoreCase = true) ||
                record.status.contains(q, ignoreCase = true)
            matchesThreat && matchesSearch
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = themeColors.cardElevated,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Clear Spam History?",
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to remove all locally stored spam detection logs?",
                    color = themeColors.textSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearSpamHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.danger),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Clear", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = themeColors.textSecondary)
                }
            }
        )
    }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            CyberTopAppBar(
                title = "Spam History",
                onBack = if (showBackButton) onBack else null,
                actions = {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = themeColors.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, themeColors.danger.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${spamRecords.size} THREATS",
                            color = themeColors.danger,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (spamRecords.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(themeColors.surface)
                                .border(1.dp, themeColors.border, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Clear Spam History",
                                tint = themeColors.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search spam URLs, messages, or apps...",
                            color = themeColors.textMuted,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = themeColors.accentCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = themeColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = themeColors.accentCyan,
                        unfocusedBorderColor = themeColors.border,
                        focusedTextColor = themeColors.textPrimary,
                        unfocusedTextColor = themeColors.textPrimary,
                        focusedContainerColor = themeColors.inputContainer,
                        unfocusedContainerColor = themeColors.inputContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Threat Level Filter Pills (All, High, Medium, Low)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "High", "Medium", "Low").forEach { level ->
                        val isSelected = selectedThreatFilter.equals(level, ignoreCase = true)
                        val activeColor = when (level) {
                            "High" -> themeColors.danger
                            "Medium" -> themeColors.warning
                            "Low" -> themeColors.accentCyan
                            else -> themeColors.danger
                        }
                        val activeBg = if (isSelected) activeColor else themeColors.surface
                        val activeText = if (isSelected) Color.White else themeColors.textSecondary

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = activeBg,
                            border = BorderStroke(1.dp, if (isSelected) activeColor else themeColors.border),
                            modifier = Modifier.clickable { selectedThreatFilter = level }
                        ) {
                            Text(
                                text = level,
                                color = activeText,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isLoading && spamRecords.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = themeColors.accentCyan)
                    }
                } else if (filteredRecords.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = themeColors.success
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (spamRecords.isEmpty()) "No spam or phishing detected" else "No matching threats",
                                color = themeColors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (spamRecords.isEmpty()) {
                                    "Detected spam messages and phishing URLs will be permanently logged here."
                                } else {
                                    "Try clearing your search query or switching threat level filters."
                                },
                                color = themeColors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredRecords, key = { it.id + it.detectedUrl }) { record ->
                            SpamHistoryCard(
                                record = record,
                                onClick = { onItemClick(record) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpamHistoryCard(
    record: SpamRecord,
    onClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val threatColor = when (record.threatLevel.lowercase()) {
        "high" -> themeColors.danger
        "medium" -> themeColors.warning
        else -> themeColors.accentCyan
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, threatColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = threatColor.copy(alpha = if (themeColors.isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, threatColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Spam Alert",
                            tint = threatColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = threatColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${record.threatLevel.uppercase()} RISK",
                                color = threatColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = themeColors.surface
                        ) {
                            Text(
                                text = record.sourceApp,
                                color = themeColors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = record.domain.ifBlank { record.detectedUrl },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "View Details",
                    tint = themeColors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Original Message or Detected URL
            if (record.originalMessage.isNotBlank() && !record.originalMessage.equals(record.detectedUrl, ignoreCase = true)) {
                Text(
                    text = record.originalMessage,
                    fontSize = 12.sp,
                    color = themeColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            Text(
                text = record.detectedUrl,
                fontSize = 12.sp,
                color = threatColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.timestamp,
                    fontSize = 11.sp,
                    color = themeColors.textMuted
                )

                Text(
                    text = record.status,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = threatColor
                )
            }
        }
    }
}
