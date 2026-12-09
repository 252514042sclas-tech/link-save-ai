package com.example.linksaveai.data

import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Model representing a URL automatically intercepted from an Android notification
 * (e.g. WhatsApp, Instagram, Telegram, Facebook, Chrome, SMS) without storing message text.
 */
data class CapturedLinkItem(
    @SerializedName("id") val id: String = UUID.randomUUID().toString(),
    @SerializedName("remote_id") val remoteId: Int? = null,
    @SerializedName("scan_id") val scanId: Int? = null,
    @SerializedName("url") val url: String,
    @SerializedName("source_app") val sourceApp: String,
    @SerializedName("package_name") val packageName: String,
    @SerializedName("timestamp") val timestamp: Long = System.currentTimeMillis(),
    @SerializedName("formatted_time") val formattedTime: String = "Just now",
    @SerializedName("status") val status: String = "Pending",
    @SerializedName("confidence") val confidence: Float? = null,
    @SerializedName("confidence_calibrated") val confidenceCalibrated: Boolean = false,
    @SerializedName("detection_method") val detectionMethod: String? = null,
    @SerializedName("explanation") val explanation: String? = null,
    @SerializedName("xai_reasons") val xaiReasons: List<String> = emptyList(),
    @SerializedName("is_https") val isHttps: Boolean = url.startsWith("https://", ignoreCase = true),
    @SerializedName("is_saved") val isSaved: Boolean = false,
    @SerializedName("is_analysed") val isAnalysed: Boolean = false
)
