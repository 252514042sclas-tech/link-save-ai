package com.example.linksaveai.data

import com.google.gson.annotations.SerializedName

// Generic API Response Wrapper
data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: T?,
    @SerializedName("error") val error: String?,
    @SerializedName("timestamp") val timestamp: String?
)

// Auth DTOs
data class RegisterRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class UserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AuthResponseData(
    @SerializedName("user") val user: UserDto,
    @SerializedName("token") val token: String
)

data class ForgotPasswordRequest(
    @SerializedName("email") val email: String
)

data class ForgotPasswordDto(
    @SerializedName("email") val email: String,
    @SerializedName("status") val status: String,
    @SerializedName("resend_cooldown_seconds") val resendCooldownSeconds: Int = 60,
    @SerializedName("otp_expires_in_minutes") val otpExpiresInMinutes: Int = 10,
    @SerializedName("message") val message: String?
)

data class VerifyOtpRequest(
    @SerializedName("email") val email: String,
    @SerializedName("otp") val otp: String
)

data class VerifyOtpDto(
    @SerializedName("email") val email: String,
    @SerializedName("verified") val verified: Boolean,
    @SerializedName("reset_grant") val resetGrant: String,
    @SerializedName("grant_expires_in_minutes") val grantExpiresInMinutes: Int = 15,
    @SerializedName("message") val message: String?
)

data class ResetPasswordRequest(
    @SerializedName("email") val email: String,
    @SerializedName("reset_grant") val resetGrant: String,
    @SerializedName("new_password") val newPassword: String
)

data class ResetPasswordDto(
    @SerializedName("email") val email: String,
    @SerializedName("updated") val updated: Boolean,
    @SerializedName("message") val message: String? = null
)

// Scan DTOs
data class ScanRequest(
    @SerializedName("url") val url: String,
    @SerializedName("source") val source: String = "Manual",
    @SerializedName("user_id") val userId: Int? = null
)

data class UrlFeaturesDto(
    @SerializedName("url_length") val urlLength: Int = 0,
    @SerializedName("domain_length") val domainLength: Int = 0,
    @SerializedName("path_length") val pathLength: Int = 0,
    @SerializedName("dot_count") val dotCount: Int = 0,
    @SerializedName("slash_count") val slashCount: Int = 0,
    @SerializedName("hyphen_count") val hyphenCount: Int = 0,
    @SerializedName("special_char_count") val specialCharCount: Int = 0,
    @SerializedName("has_https") val hasHttps: Int = 0,
    @SerializedName("has_ip") val hasIp: Int = 0,
    @SerializedName("has_at_symbol") val hasAtSymbol: Int = 0,
    @SerializedName("subdomain_count") val subdomainCount: Int = 0,
    @SerializedName("prefix_suffix_hyphen") val prefixSuffixHyphen: Int = 0,
    @SerializedName("tiny_url") val tinyUrl: Int = 0,
    @SerializedName("has_redirect_param") val hasRedirectParam: Int = 0,
    @SerializedName("redirect_target") val redirectTarget: String? = null,
    @SerializedName("keyword_count") val keywordCount: Int = 0,
    @SerializedName("tld") val tld: String? = null
) {
    fun toUrlCharacteristics(): UrlCharacteristics = UrlCharacteristics(
        urlLength = urlLength,
        domainLength = domainLength,
        pathLength = pathLength,
        dotCount = dotCount,
        slashCount = slashCount,
        hyphenCount = hyphenCount,
        specialCharCount = specialCharCount,
        hasHttps = hasHttps == 1,
        hasIp = hasIp == 1,
        hasAtSymbol = hasAtSymbol == 1,
        subdomainCount = subdomainCount,
        prefixSuffixHyphen = prefixSuffixHyphen == 1,
        tinyUrl = tinyUrl == 1,
        hasRedirectParam = hasRedirectParam == 1,
        redirectTarget = redirectTarget,
        keywordCount = keywordCount,
        tld = tld
    )
}

