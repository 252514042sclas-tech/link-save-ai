package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.SecurityTipDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberCard
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

data class SecurityTip(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val severity: String = "HIGH PRIORITY"
)

@Composable
fun SecurityTipsScreen(
    tips: List<SecurityTipDto> = emptyList(),
    onBack: () -> Unit
) {
    val themeColors = CyberTheme.colors

    val displayTips = if (tips.isNotEmpty()) {
        tips.mapIndexed { index, dto ->
            val icon = when (dto.iconName?.lowercase()) {
                "lock" -> Icons.Default.Lock
                "security" -> Icons.Default.Security
                else -> Icons.Default.Warning
            }
            val severity = when (index % 3) {
                0 -> "CRITICAL PRECAUTION"
                1 -> "AI DEFENSE TIP"
                else -> "STANDARD HYGIENE"
            }
            SecurityTip(
                title = dto.title,
                description = dto.description,
                icon = icon,
                severity = severity
            )
        }
    } else {
        listOf(
            SecurityTip(
                title = "Beware of Phishing Spoofs",
                description = "Attackers clone banking and cloud portals with deceptively identical designs. Always check the exact domain and root certificates before entering credentials.",
                icon = Icons.Default.Warning,
                severity = "CRITICAL PRECAUTION"
            ),
            SecurityTip(
                title = "Typosquatting & Lookalike Domains",
                description = "Fraudulent URLs often substitute visually similar unicode characters (e.g., rn vs m, 0 vs O). LinkSafe AI inspects homoglyph patterns automatically.",
                icon = Icons.Default.Security,
                severity = "AI DEFENSE TIP"
            ),
            SecurityTip(
                title = "Suspicious SMS & QR Smishing",
                description = "Never click links received via unexpected text messages regarding parcel delivery, tax refunds, or banking alerts without direct verification.",
                icon = Icons.Default.Shield,
                severity = "HIGH PRIORITY"
            ),
            SecurityTip(
                title = "Risks of Obfuscated Short Links",
                description = "Shortened URLs (bit.ly, tinyurl) obscure malicious destinations. LinkSafe AI unmasks and evaluates redirection destinations before navigation.",
                icon = Icons.Default.Security,
                severity = "AI DEFENSE TIP"
            ),
            SecurityTip(
                title = "Credential Armor & MFA",
                description = "Adopt hardware keys or authenticator apps for multi-factor authentication. Strong passwords with 12+ characters prevent automated brute-force attacks.",
                icon = Icons.Default.Lock,
                severity = "STANDARD HYGIENE"
            )
        )
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Threat Intelligence",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                // Header Banner Card
                item {
                    CyberCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = themeColors.surface,
                                border = BorderStroke(1.5.dp, themeColors.accentCyan),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AUTONOMOUS THREAT HYGIENE",
                                    color = themeColors.accentCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Essential cybersecurity protocols curated by AI threat intelligence to safeguard your identity and credentials.",
                                    color = themeColors.textSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                items(displayTips) { tip ->
                    val badgeColor = when (tip.severity) {
                        "CRITICAL PRECAUTION" -> themeColors.danger
                        "AI DEFENSE TIP" -> themeColors.accentCyan
                        else -> themeColors.warning
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = if (themeColors.isDark) 0.15f else 0.12f),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = tip.severity,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = themeColors.surface,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tip.icon,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = tip.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = themeColors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = tip.description,
                                fontSize = 13.sp,
                                color = themeColors.textSecondary,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
