package com.example.linksaveai.data

data class UrlCharacteristics(
    val urlLength: Int = 0,
    val domainLength: Int = 0,
    val pathLength: Int = 0,
    val dotCount: Int = 0,
    val slashCount: Int = 0,
    val hyphenCount: Int = 0,
    val specialCharCount: Int = 0,
    val hasHttps: Boolean = false,
    val hasIp: Boolean = false,
    val hasAtSymbol: Boolean = false,
    val subdomainCount: Int = 0,
    val prefixSuffixHyphen: Boolean = false,
    val tinyUrl: Boolean = false,
    val keywordCount: Int = 0,
    val tld: String? = null
) {
    companion object {
        fun fromUrl(url: String): UrlCharacteristics {
            val clean = url.trim()
            val normalized = if (clean.startsWith("http://", true) || clean.startsWith("https://", true)) clean else "https://$clean"
            val isHttps = clean.startsWith("https://", ignoreCase = true)
            val uri = try { java.net.URI(normalized) } catch (_: Exception) { null }
            val host = (uri?.host ?: clean.substringAfter("://").substringBefore("/").substringBefore("?")).lowercase()
            val cleanHost = host.removePrefix("www.")
            val path = uri?.rawPath ?: ""
            val dots = clean.count { it == '.' }
            val slashes = clean.count { it == '/' }
            val hyphens = clean.count { it == '-' }
            val specialSet = setOf('-', '=', '@', '_', '?', '&', '!', '%', '+', '$', '*', '~', '#')
            val specials = clean.count { it in specialSet }
            val hasIp = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""").containsMatchIn(host)
            val hostDots = cleanHost.count { it == '.' }
            val subdomains = if (hasIp || hostDots <= 1) 0 else hostDots - 1
            val tld = cleanHost.substringAfterLast('.', "").ifBlank { null }
            val shorteners = setOf(
                "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd",
                "buff.ly", "rebrand.ly", "adf.ly", "tiny.cc", "shorturl.at",
                "cutt.ly", "rb.gy", "bit.do"
            )
            val isTiny = shorteners.any { host == it || host.endsWith(".$it") }
            return UrlCharacteristics(
                urlLength = clean.length,
                domainLength = cleanHost.length,
                pathLength = path.length,
                dotCount = dots,
                slashCount = slashes,
                hyphenCount = hyphens,
                specialCharCount = specials,
                hasHttps = isHttps,
                hasIp = hasIp,
                hasAtSymbol = clean.contains('@'),
                subdomainCount = subdomains,
                prefixSuffixHyphen = cleanHost.contains('-'),
                tinyUrl = isTiny,
                keywordCount = 0,
                tld = tld
            )
        }
    }
}

data class LinkItem(
    val id: String,
    val url: String,
    val domain: String,
    val status: String, // "Safe", "Suspicious", "Unable to Verify", "Legitimate", "Phishing"
    val timestamp: String,
    val isSaved: Boolean = false,
    val details: String = "Scanned using LinkSafe AI Linear SVM ONNX model.",
    val isHttps: Boolean = url.startsWith("https://", ignoreCase = true),
    val riskScore: Float? = null,
    val confidence: Float = 0f,
    val confidenceCalibrated: Boolean = false,
    val detectionMethod: String = "Linear SVM (ONNX)",
    val modelName: String = "Linear SVM (ONNX)",
    val prediction: String = "unknown",
    val source: String = "Manual",
    val characteristics: UrlCharacteristics? = null,
    val riskIndicators: List<String> = emptyList()
) {
    val isSuspicious: Boolean
        get() = when {
            status.equals("Suspicious", ignoreCase = true) || status.equals("Phishing", ignoreCase = true) -> true
            status.equals("Safe", ignoreCase = true) || status.equals("Legitimate", ignoreCase = true) -> false
            status.equals("Unable to Verify", ignoreCase = true) || status.equals("Unverified", ignoreCase = true) -> false
            else -> prediction.equals("phishing", ignoreCase = true)
        }

    val isSafe: Boolean
        get() = when {
            status.equals("Safe", ignoreCase = true) || status.equals("Legitimate", ignoreCase = true) -> true
            status.equals("Suspicious", ignoreCase = true) || status.equals("Phishing", ignoreCase = true) -> false
            status.equals("Unable to Verify", ignoreCase = true) || status.equals("Unverified", ignoreCase = true) -> false
            else -> prediction.equals("legitimate", ignoreCase = true) && !isSuspicious
        }

    val isUnableToVerify: Boolean
        get() = !isSafe && !isSuspicious

    /**
     * Confidence percentage is shown ONLY when calibrated/verified from the ML model.
     */
    val hasVerifiedConfidence: Boolean
        get() = confidence > 0.05f && (
            confidenceCalibrated ||
                (detectionMethod.contains("SVM", ignoreCase = true) && !detectionMethod.contains("Allowlist", ignoreCase = true))
            )

    val resolvedCharacteristics: UrlCharacteristics
        get() = characteristics ?: UrlCharacteristics.fromUrl(url)

    val displayVerdict: String
        get() = when {
            isSuspicious -> "Phishing / Suspicious"
            isSafe -> "Legitimate"
            else -> "Unable to Verify"
        }
}
