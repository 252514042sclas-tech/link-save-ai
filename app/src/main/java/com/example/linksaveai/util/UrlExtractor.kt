package com.example.linksaveai.util

import android.app.Notification
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.text.Spanned
import android.text.style.URLSpan
import java.net.IDN
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.regex.Pattern

/**
 * Universal URL extraction and normalization utility for Android notifications across
 * messaging, email, social, browser, and arbitrary third-party applications.
 */
object UrlExtractor {
    private const val TAG = "UrlExtractor"

    // Matches standard HTTP/HTTPS URLs including Unicode/IDN domains and unusual valid URL characters
    private val URL_REGEX = Pattern.compile(
        """https?://[^\s<>"'`\u0000-\u001F\u007F\u2026]+""",
        Pattern.CASE_INSENSITIVE
    )

    // Matches percent-encoded HTTP/HTTPS URLs sometimes seen in notifications or tracking links
    private val ENCODED_URL_REGEX = Pattern.compile(
        """https?%3A%2F%2F[^\s<>"'\)\]&]+""",
        Pattern.CASE_INSENSITIVE
    )

    // Matches bare www. links when protocol scheme was omitted in emails or chat previews
    private val WWW_URL_REGEX = Pattern.compile(
        """(?<![@\w/.])www\.(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,24}(?::\d{1,5})?(?:/[^\s<>"'`\u0000-\u001F\u007F\u2026]*)?""",
        Pattern.CASE_INSENSITIVE
    )

    // Universal URL matcher for Sharesheet/manual extraction: captures HTTP/HTTPS, .onion,
    // other schemes (ftp://, tor://, javascript:, file://), or bare domains.
    private val UNIVERSAL_URL_REGEX = Pattern.compile(
        """(?:[a-zA-Z][a-zA-Z0-9+.-]*://[^\s<>"]+|(?:[a-zA-Z0-9-]+\.)+(?:onion|[a-zA-Z]{2,})(?::\d{1,5})?(?:/[^\s<>"]*)?)""",
        Pattern.CASE_INSENSITIVE
    )

