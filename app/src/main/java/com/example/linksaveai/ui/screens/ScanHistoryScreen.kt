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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.components.HistoryItemCard
import com.example.linksaveai.ui.theme.*

@Composable
fun ScanHistoryScreen(
    history: List<LinkItem> = emptyList(),
    selectedFilter: String = "All",
    onFilterChange: (String) -> Unit = {},
    isLoading: Boolean = false,
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    onItemClick: (LinkItem) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val themeColors = CyberTheme.colors

    val filteredList = remember(history, selectedFilter, searchQuery) {
        history.filter { item ->
            val matchesFilter = when (selectedFilter) {
                "Safe" -> item.status.equals("Safe", ignoreCase = true)
                "Suspicious" -> item.status.equals("Suspicious", ignoreCase = true) || item.status.equals("Phishing", ignoreCase = true)
                "Unable to Verify" -> item.status.equals("Unable to Verify", ignoreCase = true)
                else -> true
            }
            val query = searchQuery.trim()
            val matchesSearch = query.isBlank() ||
                item.url.contains(query, ignoreCase = true) ||
                item.domain.contains(query, ignoreCase = true) ||
                item.status.contains(query, ignoreCase = true) ||
                item.details.contains(query, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = themeColors.cardElevated,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Clear Scan History?",
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently clear all scan records from the database? This action cannot be undone.",
                    color = themeColors.textSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.danger),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold, color = Color.White)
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
                title = "Threat Scan Activity",
                onBack = if (showBackButton) onBack else null,
                actions = {
                    if (history.isNotEmpty()) {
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
                                contentDescription = "Clear History",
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
                // Search Input Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search by domain, URL, or status...",
                            color = themeColors.textMuted,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = themeColors.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = themeColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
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

                Spacer(modifier = Modifier.height(12.dp))

                // Cyber Filter Pills (All, Safe, Suspicious, Unable to Verify)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Safe", "Suspicious", "Unable to Verify").forEach { filter ->
                        val isSelected = selectedFilter.equals(filter, ignoreCase = true)
                        val activeColor = when (filter) {
                            "Safe" -> themeColors.success
                            "Suspicious" -> themeColors.danger
                            "Unable to Verify" -> themeColors.warning
                            else -> themeColors.accentCyan
                        }
                        val activeBg = if (isSelected) activeColor else themeColors.surface
                        val activeText = if (isSelected) {
                            if (themeColors.isDark && filter == "All") CyberDark else Color.White
                        } else themeColors.textSecondary

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = activeBg,
                            border = BorderStroke(1.dp, if (isSelected) activeColor else themeColors.border),
                            modifier = Modifier.clickable { onFilterChange(filter) }
                        ) {
                            Text(
                                text = if (filter == "Unable to Verify") "Unverified" else filter,
                                color = activeText,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = themeColors.accentCyan)
                    }
                } else if (filteredList.isEmpty()) {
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
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = themeColors.textMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (history.isEmpty()) "No scan logs recorded yet" else "No matching results found",
                                color = themeColors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (history.isEmpty()) "Scans will automatically appear here once analyzed." else "Try clearing your search query or switching filters.",
                                color = themeColors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredList) { item ->
                            HistoryItemCard(item = item, onClick = { onItemClick(item) })
                        }
                    }
                }
            }
        }
    }
}
