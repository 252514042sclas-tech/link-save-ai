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
    val riskPercent = linkItem.riskScore?.let { raw ->
        kotlin.math.round(if (raw <= 1f) raw * 100f else raw).toInt().coerceIn(0, 100)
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
            if (riskPercent != null) {
                ForensicMetricRow(Icons.Default.Assessment, "Risk Score", "$riskPercent / 100", accentColor)
            }
            if (linkItem.mlPredictionLabel.isNotBlank()) {
                ForensicMetricRow(Icons.Default.Psychology, "URL ML Model Prediction", linkItem.mlPredictionLabel, themeColors.textPrimary)
            }
            if (linkItem.verificationStatus.isNotBlank()) {
                ForensicMetricRow(Icons.Default.Verified, "URL Verification Status", linkItem.verificationStatus, themeColors.textPrimary)
            }
            ForensicMetricRow(
                Icons.Default.Memory,
                "Analysis Engine",
                linkItem.modelName.ifBlank { "Linear SVM (ONNX)" },
                themeColors.textPrimary
            )
            ForensicMetricRow(
                Icons.Default.Shield,
                "Detection Method",
                linkItem.detectionMethod.ifBlank { "Linear SVM (ONNX)" },
                themeColors.textPrimary
            )
            ForensicMetricRow(
                Icons.Default.Speed,
                "Model Confidence",
                if (linkItem.hasVerifiedConfidence) "$confPercent%" else "Unverified / Heuristic",
                if (linkItem.hasVerifiedConfidence) accentColor else themeColors.textSecondary
            )
            ForensicMetricRow(
                Icons.Default.Language,
                "Domain",
                linkItem.domain.ifBlank { "Unresolved" },
                themeColors.textPrimary
            )
            ForensicMetricRow(
                Icons.Default.Share,
                "Source App",
                linkItem.source.ifBlank { "Manual" },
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
                if (chars.hasHttps) "HTTPS (Encrypted)" else "HTTP / Unencrypted",
                if (chars.hasHttps) themeColors.success else themeColors.warning
            )
            ForensicMetricRow(Icons.Default.Straighten, "URL / Domain Length", "${chars.urlLength} / ${chars.domainLength} chars", themeColors.textPrimary)
            ForensicMetricRow(Icons.Default.AccountTree, "Subdomains / Dots", "${chars.subdomainCount} sub / ${chars.dotCount} dots", themeColors.textPrimary)
            ForensicMetricRow(Icons.Default.Tag, "Hyphens / Special Chars", "${chars.hyphenCount} / ${chars.specialCharCount}", themeColors.textPrimary)
            ForensicMetricRow(
                Icons.Default.Link,
                "Shortener / IP Host",
                "${if (chars.tinyUrl) "Shortener" else "Direct"} • ${if (chars.hasIp) "Raw IP Host" else "Domain"}",
                if (chars.tinyUrl || chars.hasIp) themeColors.warning else themeColors.textPrimary
            )
            if (chars.hasRedirectParam) {
                ForensicMetricRow(
                    Icons.Default.OpenInNew,
                    "Embedded Redirect Param",
                    chars.redirectTarget?.take(48) ?: "Detected",
                    themeColors.warning
                )
            }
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
            "Low risk indicators were observed, though no automated check can guarantee 100% safety.",
            "Always verify the root domain spelling before entering credentials and keep 2FA enabled."
        )
        linkItem.isMalicious -> listOf(
            "Confirmed malicious evidence was detected — do NOT open this link or download any files.",
            "If you already tapped it, change affected passwords immediately and run device security checks.",
            "Block the sender and report the link to help protect other users."
        )
        linkItem.isUnableToVerify -> listOf(
            "Do NOT assume this link is safe — available evidence was insufficient to verify safety.",
            "Navigate to the organization's official website manually instead of tapping this link.",
            "Do not submit login credentials, OTPs, or payment information on unverified or unsupported sites."
        )
        else -> listOf(
            "Unusual or suspicious indicators were detected — do NOT open this link or download any files.",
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

            val xaiList = linkItem.xaiReasons.ifEmpty { linkItem.riskIndicators }.distinct()
            if (xaiList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Explainable AI (XAI) Reasoning:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                xaiList.forEach { reason ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("•", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(reason, fontSize = 12.sp, color = themeColors.textSecondary, lineHeight = 16.sp)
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