    private val ZERO_WIDTH_REGEX = Regex("""[\u200B-\u200F\u202A-\u202E\u2060\uFEFF\u00AD]""")
    private val NUMERIC_HTML_ENTITY_REGEX = Regex("""&#(\d+);""")
    private val HEX_HTML_ENTITY_REGEX = Regex("""&#x([0-9a-fA-F]+);""")
    private val OTP_DIGIT_CODE_REGEX = Regex("""\b\d{4,8}\b""")
    private val IPV4_REGEX = Regex("""^(?:25[0-5]|2[0-4]\d|1?\d?\d)(?:\.(?:25[0-5]|2[0-4]\d|1?\d?\d)){3}$""")
    private val DOMAIN_LABEL_REGEX = Regex("""^[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?$""")
    private val TLD_REGEX = Regex("""^(?:[a-zA-Z]{2,24}|xn--[a-zA-Z0-9-]{2,24})$""")

    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', '!', '?', ';', ':', ']', '}', '>', '"', '\'', '…')

    // System UI / core device utilities that should never trigger link interception
    val EXCLUDED_SYSTEM_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.bluetooth",
        "com.android.nfc",
        "com.android.phone",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.google.android.dialer",
        "com.android.calculator2",
        "com.google.android.calculator",
        "com.android.deskclock",
        "com.google.android.deskclock",
        "com.android.camera",
        "com.android.camera2",
        "com.android.gallery3d",
        "com.android.providers.downloads",
        "com.android.vending"
    )

    private val SKIPPED_EXTRA_KEYS = setOf(
        "android.template",
        "android.largeIcon",
        "android.largeIcon.big",
        "android.icon",
        "android.smallIcon",
        "android.picture",
        "android.pictureIcon",
        "android.backgroundImageUri",
        "android.appInfo",
        "android.remoteInput",
        "android.remoteInputHistory",
        "android.people",
        "android.people.list",
        "android.compactActions",
        "android.showWhen",
        "android.showChronometer",
        "android.progress",
        "android.progressMax",
        "android.progressIndeterminate",
        "android.colorized",
        "android.isGroupConversation",
        "android.messagingUser",
        "android.wearable.EXTENSIONS"
    )

    private val REDIRECT_WRAPPER_PARAM_KEYS = setOf(
        "q", "url", "u", "target", "dest", "destination",
        "redirect", "redirect_url", "link", "next", "continue", "r"
    )

    private val SENSITIVE_CONTENT_PATTERNS = listOf(
        Regex("""\b(otp|one[\s-]?time[\s-]?password|verification\s+code|security\s+code|auth\s+code|login\s+code|2fa\s+code)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(do\s+not\s+share\s+(this\s+)?(code|otp|pin)|pin\s+is|your\s+password\s+is|temporary\s+password|cvv)\b""", RegexOption.IGNORE_CASE)
    )

    private val EXPLICIT_CREDENTIAL_SECRET_REGEX = Regex(
        """\b(do\s+not\s+share\s+(this\s+)?(code|otp|pin)|pin\s+is\s*\d{4,8}|your\s+password\s+is|temporary\s+password|cvv)\b""",
        RegexOption.IGNORE_CASE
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

    /**
     * Privacy check used by NotificationListenerService:
     * Skips real numeric 2FA/OTP notifications and literal credential disclosures, while
     * still scanning phishing notifications that merely use decoy words like "security code"
     * or "verification code" alongside external URLs when no actual numeric secret is present.
     */
    fun shouldSkipForPrivacy(texts: List<String>, extractedUrls: List<String>): Boolean {
        if (extractedUrls.isEmpty()) return true
        if (!containsSensitiveContent(texts)) return false

        val hasExplicitCredentialSecret = texts.any { EXPLICIT_CREDENTIAL_SECRET_REGEX.containsMatchIn(it) }
        if (hasExplicitCredentialSecret) return true

        val hasNumericCode = texts.any { OTP_DIGIT_CODE_REGEX.containsMatchIn(it) }
        if (!hasNumericCode) {
            // Phishing decoys like "Urgent verification code required, click http://..." without an actual code
            return false
        }

        // Only bypass skipping if strong phishing/scam wording accompanies the URL
        val wording = MessageRiskEvaluator.analyzeMessageWording(texts.joinToString(" "))
        val hasPhishingWording = wording.warnings.any { warning ->
            warning.category in setOf(
                "Urgent Alert & Time Pressure",
                "Account Suspension Threat",
                "Prize & Reward Scam Claim",
                "Suspicious Payment Request"
            )
        }
        return !hasPhishingWording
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
        "org.thoughtcrime.securesms" to "Signal",
        "org.telegram.messenger" to "Telegram",
        "org.thunderdog.challegram" to "Telegram X",
        "org.telegram.plus" to "Telegram Plus",
        "com.facebook.orca" to "Facebook Messenger",
        "com.facebook.mlite" to "Messenger Lite",
        "com.instagram.android" to "Instagram",
        "com.facebook.katana" to "Facebook",
        "com.facebook.lite" to "Facebook Lite",
        "com.snapchat.android" to "Snapchat",
        "com.linkedin.android" to "LinkedIn",
        "com.linkedin.android.lite" to "LinkedIn Lite",
        "com.microsoft.office.outlook" to "Microsoft Outlook",
        "com.microsoft.teams" to "Microsoft Teams",
        "com.discord" to "Discord",
        "com.slack" to "Slack",
        "com.skype.raider" to "Skype",
        "com.viber.voip" to "Viber",
        "com.google.android.gm" to "Gmail",
        "com.google.android.gm.lite" to "Gmail Go",
        "ch.protonmail.android" to "Proton Mail",
        "com.yahoo.mobile.client.android.mail" to "Yahoo Mail",
        "net.thunderbird.android" to "Thunderbird",
        "com.samsung.android.email.provider" to "Samsung Email",
        "com.twitter.android" to "X (Twitter)",
        "com.reddit.frontpage" to "Reddit",
        "com.google.android.apps.dynamite" to "Google Chat",
        "com.android.chrome" to "Chrome",
        "com.chrome.beta" to "Chrome",
        "org.mozilla.firefox" to "Firefox",
        "com.microsoft.emmx" to "Microsoft Edge",
        "com.brave.browser" to "Brave Browser",
        "com.opera.browser" to "Opera Browser",
        "com.sec.android.app.sbrowser" to "Samsung Internet",
        "com.android.shell" to "Android System / Shell"
    )

    fun isExcludedSystemPackage(packageName: String): Boolean {
        val lower = packageName.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return true
        return lower in EXCLUDED_SYSTEM_PACKAGES
    }

    /**
     * Universal monitoring check: returns true for any user/third-party Android application
     * except excluded non-messaging system utility packages (e.g. calculator, systemui, dialer).
     */
    fun isSupportedApp(packageName: String): Boolean {
        return !isExcludedSystemPackage(packageName)
    }

    /**
     * Returns a human-friendly name for the sending app.
     */
    fun getFriendlyAppName(context: Context?, packageName: String): String {
        val lowerPkg = packageName.lowercase(Locale.ROOT)
        SUPPORTED_MESSAGING_APPS[lowerPkg]?.let { return it }
        for ((key, value) in SUPPORTED_MESSAGING_APPS.entries.sortedByDescending { it.key.length }) {
            if (lowerPkg.contains(key, ignoreCase = true)) {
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
     * Metadata-only inspection result describing which Android notification extras were present
     * (without exposing any private notification text) and safe URL redaction for diagnostics.
     */
    data class NotificationContentInspection(
        val snippets: List<String>,
        val populatedExtraKeys: List<String>,
        val hasTruncatedMarker: Boolean
    )

    fun inspectNotificationContent(notification: Notification?): NotificationContentInspection {
        if (notification == null) {
            return NotificationContentInspection(emptyList(), emptyList(), false)
        }
        val snippets = extractTextSnippetsFromNotification(notification)
        val populatedKeys = mutableListOf<String>()
        if (!notification.tickerText.isNullOrBlank()) populatedKeys.add("tickerText")

        val extras = notification.extras
        if (extras != null) {
            val standardKeys = listOf(
                Notification.EXTRA_TITLE to "EXTRA_TITLE",
                Notification.EXTRA_TITLE_BIG to "EXTRA_TITLE_BIG",
                Notification.EXTRA_TEXT to "EXTRA_TEXT",
                Notification.EXTRA_BIG_TEXT to "EXTRA_BIG_TEXT",
                Notification.EXTRA_SUB_TEXT to "EXTRA_SUB_TEXT",
                Notification.EXTRA_SUMMARY_TEXT to "EXTRA_SUMMARY_TEXT",
                Notification.EXTRA_INFO_TEXT to "EXTRA_INFO_TEXT",
                "android.conversationTitle" to "EXTRA_CONVERSATION_TITLE"
            )
            for ((key, label) in standardKeys) {
                try {
                    val cs = extras.getCharSequence(key)
                    if (!cs.isNullOrBlank()) populatedKeys.add(label)
                    if (cs is Spanned && cs.getSpans(0, cs.length, URLSpan::class.java).isNotEmpty()) {
                        if ("URLSpan" !in populatedKeys) populatedKeys.add("URLSpan")
                    }
                } catch (_: Exception) {}
            }
            try {
                @Suppress("DEPRECATION")
                val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                if (!lines.isNullOrEmpty()) populatedKeys.add("EXTRA_TEXT_LINES(${lines.size})")
            } catch (_: Exception) {}
            try {
                @Suppress("DEPRECATION")
                val msgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
                if (!msgs.isNullOrEmpty()) populatedKeys.add("EXTRA_MESSAGES(${msgs.size})")
            } catch (_: Exception) {}
            if (extras.containsKey("android.wearable.EXTENSIONS")) {
                populatedKeys.add("WEARABLE_EXTENSIONS")
            }
        }

        val hasTruncated = snippets.any { it.contains("...") || it.contains('…') }
        return NotificationContentInspection(
            snippets = snippets,
            populatedExtraKeys = populatedKeys.distinct(),
            hasTruncatedMarker = hasTruncated
        )
    }

    /**
     * Redacts URL paths and query strings for safe diagnostic logging
     * so sensitive query tokens or private identifiers never appear in Logcat.
     */
    fun redactUrlForLog(rawUrl: String): String {
        return try {
            val uri = URI(rawUrl)
            val scheme = uri.scheme ?: "http"
            val host = uri.host ?: return "<redacted-url len=${rawUrl.length}>"
            val portPart = if (uri.port > 0) ":${uri.port}" else ""
            val pathLen = (uri.rawPath?.length ?: 0)
            val queryLen = (uri.rawQuery?.length ?: 0)
            val suffix = when {
                queryLen > 0 -> "/<redacted pathLen=$pathLen queryLen=$queryLen>"
                pathLen > 1 -> "/<redacted pathLen=$pathLen>"
                else -> ""
            }
            "$scheme://$host$portPart$suffix"
        } catch (_: Exception) {
            "<redacted-url len=${rawUrl.length}>"
        }
    }

    /**
     * Extracts all raw text snippets (plus URLSpan hyperlinks) from an Android Notification.
     */
    fun extractTextSnippetsFromNotification(notification: Notification?): List<String> {
        notification ?: return emptyList()
        return extractTextSnippetsFromExtras(notification.extras, notification.tickerText)
    }

    /**
     * Extracts text snippets and embedded URLSpans from standard, InboxStyle, MessagingStyle,
     * WearableExtender, and other exposed notification extras.
     */
    fun extractTextSnippetsFromExtras(extras: Bundle?, tickerText: CharSequence? = null): List<String> {
        val textSnippets = mutableListOf<String>()

        collectCharSequenceAndLinks(tickerText, textSnippets)
        extras ?: return textSnippets.distinct()

        // 1. Priority order: standard + expanded single-message / BigTextStyle extras
        val charSequenceKeys = listOf(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TITLE_BIG,
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUB_TEXT,
            Notification.EXTRA_SUMMARY_TEXT,
            Notification.EXTRA_INFO_TEXT,
            "android.conversationTitle"
        )
        for (key in charSequenceKeys) {
            try {
                collectCharSequenceAndLinks(extras.getCharSequence(key), textSnippets)
            } catch (_: Exception) {}
        }

        // 2. InboxStyle multi-line text
        try {
            @Suppress("DEPRECATION")
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            lines?.forEach { line ->
                collectCharSequenceAndLinks(line, textSnippets)
            }
        } catch (_: Exception) {}

        // 3. MessagingStyle & historic message bundles
        for (msgKey in listOf(Notification.EXTRA_MESSAGES, "android.messages.historic")) {
            try {
                @Suppress("DEPRECATION")
                val parcelableArray = extras.getParcelableArray(msgKey)
                parcelableArray?.forEach { parcelable ->
                    if (parcelable is Bundle) {
                        collectMessageBundle(parcelable, textSnippets)
                    }
                }
            } catch (_: Exception) {}
        }

        // 4. WearableExtender nested pages (used by Outlook / email / messaging notifications)
        try {
            @Suppress("DEPRECATION")
            val wearableBundle = extras.getBundle("android.wearable.EXTENSIONS")
            if (wearableBundle != null) {
                @Suppress("DEPRECATION")
                val pages = wearableBundle.getParcelableArrayList<Notification>("pages")
                pages?.forEach { pageNotification ->
                    textSnippets.addAll(extractTextSnippetsFromNotification(pageNotification))
                }
                collectBundleExtrasSafely(wearableBundle, textSnippets, depth = 1)
            }
        } catch (_: Exception) {}

        // 5. Generic sweep of remaining exposed Bundle keys for arbitrary third-party apps
        val alreadyHandledKeys = charSequenceKeys.toSet() + setOf(
            Notification.EXTRA_TEXT_LINES,
            Notification.EXTRA_MESSAGES,
            "android.messages.historic"
        )
        collectBundleExtrasSafely(extras, textSnippets, depth = 0, excludeKeys = alreadyHandledKeys)

        return textSnippets.distinct()
    }

    private fun collectMessageBundle(bundle: Bundle, out: MutableList<String>) {
        collectCharSequenceAndLinks(bundle.getCharSequence("text"), out)
        collectCharSequenceAndLinks(bundle.getCharSequence("title"), out)
        collectCharSequenceAndLinks(bundle.getCharSequence("sender"), out)
        val msgUri = try {
            @Suppress("DEPRECATION")
            bundle.get("uri")
        } catch (_: Exception) {
            null
        }
        when (msgUri) {
            is Uri -> msgUri.toString().takeIf { it.startsWith("http", ignoreCase = true) }?.let { out.add(it) }
            is String -> msgUri.takeIf { it.startsWith("http", ignoreCase = true) }?.let { out.add(it) }
        }
    }

    private fun collectBundleExtrasSafely(
        extras: Bundle,
        out: MutableList<String>,
        depth: Int,
        excludeKeys: Set<String> = emptySet()
    ) {
        if (depth > 2) return
        val keys = try {
            extras.keySet()
        } catch (_: Exception) {
            return
        } ?: return

        for (key in keys) {
            if (key in excludeKeys || key in SKIPPED_EXTRA_KEYS) continue
            try {
                @Suppress("DEPRECATION")
                when (val value = extras.get(key)) {
                    is CharSequence -> collectCharSequenceAndLinks(value, out)
                    is Uri -> value.toString().takeIf { it.startsWith("http", ignoreCase = true) }?.let { out.add(it) }
                    is Array<*> -> value.forEach { item ->
                        when (item) {
                            is CharSequence -> collectCharSequenceAndLinks(item, out)
                            is Bundle -> collectBundleExtrasSafely(item, out, depth + 1)
                        }
                    }
                    is Iterable<*> -> value.forEach { item ->
                        when (item) {
                            is CharSequence -> collectCharSequenceAndLinks(item, out)
                            is Bundle -> collectBundleExtrasSafely(item, out, depth + 1)
                        }
                    }
                    is Bundle -> collectBundleExtrasSafely(value, out, depth + 1)
                }
            } catch (_: Exception) {}
        }
    }

    /**
     * Returns only InboxStyle EXTRA_TEXT_LINES snippets (used to diff Gmail summary updates).
     */
    fun extractInboxLines(notification: Notification?): List<String> {
        val extras = notification?.extras ?: return emptyList()
        val lines = mutableListOf<String>()
        try {
            @Suppress("DEPRECATION")
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { cs ->
                cs?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { lines.add(it) }
            }
        } catch (_: Exception) {}
        return lines
    }

    private fun collectCharSequenceAndLinks(cs: CharSequence?, out: MutableList<String>) {
        cs ?: return
        val text = cs.toString()
        if (text.isNotBlank()) {
            out.add(text)
        }
        if (cs is Spanned) {
            try {
                val spans = cs.getSpans(0, cs.length, URLSpan::class.java)
                for (span in spans) {
                    val spanUrl = span?.url?.trim() ?: continue
                    if (spanUrl.isNotBlank()) {
                        out.add(spanUrl)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    /**
     * Cleans zero-width obfuscation characters and unescapes HTML entities in notification text.
     */
    fun cleanNotificationText(raw: String): String {
        if (raw.isBlank()) return raw
        var text = raw.replace(ZERO_WIDTH_REGEX, "").replace('\u00A0', ' ')

        // Run 2 unescape passes to handle double-escaped HTML entities (e.g. &amp;amp;)
        repeat(2) {
            text = text
                .replace("&nbsp;", " ", ignoreCase = true)
                .replace("&amp;", "&", ignoreCase = true)
                .replace("&lt;", "<", ignoreCase = true)
                .replace("&gt;", ">", ignoreCase = true)
                .replace("&quot;", "\"", ignoreCase = true)
                .replace("&#39;", "'")
                .replace("&apos;", "'", ignoreCase = true)

            text = NUMERIC_HTML_ENTITY_REGEX.replace(text) { match ->
                val cp = match.groupValues[1].toIntOrNull()
                if (cp != null && cp in 32..0x10FFFF) {
                    String(Character.toChars(cp))
                } else {
                    match.value
                }
            }
            text = HEX_HTML_ENTITY_REGEX.replace(text) { match ->
                val cp = match.groupValues[1].toIntOrNull(16)
                if (cp != null && cp in 32..0x10FFFF) {
                    String(Character.toChars(cp))
                } else {
                    match.value
                }
            }
        }
        return text
    }

    /**
     * Extracts all unique normalized HTTP/HTTPS URLs from notification extras.
     */
    fun extractUrlsFromNotification(notification: Notification?): List<String> {
        return extractUrlsFromTextList(extractTextSnippetsFromNotification(notification))
    }

    /**
     * Rejoins URLs that were hard-wrapped across line breaks within a single notification body,
     * while preserving distinct URLs on consecutive lines and avoiding merging normal prose words.
     */
    fun healSplitLineUrls(rawText: String): String {
        if (!rawText.contains('\n')) return rawText
        val rawLines = rawText.split(Regex("""\r?\n"""))
        if (rawLines.size <= 1) return rawText

        val out = StringBuilder(rawLines[0])
        for (i in 1 until rawLines.size) {
            val prevText = out.toString()
            val prevTrimmed = prevText.trimEnd()
            val nextRaw = rawLines[i]
            val nextTrimmed = nextRaw.trimStart()

            val shouldJoin = shouldJoinWrappedUrlLine(prevTrimmed, nextTrimmed)
            if (shouldJoin) {
                out.clear()
                out.append(prevTrimmed).append(nextTrimmed)
            } else {
                out.append('\n').append(nextRaw)
            }
        }
        return out.toString()
    }

    private fun shouldJoinWrappedUrlLine(prevLine: String, nextLine: String): Boolean {
        if (prevLine.isBlank() || nextLine.isBlank()) return false
        if (nextLine.startsWith("http://", ignoreCase = true) ||
            nextLine.startsWith("https://", ignoreCase = true) ||
            nextLine.startsWith("www.", ignoreCase = true)
        ) {
            return false
        }

        val lastWhitespaceIdx = prevLine.lastIndexOfAny(charArrayOf(' ', '\t'))
        val lastToken = if (lastWhitespaceIdx >= 0) prevLine.substring(lastWhitespaceIdx + 1) else prevLine
        if (!lastToken.contains("http://", ignoreCase = true) && !lastToken.contains("https://", ignoreCase = true)) {
            return false
        }

        val nextFirstToken = nextLine.substringBefore(' ').substringBefore('\t')
        if (nextFirstToken.isBlank()) return false

        // 1. Line 1 ended directly with scheme ("https://") and Line 2 starts with domain host
        if (lastToken.equals("http://", ignoreCase = true) || lastToken.equals("https://", ignoreCase = true)) {
            return nextFirstToken.contains('.')
        }

        // 2. Line 2 begins explicitly with URL query/path/fragment delimiters
        if (nextFirstToken[0] in charArrayOf('?', '&', '=', '#', '/')) {
            return true
        }

        // 2b. Line 2 continues a hard-wrapped domain/subdomain suffix (.com/login or -check.example.com/login)
        if ((nextFirstToken[0] == '.' || nextFirstToken[0] == '-') &&
            nextFirstToken.length >= 3 &&
            nextFirstToken[1].isLetterOrDigit() &&
            (!nextLine.contains(' ') || nextFirstToken.contains('.'))
        ) {
            return true
        }

        // 3. Line 1 ended with explicit URL continuation chars (- _ = & ? % / :)
        val prevLastChar = lastToken.last()
        val hasSpaceAfterNextToken = nextLine.contains(' ') || nextLine.contains('\t')
        if (prevLastChar in charArrayOf('=', '&', '?', '%', '_', '-')) {
            return !hasSpaceAfterNextToken || nextFirstToken.any { it in charArrayOf('/', '=', '&', '?', '_', '-', '.') }
        }
        if (prevLastChar == '/') {
            // Only merge after '/' if next token looks like URL path/file/params, NOT capitalized English prose
            val looksLikeUrlContinuation =
                !hasSpaceAfterNextToken ||
                    nextFirstToken.any { it in charArrayOf('/', '?', '&', '=', '_', '-', '.', '%') } ||
                    nextFirstToken.all { it.isLowerCase() || it.isDigit() }
            val looksLikeSentence = hasSpaceAfterNextToken && nextFirstToken[0].isUpperCase() && !nextFirstToken.contains('/') && !nextFirstToken.contains('=')
            return looksLikeUrlContinuation && !looksLikeSentence
        }
        return false
    }

    /**
     * Extracts, normalizes, and deduplicates HTTP/HTTPS URLs from a list of text snippets.
     * Handles HTML entities, URL encoding, redirect wrappers, split-line URLs,
     * unusual characters, IDN domains, and Gmail/app truncated snippets safely.
     */
    fun extractUrlsFromTextList(texts: List<String>): List<String> {
        val extractedUrls = LinkedHashSet<String>()
        for (rawText in texts) {
            if (rawText.isBlank()) continue
            val text = healSplitLineUrls(cleanNotificationText(rawText))

            val coveredRanges = mutableListOf<IntRange>()
            val matcher = URL_REGEX.matcher(text)
            while (matcher.find()) {
                coveredRanges.add(matcher.start() until matcher.end())
                val rawUrl = matcher.group()
                val endsAtEllipsis = isFollowedByEllipsis(text, matcher.end(), rawUrl)
                val normalized = normalizeUrl(rawUrl)
                if (endsAtEllipsis && isTruncatedAtHostBoundary(normalized)) {
                    // Host/domain itself was truncated (e.g. "https://sub.ver..."); skip without inventing
                    continue
                }
                if (isValidWebUrl(normalized)) {
                    addUrlWithRedirectUnwrapping(normalized, extractedUrls)
                }
            }

            // Also extract bare www.<domain> URLs omitted of explicit http(s)://
            val wwwMatcher = WWW_URL_REGEX.matcher(text)
            while (wwwMatcher.find()) {
                val start = wwwMatcher.start()
                val end = wwwMatcher.end()
                if (coveredRanges.any { start >= it.first && end <= it.last }) {
                    continue
                }
                val rawWww = wwwMatcher.group()
                val endsAtEllipsis = isFollowedByEllipsis(text, end, rawWww)
                val normalized = normalizeUrl("https://$rawWww")
                if (endsAtEllipsis && isTruncatedAtHostBoundary(normalized)) {
                    continue
                }
                if (isValidWebUrl(normalized)) {
                    addUrlWithRedirectUnwrapping(normalized, extractedUrls)
                }
            }

            // Also extract standalone percent-encoded URLs (e.g. https%3A%2F%2Fevil.xyz%2Flogin)
            val encodedMatcher = ENCODED_URL_REGEX.matcher(text)
            while (encodedMatcher.find()) {
                val start = encodedMatcher.start()
                val end = encodedMatcher.end()
                if (coveredRanges.any { start >= it.first && end <= it.last }) {
                    continue
                }
                val rawEncoded = encodedMatcher.group()
                val endsAtEllipsis = isFollowedByEllipsis(text, end, rawEncoded)
                val decoded = safeUrlDecode(rawEncoded.replace("+", "%2B")) ?: continue
                val normalized = normalizeUrl(decoded)
                if (endsAtEllipsis && isTruncatedAtHostBoundary(normalized)) {
                    continue
                }
                if (isValidWebUrl(normalized)) {
                    addUrlWithRedirectUnwrapping(normalized, extractedUrls)
                }
            }
        }
        return extractedUrls.toList()
    }

    private fun isFollowedByEllipsis(text: String, endIdx: Int, rawToken: String): Boolean {
        if (rawToken.endsWith("...") || rawToken.endsWith("..") || rawToken.endsWith("…")) {
            return true
        }
        if (endIdx < text.length) {
            val tail = text.substring(endIdx, minOf(text.length, endIdx + 5))
            if (tail.startsWith("…") || tail.startsWith("...") || tail.startsWith("..") || tail.startsWith(".…")) {
                return true
            }
        }
        return false
    }

    private fun isTruncatedAtHostBoundary(candidateUrl: String): Boolean {
        val afterScheme = candidateUrl.substringAfter("://", "")
        if (afterScheme.isBlank()) return true
        // If there is no path/query/fragment separator after the host, ellipsis cut off the domain/TLD itself
        return !afterScheme.contains('/') && !afterScheme.contains('?') && !afterScheme.contains('#')
    }

    private fun addUrlWithRedirectUnwrapping(url: String, out: MutableSet<String>) {
        val decodedRedirect = extractRedirectTargetUrl(url)
        if (decodedRedirect != null && isKnownRedirectWrapper(url)) {
            out.add(decodedRedirect)
            return
        }
        out.add(url)
        if (decodedRedirect != null) {
            out.add(decodedRedirect)
        }
    }

    private fun isKnownRedirectWrapper(url: String): Boolean {
        return try {
            val uri = URI(url)
            val host = (uri.host ?: "").lowercase(Locale.ROOT).removePrefix("www.")
            val path = (uri.rawPath ?: "").lowercase(Locale.ROOT)
            (host == "google.com" && path == "/url") ||
                host == "l.facebook.com" ||
                host == "lm.facebook.com" ||
                host == "l.instagram.com" ||
                host.endsWith(".safelinks.protection.outlook.com") ||
                host == "safelinks.protection.outlook.com" ||
                host == "urldefense.com" ||
                host == "urldefense.proofpoint.com"
        } catch (_: Exception) {
            false
        }
    }

    private fun extractRedirectTargetUrl(url: String): String? {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isBlank()) return null

        for (pair in query.split('&')) {
            val eqIdx = pair.indexOf('=')
            if (eqIdx <= 0) continue
            val key = pair.substring(0, eqIdx).lowercase(Locale.ROOT)
            if (key !in REDIRECT_WRAPPER_PARAM_KEYS) continue
            val rawVal = pair.substring(eqIdx + 1)
            val decoded = safeUrlDecode(rawVal) ?: continue
            val candidate = normalizeUrl(decoded)
            if (candidate.endsWith("...") || rawVal.endsWith("...") || rawVal.endsWith("%E2%80%A6", true)) {
                if (isTruncatedAtHostBoundary(candidate)) continue
            }
            if (isValidWebUrl(candidate)) {
                return candidate
            }
        }
        return null
    }

    private fun safeUrlDecode(value: String): String? {
        return try {
            URLDecoder.decode(value, "UTF-8")
        } catch (_: Exception) {
            null
        }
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
     * - Strips trailing sentence punctuation (. , ! ? ; : ] } > " ' …)
     * - Strips trailing unbalanced ')' while keeping balanced Wikipedia-style parentheses
     * - Preserves valid query and hash fragments
     */
    fun normalizeUrl(rawUrl: String): String {
        var url = rawUrl.trim()
        while (url.isNotEmpty()) {
            val last = url.last()
            if (last in TRAILING_PUNCTUATION) {
                url = url.dropLast(1)
            } else if (last == ')' && url.count { it == ')' } > url.count { it == '(' }) {
                url = url.dropLast(1)
            } else {
                break
            }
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
     * Verifies that the string is a valid HTTP or HTTPS link with a complete host/domain (ASCII or IDN) or IPv4.
     */
    fun isValidWebUrl(url: String): Boolean {
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            return false
        }
        if (url.any { it.isWhitespace() } || url.contains('…') || url.contains("..")) {
            return false
        }
        val afterScheme = url.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isBlank()) return false

        val hostPort = authority.substringAfterLast('@')
        val host = hostPort.substringBefore(':')
        if (host.isBlank() || host.startsWith('.') || host.endsWith('.') || host.contains('%')) {
            return false
        }
        if (IPV4_REGEX.matches(host)) {
            return true
        }
        val asciiHost = try {
            IDN.toASCII(host)
        } catch (_: Exception) {
            return false
        }
        val labels = asciiHost.split('.')
        if (labels.size < 2) return false
        val tld = labels.last()
        if (!TLD_REGEX.matches(tld)) return false
        return labels.all { DOMAIN_LABEL_REGEX.matches(it) }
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
