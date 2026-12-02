package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberCard
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun AboutLinkSafeScreen(
    onBack: () -> Unit
) {
    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "About LinkSafe AI",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Enterprise Shield Emblem
                Surface(
                    shape = CircleShape,
                    color = themeColors.card,
                    border = BorderStroke(2.dp, themeColors.accentCyan),
                    modifier = Modifier.size(80.dp),
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "LinkSafe AI Emblem",
                            tint = themeColors.accentCyan,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LINKSAFE AI",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        color = themeColors.textPrimary,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enterprise AI Threat Intelligence Suite v2.4",
                        fontSize = 12.sp,
                        color = themeColors.accentCyan,
                        fontWeight = FontWeight.Medium
                    )
                }

                CyberBadge(text = "LINEAR SVM ONNX ENGINE", color = themeColors.accentCyan)

                // Architecture Specifications
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "SYSTEM ARCHITECTURE",
                            color = themeColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        HorizontalDivider(color = themeColors.border, thickness = 1.dp)

                        SpecRow(label = "Analysis Engine", value = "Linear SVM (ONNX) • pirocheto/phishing-url-detection", themeColors = themeColors)
                        SpecRow(label = "Backend Protocol", value = "RESTful HTTPS / AES-256", themeColors = themeColors)
                        SpecRow(label = "Database Store", value = "MySQL Threat Vault", themeColors = themeColors)
                        SpecRow(label = "Proactive Shield", value = "Autonomous Notification Guard", themeColors = themeColors)
                    }
                }

                // Mission Card
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "MISSION & PRIVACY PLEDGE",
                            color = themeColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        HorizontalDivider(color = themeColors.border, thickness = 1.dp)
                        Text(
                            text = "LinkSafe AI provides real-time URL inspection to defend users against credential harvesting, spear-phishing, typosquatting lookalikes, and ransomware distributions.",
                            fontSize = 13.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 19.sp
                        )
                        Text(
                            text = "Your scan queries and personal history are kept private. LinkSafe does not sell telemetry or transmit private browsing activities to third-party ad networks.",
                            fontSize = 12.sp,
                            color = themeColors.textMuted,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CyberButton(
                    text = "Acknowledge & Return",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String, themeColors: CyberPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = themeColors.textSecondary)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = themeColors.textPrimary)
    }
}