data class ScanDto(
    @SerializedName("id") val id: String,
    @SerializedName("url") val url: String,
    @SerializedName("domain") val domain: String,
    @SerializedName("status") val status: String,
    @SerializedName("risk_score") val riskScore: Float?,
    @SerializedName("confidence") val confidence: Float?,
    @SerializedName("confidence_calibrated") val confidenceCalibrated: Boolean? = null,
    @SerializedName("detection_method") val detectionMethod: String?,
    @SerializedName("model_name") val modelName: String? = null,
    @SerializedName("isHttps") val isHttps: Boolean,
    @SerializedName("timestamp") val timestamp: String,
    @SerializedName("isSaved") val isSaved: Boolean,
    @SerializedName("details") val details: String,
    @SerializedName("source") val source: String?,
    @SerializedName("prediction") val prediction: String? = null,
    @SerializedName("ml_prediction_label") val mlPredictionLabel: String? = null,
    @SerializedName("verification_status") val verificationStatus: String? = null,
    @SerializedName("is_demonstration_domain") val isDemonstrationDomain: Boolean? = null,
    @SerializedName("features") val features: UrlFeaturesDto? = null,
    @SerializedName("risk_indicators") val riskIndicators: List<String>? = null,
    @SerializedName("xai_reasons") val xaiReasons: List<String>? = null
) {
    fun toLinkItem(): LinkItem {
        val detMethod = detectionMethod ?: "Linear SVM (ONNX)"
        val resolvedConf = confidence ?: 0f
        val calibrated = confidenceCalibrated ?: (
            resolvedConf > 0.05f && detMethod.contains("SVM", ignoreCase = true) && !detMethod.contains("Allowlist", ignoreCase = true)
        )
        val indicators = riskIndicators ?: emptyList()
        val resolvedPrediction = prediction ?: when {
            status.equals("Malicious", ignoreCase = true) -> "malicious"
            status.equals("Safe", ignoreCase = true) || status.equals("Legitimate", ignoreCase = true) -> "legitimate"
            status.equals("Suspicious", ignoreCase = true) || status.equals("Phishing", ignoreCase = true) -> "phishing"
            else -> "unknown"
        }
        val resolvedDemo = isDemonstrationDomain ?: com.example.linksaveai.util.MessageRiskEvaluator.isDemonstrationDomain(domain.ifBlank { url })
        val resolvedMlLabel = mlPredictionLabel?.takeIf { it.isNotBlank() } ?: when (resolvedPrediction) {
            "legitimate" -> "Low Risk (Legitimate)"
            "phishing" -> "Suspicious (Phishing)"
            "malicious" -> "Malicious"
            else -> "Inconclusive"
        }
        val resolvedVerifStatus = verificationStatus?.takeIf { it.isNotBlank() } ?: when {
            resolvedDemo -> "Demonstration Domain / Not Verified"
            status.equals("Malicious", ignoreCase = true) -> "Threat Confirmed"
            status.equals("Suspicious", ignoreCase = true) -> "Flagged Suspicious"
            status.equals("Safe", ignoreCase = true) || status.equals("Legitimate", ignoreCase = true) -> "Verified Clean"
            else -> "Unable to Verify"
        }

        return LinkItem(
            id = id,
            url = url,
            domain = domain,
            status = status,
            timestamp = timestamp,
            isSaved = isSaved,
            details = details,
            isHttps = isHttps,
            riskScore = riskScore,
            confidence = resolvedConf,
            confidenceCalibrated = calibrated,
            detectionMethod = detMethod,
            modelName = modelName ?: "Linear SVM (ONNX)",
            prediction = resolvedPrediction,
            mlPredictionLabel = resolvedMlLabel,
            verificationStatus = resolvedVerifStatus,
            isDemonstrationDomain = resolvedDemo,
            source = source ?: "Manual",
            characteristics = features?.toUrlCharacteristics() ?: UrlCharacteristics.fromUrl(url),
            riskIndicators = indicators,
            xaiReasons = xaiReasons?.takeIf { it.isNotEmpty() } ?: indicators
        )
    }
}

// Message Scanner DTOs
data class MessageScanRequest(
    @SerializedName("message") val message: String,
    @SerializedName("save_url_scans") val saveUrlScans: Boolean = true
)

data class MessageWarningDto(
    @SerializedName("category") val category: String,
    @SerializedName("severity") val severity: String,
    @SerializedName("indicator") val indicator: String,
    @SerializedName("detail") val detail: String
)

data class MessageScanResponseDto(
    @SerializedName("extracted_urls_count") val extractedUrlsCount: Int = 0,
    @SerializedName("url_results") val urlResults: List<ScanDto> = emptyList(),
    @SerializedName("message_risk_level") val messageRiskLevel: String = "Low",
    @SerializedName("message_warnings") val messageWarnings: List<MessageWarningDto> = emptyList(),
    @SerializedName("overall_status") val overallStatus: String = "Unable to Verify",
    @SerializedName("assessment_reason") val assessmentReason: String? = null,
    @SerializedName("recommendations") val recommendations: List<String> = emptyList(),
    @SerializedName("privacy_notice") val privacyNotice: String? = null
)

