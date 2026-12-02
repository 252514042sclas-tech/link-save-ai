package com.example.linksaveai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.components.HistoryItemCard
import com.example.linksaveai.ui.components.StatCard
import com.example.linksaveai.ui.theme.*

@Composable
fun HomeDashboardScreen(
    history: List<LinkItem> = emptyList(),
    onScanUrlClicked: (String) -> Unit = {},
    onNavigateToScanner: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSaved: () -> Unit = {},
    onNavigateToTips: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onItemClick: (LinkItem) -> Unit = {}
) {
    HomeScreen(
        history = history,
        onScanUrlClicked = onScanUrlClicked,
        onNavigateToScanner = onNavigateToScanner,
        onNavigateToHistory = onNavigateToHistory,
        onNavigateToSaved = onNavigateToSaved,
        onNavigateToTips = onNavigateToTips,
        onNavigateToSettings = onNavigateToSettings,
        onItemClick = onItemClick
    )
}
