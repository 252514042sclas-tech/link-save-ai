package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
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
fun SecurityTipsDetailsScreen(
    tipTitle: String = "Phishing Vectors & Replica Portals",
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
                title = "Threat Analysis",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Header Card
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CyberBadge(text = "FORENSIC BRIEFING", color = themeColors.accentCyan)
                            Text(
                                text = "LEVEL 4 THREAT",
                                color = themeColors.danger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = tipTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = themeColors.textPrimary,
                            lineHeight = 26.sp
                        )
                    }
                }

                // Executive Overview
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Threat Vector Overview",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = themeColors.textPrimary
                            )
                        }
                        HorizontalDivider(color = themeColors.border, thickness = 1.dp)
                        Text(
                            text = "Adversaries leverage lookalike domains (typosquatting), spoofed reverse-proxy certificates, and forged brand collateral to harvest sensitive session tokens and login credentials in real time.",
                            fontSize = 13.sp,
                            color = themeColors.textSecondary,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Key Forensic Indicators
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = themeColors.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Key Forensic Indicators",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = themeColors.textPrimary
                            )
                        }
                        HorizontalDivider(color = themeColors.border, thickness = 1.dp)

                        IndicatorItem(text = "Mismatched or newly registered top-level domains (e.g. secure-login.top vs google.com)", themeColors = themeColors)
                        IndicatorItem(text = "Missing or self-signed TLS certificates in payment gateways", themeColors = themeColors)
                        IndicatorItem(text = "Urgent coercive language ('Account terminated within 15 minutes')", themeColors = themeColors)
                        IndicatorItem(text = "Obfuscated redirect scripts hidden in URL fragments", themeColors = themeColors)
                    }
                }

                // Countermeasures & Protocol
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = themeColors.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Standard Defense Protocol",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = themeColors.textPrimary
                            )
                        }
                        HorizontalDivider(color = themeColors.border, thickness = 1.dp)

                        ProtocolItem(number = "01", text = "Bookmark primary banking and workspace credentials; avoid clicking inbound links.", themeColors = themeColors)
                        ProtocolItem(number = "02", text = "Submit suspicious URLs to LinkSafe AI heuristic scanner prior to accessing.", themeColors = themeColors)
                        ProtocolItem(number = "03", text = "Never transmit one-time verification passcodes (OTP) across unverified portals.", themeColors = themeColors)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CyberButton(
                    text = "Acknowledge & Return",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    useGradient = true
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun IndicatorItem(text: String, themeColors: CyberPalette) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = CircleShape,
            color = themeColors.card,
            border = BorderStroke(1.dp, themeColors.warning),
            modifier = Modifier.size(16.dp).padding(top = 2.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(shape = CircleShape, color = themeColors.warning, modifier = Modifier.size(6.dp)) {}
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            color = themeColors.textSecondary,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun ProtocolItem(number: String, text: String, themeColors: CyberPalette) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = themeColors.card,
            border = BorderStroke(1.dp, themeColors.success.copy(alpha = 0.5f)),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = number, color = themeColors.success, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            color = themeColors.textSecondary,
            lineHeight = 18.sp
        )
    }
}