// Dashboard DTO
data class DashboardDto(
    @SerializedName("total_scans") val totalScans: Int,
    @SerializedName("safe_scans") val safeScans: Int,
    @SerializedName("suspicious_scans") val suspiciousScans: Int,
    @SerializedName("unverified_scans") val unverifiedScans: Int,
    @SerializedName("today_scans") val todayScans: Int = 0,
    @SerializedName("week_scans") val weekScans: Int = 0,
    @SerializedName("https_percentage") val httpsPercentage: Int = 0,
    @SerializedName("saved_links_count") val savedLinksCount: Int,
    @SerializedName("reports_count") val reportsCount: Int = 0,
    @SerializedName("active_reports_count") val activeReportsCount: Int = 0,
    @SerializedName("confirmed_reports_count") val confirmedReportsCount: Int = 0,
    @SerializedName("has_suspicious") val hasSuspicious: Boolean,
    @SerializedName("protection_title") val protectionTitle: String,
    @SerializedName("protection_subtitle") val protectionSubtitle: String,
    @SerializedName("user") val user: UserDto?,
    @SerializedName("recent_scans") val recentScans: List<ScanDto>,
    @SerializedName("recent_reports") val recentReports: List<SecurityReportItemDto> = emptyList()
)

// Saved Link Request DTO
data class SaveLinkRequest(
    @SerializedName("scan_id") val scanId: Int,
    @SerializedName("custom_title") val customTitle: String? = null,
    @SerializedName("category") val category: String = "General"
)

data class SaveLinkResponseData(
    @SerializedName("scan_id") val scanId: String,
    @SerializedName("isSaved") val isSaved: Boolean
)

// Profile DTO
data class ProfileDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("member_since") val memberSince: String?,
    @SerializedName("total_scans") val totalScans: Int,
    @SerializedName("safe_scans") val safeScans: Int = 0,
    @SerializedName("threat_scans") val threatScans: Int = 0,
    @SerializedName("recent_history") val recentHistory: List<ScanDto> = emptyList()
)

fun ProfileDto.toRecentLinkItems(): List<LinkItem> {
    return recentHistory.map { it.toLinkItem() }
}

data class ProfileUpdateRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String
)

// Settings DTO
data class SettingsDto(
    @SerializedName("notifications_enabled") val notificationsEnabled: Boolean,
    @SerializedName("auto_scan_clipboard") val autoScanClipboard: Boolean,
    @SerializedName("dark_mode_enabled") val darkModeEnabled: Boolean
)

// Report DTO
data class ReportRequest(
    @SerializedName("url") val url: String,
    @SerializedName("report_type") val reportType: String,
    @SerializedName("description") val description: String,
    @SerializedName("scan_id") val scanId: Int? = null
)

data class ReportResponseData(
    @SerializedName("report_id") val reportId: Int,
    @SerializedName("url") val url: String? = null,
    @SerializedName("domain") val domain: String? = null,
    @SerializedName("report_type") val reportType: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String,
    @SerializedName("formatted_time") val formattedTime: String? = null
)

data class SecurityReportItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("scan_id") val scanId: Int? = null,
    @SerializedName("url") val url: String,
    @SerializedName("domain") val domain: String = "",
    @SerializedName("report_type") val reportType: String,
    @SerializedName("description") val description: String = "",
    @SerializedName("status") val status: String,
    @SerializedName("formatted_time") val formattedTime: String = ""
)

data class MyReportsResponseData(
    @SerializedName("total") val total: Int = 0,
    @SerializedName("reports") val reports: List<SecurityReportItemDto> = emptyList()
)

// Notification DTO
data class NotificationDto(
    @SerializedName("id") val id: Int,
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("type") val type: String,
    @SerializedName("is_unread") val isUnread: Int,
    @SerializedName("formatted_time") val formattedTime: String?
)

data class NotificationsResponseData(
    @SerializedName("total") val total: Int,
    @SerializedName("notifications") val notifications: List<NotificationDto>
)

// Security Tip DTO
data class SecurityTipDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("icon_name") val iconName: String,
    @SerializedName("overview") val overview: String?,
    @SerializedName("indicators") val indicators: String?,
    @SerializedName("best_practices") val bestPractices: String?
)

data class TipsResponseData(
    @SerializedName("total") val total: Int,
    @SerializedName("tips") val tips: List<SecurityTipDto>
)

// Learning Article DTO
data class LearningArticleDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("category") val category: String,
    @SerializedName("summary") val summary: String,
    @SerializedName("content") val content: String,
    @SerializedName("formatted_date") val formattedDate: String?
)

data class LearningResponseData(
    @SerializedName("total") val total: Int,
    @SerializedName("categories") val categories: List<String>,
    @SerializedName("articles") val articles: List<LearningArticleDto>
)

