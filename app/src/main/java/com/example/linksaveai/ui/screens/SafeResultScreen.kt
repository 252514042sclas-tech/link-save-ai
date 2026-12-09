package com.example.linksaveai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
fun SafeResultScreen(
    linkItem: LinkItem,
    onToggleSave: (LinkItem) -> Unit = {},
    onViewDetails: () -> Unit = {},
    onReportLink: (LinkItem) -> Unit = {},
    onHome: () -> Unit = {}
) {
    val context = LocalContext.current
    val themeColors = CyberTheme.colors
    val confPercent = (linkItem.confidence * 100).toInt()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Security Scan Result",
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

                // Hero Glowing Safe Shield
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = themeColors.success.copy(alpha = if (themeColors.isDark) 0.12f else 0.10f),
                        border = BorderStroke(1.dp, themeColors.success.copy(alpha = 0.35f)),
                        modifier = Modifier.size(106.dp)
                    ) {}

                    Surface(
                        shape = CircleShape,
                        color = themeColors.card,
                        border = BorderStroke(2.dp, themeColors.success),
                        modifier = Modifier.size(80.dp),
                        shadowElevation = if (!themeColors.isDark) 8.dp else 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Safe Shield",
                                tint = themeColors.success,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = themeColors.success.copy(alpha = if (themeColors.isDark) 0.15f else 0.12f),
                    border = BorderStroke(1.dp, themeColors.success.copy(alpha = 0.4f))
                ) {
                    val badgeLabel = if (linkItem.hasVerifiedConfidence) {
                        "SAFE • LOW RISK (${confPercent}% LINEAR SVM)"
                    } else {
                        "SAFE • LOW RISK INDICATORS"
                    }
                    Text(
                        text = badgeLabel,
                        color = themeColors.success,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = "Low Risk Indicators Observed",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                // Original URL card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = themeColors.surface,
                    border = BorderStroke(1.dp, themeColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = linkItem.url,
                        fontSize = 13.sp,
                        color = themeColors.accentCyan,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        fontWeight = FontWeight.Medium
                    )
                }

                ScanMetadataCard(linkItem = linkItem, accentColor = themeColors.success)
                UrlCharacteristicsCard(linkItem = linkItem)
                ModelExplanationAndActionsCard(linkItem = linkItem, accentColor = themeColors.success)

                // Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberButton(
                        text = "View Detailed Forensic Report",
                        onClick = onViewDetails,
                        icon = Icons.Default.Assessment,
                        containerColor = themeColors.success,
                        contentColor = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CyberOutlinedButton(
                            text = if (linkItem.isSaved) "Bookmarked" else "Bookmark",
                            onClick = { onToggleSave(linkItem) },
                            icon = if (linkItem.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            textColor = if (linkItem.isSaved) themeColors.accentCyan else themeColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        CyberOutlinedButton(
                            text = "Open Link",
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(linkItem.url))
                                context.startActivity(intent)
                            },
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            textColor = themeColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    CyberOutlinedButton(
                        text = "Report Suspicious Link",
                        onClick = { onReportLink(linkItem) },
                        icon = Icons.Default.Flag,
                        textColor = themeColors.warning,
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(
                        onClick = onHome,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Return to Dashboard",
                            color = themeColors.textSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}
