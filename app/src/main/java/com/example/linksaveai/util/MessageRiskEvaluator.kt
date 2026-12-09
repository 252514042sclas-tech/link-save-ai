package com.example.linksaveai.util

import java.net.URI
import java.util.Locale
import java.util.regex.Pattern

data class LocalWordingWarning(
    val category: String,
    val severity: String,
    val indicator: String,
    val detail: String
)

data class LocalWordingResult(
    val riskLevel: String, // "Low", "Medium", "High"
    val warnings: List<LocalWordingWarning>
)

/**
 * Pure Kotlin helper for independent Layer 1 (message wording), Layer 2 (URL verification separation),
 * demonstration-domain screening, duplicate URL suppression, and Rules 1-6 combined risk evaluation.
 */
object MessageRiskEvaluator {

    private val CANDIDATE_URL_PATTERN = Pattern.compile(
        """(?:https?|ftp|ftps|tor|file)://[^\s<>"'\)\]]+|javascript:[^\s<>"'\)\]]+|(?:[a-zA-Z0-9-]+\.)+onion(?::\d{1,5})?(?:/[^\s<>"'\)\]]*)?""",
        Pattern.CASE_INSENSITIVE
    )

    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', '!', '?', ';', ':', ')', ']', '}', '>', '"', '\'')

    private data class RuleCategory(
        val category: String,
        val severity: String,
        val patterns: List<String>,
        val detail: String
    )

    private val CATEGORIES = listOf(
        RuleCategory(
            category = "Urgent Alert & Time Pressure",
            severity = "Medium",
            patterns = listOf(
                "urgent alert", "urgent notice", "urgent", "security alert",
                "immediate action", "immediately", "respond immediately",
                "act now", "act fast", "right away", "asap", "within 24", "within 12",
                "expire today", "expires today", "expiring soon", "today only",
                "final notice", "final warning", "last warning", "limited time", "time-sensitive"
            ),
            detail = "Uses urgent framing or artificial time pressure to rush user action."
        ),
        RuleCategory(
            category = "Account Suspension Threat",
            severity = "Medium",
            patterns = listOf(
                "account suspension", "account will be suspended", "account has been suspended",
                "will be suspended", "has been suspended", "suspended",
                "deactivated", "account locked", "locked out", "account blocked",
                "temporarily blocked", "account disabled", "restricted access", "will be closed"
            ),
            detail = "Threatens account suspension, lockout, or restriction if immediate action is not taken."
        ),
        RuleCategory(
            category = "Immediate Verification Request",
            severity = "Medium",
            patterns = listOf(
                "immediate verification", "verify immediately", "confirm immediately",
                "verify now", "confirm now", "verify your account",
                "confirm your account", "confirm your identity", "verify your identity",
                "re-verify", "reactivate your account", "unlock your account", "restore access"
            ),
            detail = "Pressures the user to verify, confirm, or reactivate an account right away."
        ),
        RuleCategory(
            category = "Sensitive Information Solicitation",
            severity = "High",
            patterns = listOf(
                "sensitive information", "personal information", "bank details",
                "bank account", "credit card", "debit card", "card number",
                "cvv", "pin code", "atm pin", "enter otp", "share otp", "provide otp",
                "one-time password", "otp", "verification code", "passcode",
                "confirm your password", "enter password", "password", "update kyc"
            ),
            detail = "Requests passwords, OTP codes, PINs, card numbers, or other sensitive details."
        ),
        RuleCategory(
            category = "Suspicious Payment Request",
            severity = "High",
            patterns = listOf(
                "send payment", "payment request", "pay fee", "processing fee",
                "redelivery fee", "customs fee", "unlock fee", "wire transfer",
                "transfer money", "pay now", "pay immediately", "payment required",
                "billing details", "payment details", "invoice overdue", "upi payment"
            ),
            detail = "Requests unexpected payment, transfer, fee, or billing information."
        ),
        RuleCategory(
            category = "Prize & Reward Scam Claim",
            severity = "Medium",
            patterns = listOf(
                "won a free prize", "won a prize", "free prize", "claim your reward",
                "claim your prize", "claim reward", "claim prize", "claim now",
                "congratulations", "cash prize", "cash reward", "selected to win",
                "lucky winner", "free gift", "lottery", "bonus reward"
            ),
            detail = "Uses unsolicited prize, lottery, or reward claims commonly seen in scam texts."
        )
    )

    fun extractUniqueCandidateUrls(text: String, limit: Int = 10): List<String> {
        if (text.isBlank()) return emptyList()
        val matcher = CANDIDATE_URL_PATTERN.matcher(text)
        val seen = linkedSetOf<String>()
        val results = mutableListOf<String>()
        while (matcher.find()) {
            var raw = matcher.group().trim()
            while (raw.isNotEmpty() && raw.last() in TRAILING_PUNCTUATION) {
                raw = raw.dropLast(1)
            }
            if (raw.isBlank()) continue
            val normalizedKey = try {
                val uri = URI(raw)
                val hasOnlyRootSlash = (uri.rawPath == "/" && uri.rawQuery == null && uri.rawFragment == null)
                if (hasOnlyRootSlash) raw.trimEnd('/').lowercase(Locale.ROOT) else raw.lowercase(Locale.ROOT)
            } catch (_: Exception) {
                raw.lowercase(Locale.ROOT)
            }
            if (seen.add(normalizedKey)) {
                results.add(raw)
                if (results.size >= limit) break
            }
        }
        return results
    }

    fun isDemonstrationDomain(hostOrUrl: String): Boolean {
        val raw = hostOrUrl.trim()
        val host = try {
            val withScheme = if (raw.contains("://")) raw else "https://$raw"
            (URI(withScheme).host ?: raw).lowercase(Locale.ROOT)
        } catch (_: Exception) {
            raw.lowercase(Locale.ROOT)
        }.removePrefix("www.")

        if (host.isBlank()) return false
        if (host in setOf("example.com", "example.org", "example.net", "example.edu")) {
            return true
        }
        return host.endsWith(".example.com") ||
            host.endsWith(".example.org") ||
            host.endsWith(".example.net") ||
            host.endsWith(".example") ||
            host.endsWith(".test") ||
            host.endsWith(".invalid")
    }

    /**
     * Layer 1: Analyzes message wording independently after stripping embedded URLs.
     */
    fun analyzeMessageWording(message: String): LocalWordingResult {
        val proseOnly = message.replace(Regex("""(?:https?|ftp|ftps|tor|file)://\S+""", RegexOption.IGNORE_CASE), " ")
        val warnings = mutableListOf<LocalWordingWarning>()
        var totalMatches = 0

        for (cat in CATEGORIES) {
            val matched = mutableListOf<String>()
            for (kw in cat.patterns) {
                val regex = Regex("""\b""" + Regex.escape(kw).replace("""\ """, """\s+""") + """\b""", RegexOption.IGNORE_CASE)
                if (regex.containsMatchIn(proseOnly)) {
                    val subsumed = matched.any { prev -> prev.contains(kw, ignoreCase = true) }
                    if (!subsumed) matched.add(kw)
                }
            }
            if (matched.isNotEmpty()) {
                totalMatches += matched.size
                warnings.add(
                    LocalWordingWarning(
                        category = cat.category,
                        severity = cat.severity,
                        indicator = "Matched phrases: ${matched.take(5).joinToString(", ")}",
                        detail = cat.detail
                    )
                )
            }
        }

        val hasHigh = warnings.any { it.severity == "High" }
        val seriousCount = warnings.count { it.severity != "Low" }
        val risk = when {
            hasHigh || seriousCount >= 2 || (seriousCount >= 1 && totalMatches >= 3) -> "High"
            seriousCount >= 1 || totalMatches >= 1 -> "Medium"
            else -> "Low"
        }
        return LocalWordingResult(riskLevel = risk, warnings = warnings)
    }

    /**
     * Combined Assessment per Task 2 Rules 1-6.
     */
    fun assessCombinedRisk(
        messageRiskLevel: String,
        urlStatuses: List<String>,
        urlVerificationStatuses: List<String> = emptyList()
    ): String {
        val hasHighUrlRisk = urlStatuses.any {
            it.equals("Suspicious", ignoreCase = true) ||
                it.equals("Malicious", ignoreCase = true) ||
                it.equals("Phishing", ignoreCase = true)
        }
        if (messageRiskLevel.equals("High", ignoreCase = true) || hasHighUrlRisk) {
            return "Suspicious"
        }

        val hasUnverifiedOrDemoUrl = urlStatuses.any {
            it.equals("Unable to Verify", ignoreCase = true) ||
                it.equals("Unverified", ignoreCase = true)
        } || urlVerificationStatuses.any {
            it.contains("Unable to Verify", ignoreCase = true) ||
                it.contains("Not Verified", ignoreCase = true) ||
                it.contains("Demonstration Domain", ignoreCase = true)
        }

        if (hasUnverifiedOrDemoUrl || messageRiskLevel.equals("Medium", ignoreCase = true)) {
            return "Unable to Verify"
        }

        return "Low Risk"
    }
}