// FAQ DTO
data class FaqDto(
    @SerializedName("id") val id: Int,
    @SerializedName("question") val question: String,
    @SerializedName("answer") val answer: String,
    @SerializedName("order_num") val orderNum: Int
)

data class FaqsResponseData(
    @SerializedName("total") val total: Int,
    @SerializedName("faqs") val faqs: List<FaqDto>
)

// Incoming Links (Notification Monitoring Queue) DTOs
data class IncomingLinkDto(
    @SerializedName("id") val id: Int,
    @SerializedName("scan_id") val scanId: Int? = null,
    @SerializedName("url") val url: String,
    @SerializedName("normalized_url") val normalizedUrl: String? = null,
    @SerializedName("domain") val domain: String = "",
    @SerializedName("source_app") val sourceApp: String = "Notification",
    @SerializedName("package_name") val packageName: String? = null,
    @SerializedName("status") val status: String = "Pending",
    @SerializedName("prediction") val prediction: String? = null,
    @SerializedName("risk_score") val riskScore: Float? = null,
    @SerializedName("confidence") val confidence: Float? = null,
    @SerializedName("confidence_calibrated") val confidenceCalibrated: Boolean = false,
    @SerializedName("detection_method") val detectionMethod: String? = null,
    @SerializedName("isHttps") val isHttps: Boolean = false,
    @SerializedName("explanation") val explanation: String? = null,
    @SerializedName("features") val features: UrlFeaturesDto? = null,
    @SerializedName("xai_reasons") val xaiReasons: List<String>? = null,
    @SerializedName("isSaved") val isSaved: Boolean = false,
    @SerializedName("received_at") val receivedAt: String = "Just now",
    @SerializedName("received_at_iso") val receivedAtIso: String? = null,
    @SerializedName("scanned_at") val scannedAt: String? = null
) {
    fun toCapturedLinkItem(): CapturedLinkItem = CapturedLinkItem(
        id = "remote_$id",
        remoteId = id,
        scanId = scanId,
        url = url,
        sourceApp = sourceApp,
        packageName = packageName ?: "",
        timestamp = parseIncomingTimestampMillis(receivedAtIso, receivedAt),
        formattedTime = receivedAt,
        status = status,
        confidence = confidence,
        confidenceCalibrated = confidenceCalibrated,
        detectionMethod = detectionMethod,
        explanation = explanation,
        xaiReasons = xaiReasons ?: emptyList(),
        isHttps = isHttps,
        isSaved = isSaved,
        isAnalysed = !status.equals("Pending", ignoreCase = true)
    )
}

private fun parseIncomingTimestampMillis(iso: String?, formatted: String?): Long {
    val candidates = listOf(iso, formatted)
    val patterns = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss",
        "MMM dd, yyyy hh:mm a"
    )
    for (raw in candidates) {
        val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: continue
        for (pattern in patterns) {
            try {
                val fmt = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                val parsed = fmt.parse(clean)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {}
        }
    }
    return 0L
}

data class IncomingLinksResponseData(
    @SerializedName("total") val total: Int = 0,
    @SerializedName("pending_count") val pendingCount: Int = 0,
    @SerializedName("items") val items: List<IncomingLinkDto> = emptyList()
)

data class CreateIncomingLinkRequest(
    @SerializedName("url") val url: String,
    @SerializedName("source_app") val sourceApp: String,
    @SerializedName("package_name") val packageName: String? = null
)

data class CreateIncomingLinkResponseData(
    @SerializedName("duplicate") val duplicate: Boolean = false,
    @SerializedName("item") val item: IncomingLinkDto
)

data class ScanIncomingLinkResponseData(
    @SerializedName("item") val item: IncomingLinkDto,
    @SerializedName("scan") val scan: ScanDto
)

data class SaveIncomingLinkResponseData(
    @SerializedName("id") val id: Int,
    @SerializedName("scan_id") val scanId: Int,
    @SerializedName("isSaved") val isSaved: Boolean,
    @SerializedName("item") val item: IncomingLinkDto? = null
)

// Threat Intelligence Status DTO
data class IntelEngineStatusDto(
    @SerializedName("configured") val configured: Boolean = false,
    @SerializedName("engine") val engine: String = ""
)

data class IntelStatusResponseData(
    @SerializedName("engines") val engines: Map<String, IntelEngineStatusDto> = emptyMap()
)

// Backward Compatibility Stubs
data class AnalysisRequest(val url: String)
data class AnalysisResponse(
    val url: String,
    val status: String,
    val confidence: Float,
    val explanation: String
)
