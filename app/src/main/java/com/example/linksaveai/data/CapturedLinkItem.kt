package com.example.linksaveai.data

import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Model representing a URL automatically intercepted from an Android notification
 * (e.g. WhatsApp, SMS, Telegram, etc.)
 */
data class CapturedLinkItem(
    @SerializedName("id") val id: String = UUID.randomUUID().toString(),
    @SerializedName("url") val url: String,
    @SerializedName("source_app") val sourceApp: String, // e.g. "WhatsApp", "SMS / Messages"
    @SerializedName("package_name") val packageName: String,
    @SerializedName("timestamp") val timestamp: Long = System.currentTimeMillis(),
    @SerializedName("formatted_time") val formattedTime: String = "Just now",
    @SerializedName("is_analysed") val isAnalysed: Boolean = false
)
