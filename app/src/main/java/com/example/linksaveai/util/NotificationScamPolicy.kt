package com.example.linksaveai.util

import com.example.linksaveai.data.LinkItem
import java.net.URI
import java.util.Locale

data class NotificationThreatDecision(
    val shouldAlert: Boolean,
    val alertTitle: String,
    val alertSummary: String,
    val scamIndicators: List<String>
)

/**
 * Pure policy deciding whether an incoming app notification (combining message wording + link status)
 * represents an unsafe link or scam message that must trigger a LinkSafe AI alert notification & vibration.
 */
object NotificationScamPolicy {

    private val RISKY_TLDS = setOf("xyz", "top", "club", "tk", "ml", "ga", "cf", "gq", "buzz", "work", "loan", "zip", "icu", "cfd", "pw")
    private val SUSPICIOUS_URL_TOKENS = listOf("login", "verify", "secure", "update", "account", "bank", "wallet", "claim", "prize", "reward", "otp", "suspend", "confirm", "paypa1")

    /**
     * Evaluates backend scan verdict alongside in-memory Layer 1 message wording analysis.
     */
    fun evaluateScannedNotification(
        url: String,
        sourceApp: String,
        scanResult: LinkItem,
        wordingResult: LocalWordingResult
    ): NotificationThreatDecision {
        val scamLabels = wordingResult.warnings.map { it.category }.distinct()
        val hasScamWording = wordingResult.riskLevel.equals("High", ignoreCase = true) ||
            wordingResult.riskLevel.equals("Medium", ignoreCase = true)

        val isConfirmedUnsafe = scanResult.isThreat ||
            scanResult.prediction.equals("phishing", ignoreCase = true) ||
            scanResult.prediction.equals("malicious", ignoreCase = true)

        if (isConfirmedUnsafe) {
            val isMalicious = scanResult.isMalicious || scanResult.prediction.equals("malicious", ignoreCase = true)
            val title = when {
                hasScamWording && isMalicious -> "LinkSafe AI – Malicious Scam Alert"
                hasScamWording -> "LinkSafe AI – Scam Message & Unsafe Link"
                isMalicious -> "LinkSafe AI – Malicious Link Alert"
                else -> "LinkSafe AI – Suspicious Link Alert"
            }
            val summary = if (hasScamWording) {
                "Scam message wording and an unsafe link were detected from $sourceApp."
            } else {
                "Warning! A potentially dangerous phishing link was detected from $sourceApp."
            }
            return NotificationThreatDecision(
                shouldAlert = true,
                alertTitle = title,
                alertSummary = summary,
                scamIndicators = scamLabels
            )
        }

        val isUrlUnverified = scanResult.isUnableToVerify ||
            scanResult.verificationStatus.contains("Unable to Verify", ignoreCase = true) ||
            scanResult.verificationStatus.contains("Not Verified", ignoreCase = true) ||
            scanResult.verificationStatus.contains("Unverified", ignoreCase = true)

        // Never let a low-risk ML prediction suppress scam wording when URL is unverified or message risk is High
        if (hasScamWording && (isUrlUnverified || wordingResult.riskLevel.equals("High", ignoreCase = true))) {
            return NotificationThreatDecision(
                shouldAlert = true,
                alertTitle = "LinkSafe AI – Scam Message Alert",
                alertSummary = "Suspicious scam wording and an unverified link were detected from $sourceApp.",
                scamIndicators = scamLabels
            )
        }

        return NotificationThreatDecision(
            shouldAlert = false,
            alertTitle = "",
            alertSummary = "",
            scamIndicators = emptyList()
        )
    }

    /**
     * Fallback offline evaluation when user is signed out or backend is unreachable.
     * Never claims ML verification or Safe status; only warns on clear scam wording or high-risk URL structure.
     */
    fun evaluateOfflineNotification(
        url: String,
        sourceApp: String,
        wordingResult: LocalWordingResult
    ): NotificationThreatDecision {
        val scamLabels = wordingResult.warnings.map { it.category }.distinct()
        val hasScamWording = wordingResult.riskLevel.equals("High", ignoreCase = true) ||
            wordingResult.riskLevel.equals("Medium", ignoreCase = true)

        val lowerUrl = url.lowercase(Locale.ROOT)
        val host = try {
            (URI(url).host ?: "").lowercase(Locale.ROOT)
        } catch (_: Exception) {
            ""
        }
        val tld = host.substringAfterLast('.', "")
        val hasRawIp = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""").containsMatchIn(host)
        val hasSuspiciousToken = SUSPICIOUS_URL_TOKENS.any { lowerUrl.contains(it) }
        val isHttpLoginRisk = lowerUrl.startsWith("http://") && hasSuspiciousToken
        val hasRiskyTld = tld in RISKY_TLDS

        val unsafeLocalUrl = hasRawIp || hasRiskyTld || isHttpLoginRisk || (hasScamWording && hasSuspiciousToken)

        if (hasScamWording || unsafeLocalUrl) {
            return NotificationThreatDecision(
                shouldAlert = true,
                alertTitle = "LinkSafe AI – Scam Notification Alert",
                alertSummary = "Potential scam message with an unverified link detected from $sourceApp (offline check).",
                scamIndicators = scamLabels
            )
        }

        return NotificationThreatDecision(
            shouldAlert = false,
            alertTitle = "",
            alertSummary = "",
            scamIndicators = emptyList()
        )
    }
}
