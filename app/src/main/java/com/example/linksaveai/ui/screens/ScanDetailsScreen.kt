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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.example.linksaveai.ui.components.ModelExplanationAndActionsCard
import com.example.linksaveai.ui.components.ScanMetadataCard
import com.example.linksaveai.ui.components.UrlCharacteristicsCard
import com.example.linksaveai.ui.theme.*

@Composable
fun ScanDetailsScreen(
    linkItem: LinkItem,
    onReportLink: (LinkItem) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val isSafe = linkItem.isSafe
    val isMalicious = linkItem.isMalicious
    val isUnableToVerify = linkItem.isUnableToVerify
    val themeColors = CyberTheme.colors

    val bannerText = when {
        isSafe -> "LOW RISK INDICATORS OBSERVED"
        isMalicious -> "CONFIRMED MALICIOUS LINK"
        isUnableToVerify -> "UNABLE TO VERIFY SAFETY"
        else -> "SUSPICIOUS LINK DETECTED"
    }
    val bannerColor = when {
        isSafe -> themeColors.success
        isUnableToVerify -> themeColors.warning
        else -> themeColors.danger
    }
    val context = LocalContext.current

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Security Inspection Report",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Verdict Banner Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 3.dp else 0.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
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
                                fontSize = 14.sp,
                                color = bannerColor,
                                modifier = Modifier.weight(1f)
                            )
                            CyberBadge(status = linkItem.status)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = linkItem.domain.ifBlank { "Host Target" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = linkItem.url,
                            fontSize = 13.sp,
                            color = themeColors.accentCyan,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                ScanMetadataCard(linkItem = linkItem, accentColor = bannerColor)
                UrlCharacteristicsCard(linkItem = linkItem)
                ModelExplanationAndActionsCard(linkItem = linkItem, accentColor = bannerColor)

                CyberButton(
                    text = "Report Suspicious Link",
                    icon = Icons.Default.Flag,
                    containerColor = if (isSafe) themeColors.warning else bannerColor,
                    contentColor = Color.White,
                    onClick = { onReportLink(linkItem) }
                )

                CyberOutlinedButton(
                    text = "Copy Target URL",
                    icon = Icons.Default.ContentCopy,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("URL", linkItem.url))
                        Toast.makeText(context, "URL copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
