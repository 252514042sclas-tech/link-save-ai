package com.example.linksaveai.data

import com.example.linksaveai.util.UrlExtractor
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Model representing an authentic security alert intercepted by LinkSafe AI.
 * Generated exclusively by the actual detection engine (notification listener,
 * manual scanner, or captured messaging links).
 */
data class SecurityAlert(
    @SerializedName("id") val id: String = UUID.randomUUID().toString(),
    @SerializedName("detected_url") val detectedUrl: String,
    @SerializedName("original_message") val originalMessage: String = "",
    @SerializedName("domain") val domain: String = "",
    @SerializedName("source_app") val sourceApp: String = "Scanner", // "WhatsApp", "SMS", "Telegram", "Scanner"
    @SerializedName("risk_level") val riskLevel: String = "High", // "High", "Medium", "Low"
    @SerializedName("status") val status: String = "Suspicious",
    @SerializedName("timestamp") val timestamp: String = formatCurrentTimestamp(),
    @SerializedName("detected_at_millis") val detectedAtMillis: Long = System.currentTimeMillis(),
    @SerializedName("details") val details: String = "",
    @SerializedName("confidence") val confidence: Float = 0.9f,
    @SerializedName("risk_score") val riskScore: Float? = null,
    @SerializedName("detection_method") val detectionMethod: String = "Linear SVM (ONNX)",
    @SerializedName("prediction") val prediction: String = "phishing",
    @SerializedName("is_read") val isRead: Boolean = false
) {
    val isHighRisk: Boolean
        get() = riskLevel.equals("High", ignoreCase = true) ||
            (riskScore != null && riskScore >= 75f) ||
            confidence >= 0.85f

    val isSpamMessage: Boolean
        get() = originalMessage.isNotBlank() ||
            sourceApp.contains("SMS", ignoreCase = true) ||
            sourceApp.contains("WhatsApp", ignoreCase = true) ||
            sourceApp.contains("Telegram", ignoreCase = true) ||
            sourceApp.contains("Message", ignoreCase = true)

    val isSuspiciousLink: Boolean
        get() = status.contains("Phishing", ignoreCase = true) ||
            status.contains("Suspicious", ignoreCase = true) ||
            status.contains("Malicious", ignoreCase = true) ||
            prediction.equals("phishing", ignoreCase = true) ||
            prediction.equals("malicious", ignoreCase = true)

    fun toLinkItem(): LinkItem {
        return LinkItem(
            id = id,
            url = detectedUrl,
            domain = domain.ifBlank {
                try {
                    val uri = java.net.URI(if (detectedUrl.startsWith("http")) detectedUrl else "https://$detectedUrl")
                    uri.host ?: detectedUrl
                } catch (_: Exception) {
                    detectedUrl
                }
            },
            status = "Suspicious",
            timestamp = timestamp,
            isSaved = false,
            details = buildString {
                if (originalMessage.isNotBlank() && !originalMessage.equals(detectedUrl, ignoreCase = true)) {
                    append("Message snippet: \"").append(originalMessage).append("\"\n\n")
                }
                append(details.ifBlank { "Intercepted $riskLevel-risk security alert from $sourceApp via $detectionMethod." })
            },
            isHttps = detectedUrl.startsWith("https://", ignoreCase = true),
            riskScore = riskScore,
            confidence = confidence,
            detectionMethod = detectionMethod,
            prediction = prediction
        )
    }

    companion object {
        fun formatCurrentTimestamp(millis: Long = System.currentTimeMillis()): String {
            return SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(millis))
        }

        fun fromSpamRecord(record: SpamRecord, isRead: Boolean = false): SecurityAlert {
            return SecurityAlert(
                id = record.id,
                detectedUrl = record.detectedUrl,
                originalMessage = record.originalMessage,
                domain = record.domain,
                sourceApp = record.sourceApp,
                riskLevel = record.threatLevel,
                status = record.status,
                timestamp = record.timestamp,
                detectedAtMillis = record.detectedAtMillis,
                details = record.details,
                confidence = record.confidence,
                riskScore = record.riskScore,
                detectionMethod = record.detectionMethod,
                prediction = record.prediction,
                isRead = isRead
            )
        }

        fun fromLinkItem(
            item: LinkItem,
            sourceApp: String = "Scanner",
            originalMessage: String = "",
            isRead: Boolean = false
        ): SecurityAlert? {
            if (item.isSafe || !item.isThreat) return null
            val threatLevel = SpamRecord.computeThreatLevel(item.riskScore, item.confidence, item.prediction)
            val resolvedTime = if (item.timestamp.isBlank() || item.timestamp.equals("Just now", ignoreCase = true)) {
                formatCurrentTimestamp()
            } else {
                item.timestamp
            }

            return SecurityAlert(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                detectedUrl = item.url,
                originalMessage = originalMessage.trim(),
                domain = item.domain.ifBlank { item.url },
                sourceApp = sourceApp,
                riskLevel = threatLevel,
                status = item.displayVerdict,
                timestamp = resolvedTime,
                detectedAtMillis = System.currentTimeMillis(),
                details = item.details,
                confidence = item.confidence,
                riskScore = item.riskScore,
                detectionMethod = item.detectionMethod,
                prediction = item.prediction,
                isRead = isRead
            )
        }

        fun fromNotificationDto(dto: NotificationDto): SecurityAlert {
            val extractedUrl = UrlExtractor.extractUrlsFromTextList(listOf(dto.message)).firstOrNull()
            val resolvedUrl = extractedUrl ?: dto.title
            val resolvedDomain = if (extractedUrl != null) {
                try {
                    val host = java.net.URI(extractedUrl).host
                    host?.removePrefix("www.") ?: extractedUrl
                } catch (_: Exception) {
                    extractedUrl
                }
            } else {
                dto.title
            }
            val isMalicious = dto.title.contains("Malicious", ignoreCase = true) ||
                dto.message.contains("Malicious", ignoreCase = true)
            val isAlert = dto.type.equals("ALERT", ignoreCase = true) ||
                isMalicious ||
                (extractedUrl != null && dto.title.contains("Suspicious", ignoreCase = true))
            val sourceApp = when {
                dto.message.contains("WhatsApp", ignoreCase = true) -> "WhatsApp"
                dto.message.contains("Telegram", ignoreCase = true) -> "Telegram"
                dto.message.contains("SMS", ignoreCase = true) -> "SMS"
                else -> "Scanner"
            }
            val resolvedStatus = when {
                isMalicious -> "Malicious"
                isAlert -> "Suspicious"
                dto.type.equals("TIP", ignoreCase = true) -> "Advisory"
                else -> "Info"
            }
            val riskLevel = when {
                isMalicious || isAlert -> "High"
                else -> "Low"
            }
            return SecurityAlert(
                id = "api_${dto.id}",
                detectedUrl = resolvedUrl,
                originalMessage = if (extractedUrl == null) dto.message else "",
                domain = resolvedDomain,
                sourceApp = sourceApp,
                riskLevel = riskLevel,
                status = resolvedStatus,
                timestamp = dto.formattedTime ?: "Recently",
                detectedAtMillis = System.currentTimeMillis(),
                details = dto.message,
                confidence = if (isAlert) 0.9f else 0f,
                riskScore = if (isAlert) 80f else 10f,
                detectionMethod = "MySQL Security Alert",
                prediction = if (isMalicious) "malicious" else if (isAlert) "phishing" else "legitimate",
                isRead = dto.isUnread == 0
            )
        }
    }
}
