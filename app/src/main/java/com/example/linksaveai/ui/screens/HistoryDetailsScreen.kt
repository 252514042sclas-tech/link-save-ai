package com.example.linksaveai.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun HistoryDetailsScreen(
    linkItem: LinkItem,
    onBack: () -> Unit,
    onScanAgain: (String) -> Unit
) {
    val themeColors = CyberTheme.colors
    val scrollState = rememberScrollState()
    val isSafe = linkItem.isSafe
    val isUnableToVerify = linkItem.isUnableToVerify
    val isSuspicious = linkItem.isSuspicious
    val bannerText = when {
        isSafe -> "VERIFIED LEGITIMATE"
        isSuspicious -> "FLAGGED PHISHING THREAT"
        else -> "UNABLE TO VERIFY"
    }
    val bannerColor = when {
        isSafe -> themeColors.success
        isSuspicious -> themeColors.danger
        else -> themeColors.warning
    }
    val context = LocalContext.current

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Historical Scan Log",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Hero Verdict Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bannerText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (isSafe) themeColors.success else themeColors.danger
                                )
                                CyberBadge(status = linkItem.status)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = linkItem.domain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = themeColors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = linkItem.url,
                                fontSize = 13.sp,
                                color = themeColors.accentCyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Scan Record Metadata
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Scan Log Metadata",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = themeColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Scan Timestamp", fontSize = 13.sp, color = themeColors.textSecondary)
                                Text(text = linkItem.timestamp, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = themeColors.textPrimary)
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = themeColors.border)

                            Text(
                                text = "Inspection Summary",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = linkItem.details.ifBlank { "Clean heuristics, no active malicious redirect detected." },
                                fontSize = 12.sp,
                                color = themeColors.textSecondary,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Actions
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberButton(
                        text = "Scan This Link Again",
                        onClick = { onScanAgain(linkItem.url) },
                        icon = Icons.Default.Refresh,
                        useGradient = true
                    )

                    CyberOutlinedButton(
                        text = "Copy Link to Clipboard",
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("URL", linkItem.url)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "URL copied", Toast.LENGTH_SHORT).show()
                        },
                        icon = Icons.Default.ContentCopy
                    )
                }
            }
        }
    }
}
