package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.components.ModelExplanationAndActionsCard
import com.example.linksaveai.ui.components.ScanMetadataCard
import com.example.linksaveai.ui.components.UrlCharacteristicsCard
import com.example.linksaveai.ui.theme.*

@Composable
fun SuspiciousResultScreen(
    linkItem: LinkItem,
    onToggleSave: (LinkItem) -> Unit = {},
    onViewDetails: () -> Unit = {},
    onReportLink: (LinkItem) -> Unit = {},
    onHome: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    val themeColor = themeColors.danger
    val confPercent = (linkItem.confidence * 100).toInt()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = if (linkItem.isMalicious) "Malicious Threat Confirmed" else "Suspicious Threat Detected",
                onBack = onHome
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(2.dp))

                // Hero Glowing Danger Badge
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = themeColor.copy(alpha = if (themeColors.isDark) 0.12f else 0.10f),
                        border = BorderStroke(1.dp, themeColor.copy(alpha = 0.4f)),
                        modifier = Modifier.size(106.dp)
                    ) {}

                    Surface(
                        shape = CircleShape,
                        color = themeColors.card,
                        border = BorderStroke(2.dp, themeColor),
                        modifier = Modifier.size(80.dp),
                        shadowElevation = if (!themeColors.isDark) 8.dp else 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Threat Detected",
                                tint = themeColor,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = themeColor.copy(alpha = if (themeColors.isDark) 0.15f else 0.12f),
                    border = BorderStroke(1.dp, themeColor.copy(alpha = 0.5f))
                ) {
                    val badgeLabel = when {
                        linkItem.isMalicious && linkItem.hasVerifiedConfidence -> "MALICIOUS • CONFIRMED THREAT (${confPercent}%)"
                        linkItem.isMalicious -> "MALICIOUS • CONFIRMED THREAT"
                        linkItem.hasVerifiedConfidence -> "SUSPICIOUS • LINEAR SVM ${confPercent}% CONFIDENCE"
                        else -> "SUSPICIOUS • UNUSUAL / RISKY INDICATORS"
                    }
                    Text(
                        text = badgeLabel,
                        color = themeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = if (linkItem.isMalicious) "Confirmed Malicious Link" else "Suspicious Link Detected",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                // URL display
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = themeColors.surface,
                    border = BorderStroke(1.dp, themeColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = linkItem.url,
                        fontSize = 13.sp,
                        color = themeColor,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        fontWeight = FontWeight.Medium
                    )
                }

                ScanMetadataCard(linkItem = linkItem, accentColor = themeColor)
                UrlCharacteristicsCard(linkItem = linkItem)
                ModelExplanationAndActionsCard(linkItem = linkItem, accentColor = themeColor)

                // Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberButton(
                        text = "Report Suspicious Link",
                        onClick = { onReportLink(linkItem) },
                        icon = Icons.Default.Flag,
                        containerColor = themeColor,
                        contentColor = Color.White
                    )

                    CyberOutlinedButton(
                        text = "View Deep Forensic Report",
                        onClick = onViewDetails,
                        icon = Icons.Default.Assessment,
                        textColor = themeColors.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CyberOutlinedButton(
                            text = if (linkItem.isSaved) "In Vault" else "Save Evidence",
                            onClick = { onToggleSave(linkItem) },
                            icon = if (linkItem.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            textColor = themeColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        CyberOutlinedButton(
                            text = "Dashboard",
                            onClick = onHome,
                            icon = Icons.Default.Shield,
                            textColor = themeColors.accentCyan,
                            borderColor = themeColors.border,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
