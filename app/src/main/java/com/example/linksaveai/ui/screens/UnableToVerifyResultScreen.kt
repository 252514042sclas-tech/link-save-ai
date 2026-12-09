package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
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
fun UnableToVerifyResultScreen(
    linkItem: LinkItem,
    onToggleSave: (LinkItem) -> Unit = {},
    onViewDetails: () -> Unit = {},
    onReportLink: (LinkItem) -> Unit = {},
    onHome: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    val amberWarning = themeColors.warning
    val confPercent = (linkItem.confidence * 100).toInt()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Verification Status",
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

                // Hero Glowing Warning Indicator
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = amberWarning.copy(alpha = if (themeColors.isDark) 0.12f else 0.10f),
                        border = BorderStroke(1.dp, amberWarning.copy(alpha = 0.35f)),
                        modifier = Modifier.size(106.dp)
                    ) {}

                    Surface(
                        shape = CircleShape,
                        color = themeColors.card,
                        border = BorderStroke(2.dp, amberWarning),
                        modifier = Modifier.size(80.dp),
                        shadowElevation = if (!themeColors.isDark) 8.dp else 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Unable to verify",
                                tint = amberWarning,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }

                val isOnionOrUnsupported = linkItem.url.contains(".onion", ignoreCase = true) ||
                    linkItem.details.contains("Unable to Fully Verify", ignoreCase = true) ||
                    linkItem.detectionMethod.contains("Offline", ignoreCase = true)

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = amberWarning.copy(alpha = if (themeColors.isDark) 0.16f else 0.12f),
                    border = BorderStroke(1.dp, amberWarning.copy(alpha = 0.5f))
                ) {
                    val badgeLabel = when {
                        isOnionOrUnsupported -> "UNABLE TO FULLY VERIFY • OFFLINE CHECK"
                        linkItem.hasVerifiedConfidence -> "UNABLE TO VERIFY • INCONCLUSIVE (${confPercent}%)"
                        else -> "UNABLE TO VERIFY • INCONCLUSIVE"
                    }
                    Text(
                        text = badgeLabel,
                        color = amberWarning,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = if (isOnionOrUnsupported) "Unable to Fully Verify" else "Safety Could Not Be Verified",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "The URL could not be definitively validated as safe or suspicious. Exercise caution before opening.",
                    fontSize = 13.sp,
                    color = themeColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                // URL Display Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = themeColors.surface,
                    border = BorderStroke(1.dp, amberWarning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = linkItem.url,
                        fontSize = 13.sp,
                        color = themeColors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        fontWeight = FontWeight.Medium
                    )
                }

                ScanMetadataCard(linkItem = linkItem, accentColor = amberWarning)
                UrlCharacteristicsCard(linkItem = linkItem)
                ModelExplanationAndActionsCard(linkItem = linkItem, accentColor = amberWarning)

                // Bottom Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberButton(
                        text = "Report Suspicious Link",
                        onClick = { onReportLink(linkItem) },
                        icon = Icons.Default.Flag,
                        containerColor = amberWarning,
                        contentColor = Color.White
                    )

                    CyberOutlinedButton(
                        text = "View Forensic Scan Details",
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
                            text = if (linkItem.isSaved) "In Vault" else "Save Review",
                            onClick = { onToggleSave(linkItem) },
                            icon = if (linkItem.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            textColor = themeColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        CyberOutlinedButton(
                            text = "Dashboard",
                            onClick = onHome,
                            icon = Icons.Default.Home,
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
