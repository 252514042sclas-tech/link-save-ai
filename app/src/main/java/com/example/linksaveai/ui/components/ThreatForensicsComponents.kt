package com.example.linksaveai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.theme.CyberTheme

/**
 * Shared technical metadata card for Safe, Suspicious, Unable to Verify, and ScanDetails screens.
 * Displays calibrated ML confidence ONLY when verified from the Linear SVM ONNX model.
 */
@Composable
fun ScanMetadataCard(
    linkItem: LinkItem,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val confPercent = (linkItem.confidence * 100).toInt()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Detection Telemetry",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = themeColors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            ForensicMetricRow(Icons.Default.VerifiedUser, "Final Classification", linkItem.status, accentColor)
            ForensicMetricRow(Icons.Default.Psychology, "ML Model", "Linear SVM (ONNX)", themeColors.textPrimary)
            ForensicMetricRow(
                Icons.Default.Shield,
                "Detection Method",
                linkItem.detectionMethod.ifBlank { "Linear SVM (ONNX)" },
                themeColors.textPrimary
            )
            if (linkItem.hasVerifiedConfidence) {
                ForensicMetricRow(Icons.Default.Speed, "Calibrated Confidence", "$confPercent%", accentColor)
            }
            ForensicMetricRow(
                Icons.Default.Language,
                "Domain",
                linkItem.domain.ifBlank { "Unresolved" },
                themeColors.textPrimary
            )
            ForensicMetricRow(
                Icons.Default.Schedule,
                "Scan Date & Time",
                linkItem.timestamp.ifBlank { "Recent" },
                themeColors.textPrimary
            )
        }
    }
}

/**
 * Displays verified, deterministically extracted URL characteristics (never invented).
 */
@Composable
fun UrlCharacteristicsCard(
    linkItem: LinkItem,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val chars = linkItem.resolvedCharacteristics

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = themeColors.accentCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Extracted URL Characteristics",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = themeColors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            ForensicMetricRow(
                Icons.Default.Lock,
                "Transport Protocol",
                if (chars.hasHttps) "HTTPS (TLS Encrypted)" else "HTTP (Unencrypted)",
                if (chars.hasHttps) themeColors.success else themeColors.warning
            )
            ForensicMetricRow(Icons.Default.Straighten, "URL / Domain Length", "${chars.urlLength} / ${chars.domainLength} chars", themeColors.textPrimary)
            ForensicMetricRow(Icons.Default.AccountTree, "Subdomains / Dots", "${chars.subdomainCount} sub / ${chars.dotCount} dots", themeColors.textPrimary)
            ForensicMetricRow(Icons.Default.Tag, "Hyphens / Special Chars", "${chars.hyphenCount} / ${chars.specialCharCount}", themeColors.textPrimary)
            ForensicMetricRow(
                Icons.Default.Link,
                "Shortener / IP Host",
                "${if (chars.tinyUrl) "Shortener" else "Direct"} • ${if (chars.hasIp) "Raw IP" else "Domain"}",
                if (chars.tinyUrl || chars.hasIp) themeColors.warning else themeColors.textPrimary
            )
            if (!chars.tld.isNullOrBlank()) {
                ForensicMetricRow(Icons.Default.Public, "Top-Level Domain", ".${chars.tld}", themeColors.textPrimary)
            }
        }
    }
}

/**
 * Displays verified model/feature explanation and verdict-specific safety actions.
 */
@Composable
fun ModelExplanationAndActionsCard(
    linkItem: LinkItem,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val recommendations = when {
        linkItem.isSafe -> listOf(
            "You may proceed with normal caution; verify the domain stays authentic before entering passwords.",
            "Avoid reusing passwords across services and keep 2FA enabled on important accounts."
        )
        linkItem.isUnableToVerify -> listOf(
            "Do NOT assume this link is safe — safety verification was inconclusive.",
            "Navigate to the organization's official website manually instead of tapping this link.",
            "Do not submit login credentials, OTPs, or payment information on unverified sites."
        )
        else -> listOf(
            "Do NOT open this link or download any files from it.",
            "Never enter passwords, OTP codes, PINs, or financial details.",
            "Block the sender and submit this URL via Report Suspicious Link."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Why This Result Was Produced",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = themeColors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = linkItem.details.ifBlank {
                    when {
                        linkItem.isSafe -> "Verified as legitimate by the Linear SVM (ONNX) model based on extracted URL patterns."
                        linkItem.isUnableToVerify -> "Model inference or validation was inconclusive; safety cannot be confirmed."
                        else -> "Flagged as phishing/suspicious by the Linear SVM (ONNX) model based on extracted URL patterns."
                    }
                },
                fontSize = 12.5.sp,
                color = themeColors.textSecondary,
                lineHeight = 18.sp
            )

            if (linkItem.riskIndicators.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Verified Structural Indicators:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                linkItem.riskIndicators.forEach { indicator ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("•", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(indicator, fontSize = 12.sp, color = themeColors.textSecondary, lineHeight = 16.sp)
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = themeColors.borderSubtle
            )

            Text(
                text = "Recommended Safety Actions",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = themeColors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            recommendations.forEach { rec ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircleOutline,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(15.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = rec,
                        fontSize = 12.sp,
                        color = themeColors.textSecondary,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ForensicMetricRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color
) {
    val themeColors = CyberTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = themeColors.accentCyan,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 12.5.sp,
                color = themeColors.textSecondary,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
