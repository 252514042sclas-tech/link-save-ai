package com.example.linksaveai.data

import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Permanent record representing a detected spam or phishing message/URL.
 * Only suspicious/phishing detections are stored; legitimate/safe items are excluded.
 */
data class SpamRecord(
    @SerializedName("id") val id: String = UUID.randomUUID().toString(),
    @SerializedName("original_message") val originalMessage: String = "",
    @SerializedName("detected_url") val detectedUrl: String,
    @SerializedName("domain") val domain: String,
    @SerializedName("source_app") val sourceApp: String = "Scanner",
    @SerializedName("threat_level") val threatLevel: String = "High", // "High", "Medium", "Low"
    @SerializedName("status") val status: String = "Phishing / Suspicious",
    @SerializedName("timestamp") val timestamp: String = formatCurrentTimestamp(),
    @SerializedName("detected_at_millis") val detectedAtMillis: Long = System.currentTimeMillis(),
    @SerializedName("details") val details: String = "",
    @SerializedName("confidence") val confidence: Float = 0.9f,
    @SerializedName("risk_score") val riskScore: Float? = null,
    @SerializedName("detection_method") val detectionMethod: String = "Linear SVM (ONNX)",
    @SerializedName("prediction") val prediction: String = "phishing"
) {
    fun toLinkItem(): LinkItem {
        return LinkItem(
            id = id,
            url = detectedUrl,
            domain = domain,
            status = "Suspicious",
            timestamp = timestamp,
            isSaved = false,
            details = buildString {
                if (originalMessage.isNotBlank() && !originalMessage.equals(detectedUrl, ignoreCase = true)) {
                    append("Original Message: \"")
                    append(originalMessage)
                    append("\"\n\n")
                }
                append(details.ifBlank { "Flagged as $threatLevel risk ($status) from $sourceApp." })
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
            return SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(millis))
        }

        fun computeThreatLevel(riskScore: Float?, confidence: Float, prediction: String): String {
            val effectiveScore = when {
                riskScore != null && riskScore > 1f -> riskScore / 100f
                riskScore != null -> riskScore
                else -> confidence
            }
            return when {
                effectiveScore >= 0.75f || (prediction.equals("phishing", ignoreCase = true) && confidence >= 0.80f) -> "High"
                effectiveScore >= 0.45f || confidence >= 0.55f -> "Medium"
                else -> "Low"
            }
        }

        fun fromLinkItem(
            item: LinkItem,
            originalMessage: String = "",
            sourceApp: String = "Scanner"
        ): SpamRecord? {
            if (item.isSafe || !item.isSuspicious) return null
            val threat = computeThreatLevel(item.riskScore, item.confidence, item.prediction)
            val resolvedTime = if (item.timestamp.isBlank() || item.timestamp.equals("Just now", ignoreCase = true)) {
                formatCurrentTimestamp()
            } else {
                item.timestamp
            }
            return SpamRecord(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                originalMessage = originalMessage.trim(),
                detectedUrl = item.url,
                domain = item.domain.ifBlank { item.url },
                sourceApp = sourceApp,
                threatLevel = threat,
                status = item.displayVerdict,
                timestamp = resolvedTime,
                detectedAtMillis = System.currentTimeMillis(),
                details = item.details,
                confidence = item.confidence,
                riskScore = item.riskScore,
                detectionMethod = item.detectionMethod,
                prediction = item.prediction
            )
        }
    }
}
