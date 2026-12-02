package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.SecurityReportItemDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberCard
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun ReportLinkScreen(
    initialUrl: String = "",
    scanId: Int? = null,
    isLoading: Boolean = false,
    isReportsLoading: Boolean = false,
    errorMessage: String? = null,
    myReports: List<SecurityReportItemDto> = emptyList(),
    onRefreshReports: () -> Unit = {},
    onBack: () -> Unit,
    onSubmitReport: (String, String, String, Int?, () -> Unit) -> Unit
) {
    val themeColors = CyberTheme.colors
    var selectedTab by remember { mutableStateOf(0) } // 0 = Submit Report, 1 = My Reports
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var selectedCategory by remember { mutableStateOf("Phishing") }
    var description by remember { mutableStateOf("") }
    var submittedSuccess by remember { mutableStateOf(false) }

    val categories = listOf("Phishing", "Malware", "Scam / Fraud", "Lookalike Domain")
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        onRefreshReports()
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Report Suspicious Link",
                onBack = onBack
            )

            // Tab Switcher: Submit Report | My Reports
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .background(themeColors.card, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportTabPill(
                    label = "Submit Report",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                ReportTabPill(
                    label = "My Reports (${myReports.size})",
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        onRefreshReports()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Verification policy banner
                    CyberCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.card,
                                border = BorderStroke(1.dp, themeColors.accentCyan),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Flag,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "VERIFICATION WORKFLOW",
                                    color = themeColors.accentCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Submitted URLs enter review (Status: Submitted). Only authorized security verification can mark a link as Confirmed.",
                                    color = themeColors.textSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    if (submittedSuccess) {
                        CyberCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = themeColors.cardElevated
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = themeColors.success,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = "Report Recorded (Submitted)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Your report has been saved to your account with status \"Submitted\" for review.",
                                    color = themeColors.textSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                CyberButton(
                                    text = "View My Reports",
                                    onClick = {
                                        submittedSuccess = false
                                        selectedTab = 1
                                        onRefreshReports()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    useGradient = true
                                )

                                CyberOutlinedButton(
                                    text = "Submit Another Report",
                                    onClick = {
                                        submittedSuccess = false
                                        urlInput = ""
                                        description = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = themeColors.dangerContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, themeColors.danger),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = themeColors.textPrimary,
                                    modifier = Modifier.padding(12.dp),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // URL Input
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Suspicious URL",
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                placeholder = { Text("https://suspicious-portal.xyz/verify", color = themeColors.textMuted) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Link,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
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
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Next
                                )
                            )
                        }

                        // Reason Category Selection
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Threat Classification",
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.take(2).forEach { cat ->
                                    CategoryChip(
                                        label = cat,
                                        isSelected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.drop(2).forEach { cat ->
                                    CategoryChip(
                                        label = cat,
                                        isSelected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Optional Reason Input
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Report Reason (Optional)",
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                placeholder = { Text("Example: Received via SMS impersonating bank KYC alert...", color = themeColors.textMuted) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                maxLines = 5,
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
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        CyberButton(
                            text = "Submit Threat Report",
                            onClick = {
                                if (urlInput.isNotBlank()) {
                                    focusManager.clearFocus()
                                    onSubmitReport(
                                        urlInput.trim(),
                                        selectedCategory,
                                        description.trim(),
                                        scanId
                                    ) {
                                        submittedSuccess = true
                                    }
                                }
                            },
                            isLoading = isLoading,
                            enabled = urlInput.isNotBlank() && !isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            useGradient = true
                        )

                        CyberOutlinedButton(
                            text = "Cancel",
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // ─── MY REPORTS TAB ──────────────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isReportsLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = themeColors.accentCyan)
                        }
                    } else if (myReports.isEmpty()) {
                        CyberCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = themeColors.textMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No Reports Submitted Yet",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Suspicious URLs you submit appear here with live review status (Submitted, Under Review, Confirmed, or Rejected).",
                                    fontSize = 12.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }
                    } else {
                        myReports.forEach { report ->
                            MyReportCard(report = report)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) themeColors.accentCyan else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                if (themeColors.isDark) CyberDark else Color.White
            } else themeColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) themeColors.accentCyan else themeColors.card,
        border = BorderStroke(1.dp, if (isSelected) themeColors.accentCyan else themeColors.border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) {
                    if (themeColors.isDark) CyberDark else Color.White
                } else themeColors.textPrimary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MyReportCard(report: SecurityReportItemDto) {
    val themeColors = CyberTheme.colors
    val statusColor = when (report.status) {
        "Confirmed" -> themeColors.danger
        "Under Review" -> themeColors.warning
        "Rejected" -> themeColors.textMuted
        else -> themeColors.accentCyan // Submitted
    }

    CyberCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = report.domain.ifBlank { report.url },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = report.status,
                        color = statusColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = report.url,
                fontSize = 12.sp,
                color = themeColors.accentCyan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (report.description.isNotBlank()) {
                Text(
                    text = "Reason: ${report.description}",
                    fontSize = 12.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 16.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = report.reportType,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColors.textMuted
                )
                Text(
                    text = report.formattedTime,
                    fontSize = 11.sp,
                    color = themeColors.textMuted
                )
            }
        }
    }
}
