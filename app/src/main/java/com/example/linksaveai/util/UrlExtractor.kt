package com.example.linksaveai.util

import android.app.Notification
import android.content.Context
import android.os.Bundle
import android.util.Log
import java.util.regex.Pattern

/**
 * Robust URL extraction and normalization utility for Android notifications.
 */
object UrlExtractor {
    private const val TAG = "UrlExtractor"

    // Matches standard HTTP and HTTPS web URLs
    private val URL_REGEX = Pattern.compile(
        """https?://[a-zA-Z0-9][-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[a-zA-Z0-9+&@#/%=~_|]""",
        Pattern.CASE_INSENSITIVE
    )

    // Universal URL matcher for Sharesheet/manual extraction: captures HTTP/HTTPS, .onion,
    // other schemes (ftp://, tor://, javascript:, file://), or bare domains.
    private val UNIVERSAL_URL_REGEX = Pattern.compile(
        """(?:[a-zA-Z][a-zA-Z0-9+.-]*://[^\s<>"]+|(?:[a-zA-Z0-9-]+\.)+(?:onion|[a-zA-Z]{2,})(?::\d{1,5})?(?:/[^\s<>"]*)?)""",
        Pattern.CASE_INSENSITIVE
    )

    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', '!', '?', ';', ':', ')', ']', '}', '>', '"', '\'')

    private val SENSITIVE_CONTENT_PATTERNS = listOf(
        Regex("""\b(otp|one[\s-]?time[\s-]?password|verification\s+code|security\s+code|auth\s+code|login\s+code|2fa\s+code)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(do\s+not\s+share\s+(this\s+)?(code|otp|pin)|pin\s+is|your\s+password\s+is|temporary\s+password|cvv)\b""", RegexOption.IGNORE_CASE)
    )

    /**
     * Privacy guard: returns true if a notification appears to contain OTPs, PINs,
     * CVVs, or password secrets so LinkSafe AI skips capturing sensitive notifications.
     */
    fun containsSensitiveContent(texts: List<String>): Boolean {
        return texts.any { snippet ->
            SENSITIVE_CONTENT_PATTERNS.any { regex -> regex.containsMatchIn(snippet) }
        }
    }

    val SUPPORTED_MESSAGING_APPS = mapOf(
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "com.google.android.apps.messaging" to "Google Messages (SMS)",
        "com.samsung.android.messaging" to "Samsung Messages (SMS)",
        "com.android.mms" to "SMS / MMS",
        "com.motorola.messaging" to "Motorola SMS",
        "com.sonyericsson.conversations" to "Sony SMS",
        "com.truecaller" to "Truecaller Messages",
        "org.telegram.messenger" to "Telegram",
        "org.thunderdog.challegram" to "Telegram X",
        "org.telegram.plus" to "Telegram Plus",
        "com.facebook.orca" to "Facebook Messenger",
        "com.instagram.android" to "Instagram Direct",
        "com.discord" to "Discord",
        "com.slack" to "Slack",
        "com.microsoft.teams" to "Microsoft Teams",
        "com.skype.raider" to "Skype",
        "com.viber.voip" to "Viber",
        "com.google.android.gm" to "Gmail",
        "com.android.chrome" to "Chrome",
        "com.chrome.beta" to "Chrome",
        "org.mozilla.firefox" to "Firefox",
        "com.microsoft.emmx" to "Microsoft Edge",
        "com.brave.browser" to "Brave Browser",
        "com.opera.browser" to "Opera Browser",
        "com.sec.android.app.sbrowser" to "Samsung Internet",
        "com.facebook.katana" to "Facebook",
        "com.instagram.android" to "Instagram",
        "com.android.shell" to "Android System / Shell"
    )

    /**
     * Checks if a package is a supported messaging or communication app.
     */
    fun isSupportedApp(packageName: String): Boolean {
        if (SUPPORTED_MESSAGING_APPS.keys.any { packageName.contains(it, ignoreCase = true) }) {
            return true
        }
        val lower = packageName.lowercase()
        return lower.contains("message") || lower.contains("messaging") ||
                lower.contains("sms") || lower.contains("mms") ||
                lower.contains("chat") || lower.contains("talk") ||
                lower.contains("mail")
    }

    /**
     * Returns a human-friendly name for the sending app.
     */
    fun getFriendlyAppName(context: Context?, packageName: String): String {
        for ((key, value) in SUPPORTED_MESSAGING_APPS) {
            if (packageName.contains(key, ignoreCase = true)) {
                return value
            }
        }
        if (context != null) {
            try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                val label = pm.getApplicationLabel(appInfo).toString()
                if (label.isNotBlank()) return label
            } catch (_: Exception) {}
        }
        return if (packageName.contains(".")) packageName.substringAfterLast(".").replaceFirstChar { it.uppercase() } else packageName
    }

    /**
     * Extracts all raw text snippets from a notification (title, body, big text, messaging lines).
     */
    fun extractTextSnippetsFromNotification(notification: Notification?): List<String> {
        notification ?: return emptyList()
        val textSnippets = mutableListOf<String>()

        // 1. Check tickerText
        notification.tickerText?.toString()?.let { if (it.isNotBlank()) textSnippets.add(it) }

        val extras = notification.extras ?: return textSnippets

        // 2. Standard text fields
        val charSequenceKeys = listOf(
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TITLE_BIG,
            Notification.EXTRA_SUB_TEXT,
            Notification.EXTRA_SUMMARY_TEXT,
            Notification.EXTRA_INFO_TEXT
        )
        for (key in charSequenceKeys) {
            try {
                extras.getCharSequence(key)?.toString()?.let {
                    if (it.isNotBlank()) textSnippets.add(it)
                }
            } catch (_: Exception) {}
        }

        // 3. Multi-line text (InboxStyle notifications)
        try {
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { line ->
                line?.toString()?.let { if (it.isNotBlank()) textSnippets.add(it) }
            }
        } catch (_: Exception) {}

        // 4. MessagingStyle messages (e.g. WhatsApp, Google Messages)
        try {
            val parcelableArray = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            parcelableArray?.forEach { parcelable ->
                if (parcelable is Bundle) {
                    parcelable.getCharSequence("text")?.toString()?.let {
                        if (it.isNotBlank()) textSnippets.add(it)
                    }
                }
            }
        } catch (_: Exception) {}

        return textSnippets.distinct()
    }

    /**
     * Extracts all unique normalized HTTP/HTTPS URLs from notification extras.
     */
    fun extractUrlsFromNotification(notification: Notification?): List<String> {
        return extractUrlsFromTextList(extractTextSnippetsFromNotification(notification))
    }

    /**
     * Extracts, normalizes, and deduplicates URLs from a list of text snippets.
     */
    fun extractUrlsFromTextList(texts: List<String>): List<String> {
        val extractedUrls = LinkedHashSet<String>()
        for (text in texts) {
            if (text.isBlank()) continue
            val matcher = URL_REGEX.matcher(text)
            while (matcher.find()) {
                val rawUrl = matcher.group()
                val normalized = normalizeUrl(rawUrl)
                if (isValidWebUrl(normalized)) {
                    extractedUrls.add(normalized)
                }
            }
        }
        return extractedUrls.toList()
    }

    /**
     * Extracts and normalizes URLs from a single string.
     */
    fun extractUrls(text: CharSequence?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return extractUrlsFromTextList(listOf(text.toString()))
    }

    /**
     * Extracts universal links (HTTP/HTTPS, .onion, bare domains, or custom schemes) from shared/clipboard text.
     */
    fun extractUniversalUrls(text: CharSequence?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        val extracted = LinkedHashSet<String>()
        val matcher = UNIVERSAL_URL_REGEX.matcher(text.toString())
        while (matcher.find()) {
            val normalized = normalizeUrl(matcher.group())
            if (isValidUniversalInput(normalized)) {
                extracted.add(normalized)
            }
        }
        return extracted.toList()
    }

    /**
     * Normalizes a URL:
     * - Trims whitespace
     * - Strips trailing sentence punctuation (. , ! ? ; : ) ] } > " ')
     * - Preserves valid query and hash fragments
     */
    fun normalizeUrl(rawUrl: String): String {
        var url = rawUrl.trim()
        while (url.isNotEmpty() && url.last() in TRAILING_PUNCTUATION) {
            url = url.dropLast(1)
        }
        return url
    }

    fun isOnionUrl(url: String): Boolean {
        val clean = url.trim().lowercase()
        val host = clean.substringAfter("://", clean).substringBefore("/").substringBefore("?").substringBefore(":")
        return host.endsWith(".onion")
    }

    fun isUnsupportedProtocol(url: String): Boolean {
        val trimmed = url.trim()
        val schemeMatch = Regex("""^([a-zA-Z][a-zA-Z0-9+.-]*):""").find(trimmed) ?: return false
        val scheme = schemeMatch.groupValues[1].lowercase()
        val hasProtocolPrefix = trimmed.contains("://") || scheme in setOf("javascript", "data", "about", "file", "mailto", "tel")
        return hasProtocolPrefix && scheme !in setOf("http", "https")
    }

    /**
     * Verifies that the string is either a valid HTTP/HTTPS URL, a .onion address,
     * a bare domain/IP host, or a recognizable protocol input for offline inspection.
     */
    fun isValidUniversalInput(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.length < 4 || trimmed.any { it.isWhitespace() }) return false
        if (isOnionUrl(trimmed) || isUnsupportedProtocol(trimmed)) return true
        val withoutScheme = trimmed.substringAfter("://", trimmed).substringBefore("/").substringBefore("?").substringBefore(":")
        if (withoutScheme.isBlank()) return false
        if (withoutScheme.contains(".")) return true
        return Regex("""^(?:0x[0-9a-fA-F]+|\d{7,10})$""").matches(withoutScheme)
    }

    /**
     * Verifies that the string is a valid HTTP or HTTPS link with a host.
     */
    fun isValidWebUrl(url: String): Boolean {
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            return false
        }
        val withoutScheme = url.substringAfter("://")
        return withoutScheme.isNotBlank() && withoutScheme.contains(".")
    }

    enum class ScannerInputKind { EMPTY, URL, MESSAGE }

    data class ScannerInputDetection(
        val kind: ScannerInputKind,
        val detectedUrls: List<String> = emptyList()
    )

    /**
     * Matches Website `detectScannerInput`: treats single token valid URLs (.onion, scheme, bare domain, IP)
     * as direct URL scans; otherwise treats multi-word text or messages as Message + URL extraction scans.
     */
    fun detectScannerInput(rawInput: String): ScannerInputDetection {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ScannerInputDetection(ScannerInputKind.EMPTY, emptyList())
        }
        val hasWhitespace = trimmed.any { it.isWhitespace() }
        if (!hasWhitespace && isValidUniversalInput(trimmed)) {
            return ScannerInputDetection(ScannerInputKind.URL, listOf(normalizeUrl(trimmed)))
        }
        val extracted = extractUniversalUrls(trimmed)
        return ScannerInputDetection(ScannerInputKind.MESSAGE, extracted)
    }
}
