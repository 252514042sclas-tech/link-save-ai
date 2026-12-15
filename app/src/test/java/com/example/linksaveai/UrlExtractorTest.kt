package com.example.linksaveai

import com.example.linksaveai.util.UrlExtractor
import org.junit.Assert.*
import org.junit.Test

class UrlExtractorTest {

    @Test
    fun testWhatsAppNotificationWithSingleUrl() {
        val message = "Hey, check this security link: https://www.wikipedia.org"
        val urls = UrlExtractor.extractUrls(message)
        assertEquals(1, urls.size)
        assertEquals("https://www.wikipedia.org", urls[0])
    }

    @Test
    fun testSmsNotificationWithSingleUrl() {
        val sms = "Bank alert: Please verify your account at https://secure-bank-login.xyz/verify immediately."
        val urls = UrlExtractor.extractUrls(sms)
        assertEquals(1, urls.size)
        // Trailing dot must be normalized/removed
        assertEquals("https://secure-bank-login.xyz/verify", urls[0])
    }

    @Test
    fun testNotificationWithMultipleUrls() {
        val message = "Compare these two links: https://google.com and https://youtube.com/watch?v=12345"
        val urls = UrlExtractor.extractUrls(message)
        assertEquals(2, urls.size)
        assertEquals("https://google.com", urls[0])
        assertEquals("https://youtube.com/watch?v=12345", urls[1])
    }

    @Test
    fun testNotificationWithoutUrl() {
        val message = "Hello, are we still meeting today at 5 PM?"
        val urls = UrlExtractor.extractUrls(message)
        assertTrue(urls.isEmpty())
    }

    @Test
    fun testDuplicateUrlsInSingleNotification() {
        val message = "Click here: https://example.com/login or here https://example.com/login"
        val urls = UrlExtractor.extractUrls(message)
        // Deduplicated
        assertEquals(1, urls.size)
        assertEquals("https://example.com/login", urls[0])
    }

    @Test
    fun testUrlNormalizationWithPunctuation() {
        val text1 = "Look at (https://github.com/android)!"
        val urls1 = UrlExtractor.extractUrls(text1)
        assertEquals("https://github.com/android", urls1[0])

        val text2 = "Go to https://test.org/path, then sign in."
        val urls2 = UrlExtractor.extractUrls(text2)
        assertEquals("https://test.org/path", urls2[0])
    }

    @Test
    fun testSupportedApps() {
        assertTrue(UrlExtractor.isSupportedApp("com.whatsapp"))
        assertTrue(UrlExtractor.isSupportedApp("com.whatsapp.w4b"))
        assertTrue(UrlExtractor.isSupportedApp("com.google.android.apps.messaging"))
        assertTrue(UrlExtractor.isSupportedApp("com.samsung.android.messaging"))
        assertTrue(UrlExtractor.isSupportedApp("com.android.mms"))
        assertTrue(UrlExtractor.isSupportedApp("org.telegram.messenger"))
        assertTrue(UrlExtractor.isSupportedApp("com.facebook.orca"))
        assertTrue(UrlExtractor.isSupportedApp("com.facebook.katana"))
        assertTrue(UrlExtractor.isSupportedApp("com.instagram.android"))
        assertTrue(UrlExtractor.isSupportedApp("com.android.chrome"))
        assertTrue(UrlExtractor.isSupportedApp("com.google.android.gm"))
        assertFalse(UrlExtractor.isSupportedApp("com.android.calculator2"))
    }

    @Test
    fun testSensitiveOtpFilteringAndCategoryMapping() {
        assertTrue(UrlExtractor.containsSensitiveContent(listOf("Your OTP is 492013. Visit https://bank.example/verify")))
        assertFalse(UrlExtractor.containsSensitiveContent(listOf("Check out this article: https://kotlinlang.org")))

        assertEquals("whatsapp", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.whatsapp"))
        assertEquals("instagram", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.instagram.android"))
        assertEquals("telegram", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("org.telegram.messenger"))
        assertEquals("facebook", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.facebook.katana"))
        assertEquals("chrome", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.android.chrome"))
        assertEquals("email", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.google.android.gm"))
        assertEquals("Gmail", UrlExtractor.getFriendlyAppName(null, "com.google.android.gm"))
        assertEquals("Gmail Go", UrlExtractor.getFriendlyAppName(null, "com.google.android.gm.lite"))
        assertTrue(UrlExtractor.isSupportedApp("com.google.android.gm.lite"))
    }

    @Test
    fun testGmailHtmlEntitiesUrlEncodingAndZeroWidthObfuscation() {
        val snippets = listOf(
            "Security notice &lt;https://evil-phish.xyz/login?a=1&amp;b=2&gt;",
            "Wrapper: https://www.google.com/url?q=https%3A%2F%2Fpaypa1-verify.xyz%2Fauth&sa=D",
            "Encoded: https%3A%2F%2Fmalicious-drop.top%2Fclaim",
            "Obfuscated: htt\u200Bps://account-alert.xyz/verify"
        )
        val urls = UrlExtractor.extractUrlsFromTextList(snippets)
        assertEquals(
            listOf(
                "https://evil-phish.xyz/login?a=1&b=2",
                "https://paypa1-verify.xyz/auth",
                "https://malicious-drop.top/claim",
                "https://account-alert.xyz/verify"
            ),
            urls
        )
    }

    @Test
    fun testGmailTruncatedAndHiddenUrlsHandledGracefully() {
        val truncatedHostTexts = listOf(
            "Verify account at https://secure-bank-log...",
            "Open https://login.ver...",
            "Visit https://evil…",
            "Check https://sub.domain.… now",
            "Click here to verify your account"
        )
        val result = UrlExtractor.extractUrlsFromTextList(truncatedHostTexts)
        assertTrue("Truncated hosts must never invent partial domains, got: $result", result.isEmpty())

        // When host is complete and only a long path was ellipsized, keep real host prefix safely
        val truncatedPath = UrlExtractor.extractUrls("Visit https://evil-phish.xyz/verify/longpath…")
        assertEquals(listOf("https://evil-phish.xyz/verify/longpath"), truncatedPath)
    }

    @Test
    fun testGmailMultiUrlLinesAndDuplicateAcrossExtras() {
        val gmailExtras = listOf(
            "Urgent Security Update", // EXTRA_TITLE
            "Check https://github.com/android/security", // EXTRA_TEXT
            "Please visit https://github.com/android/security and http://fake-login-alert.xyz/auth", // EXTRA_BIG_TEXT
            "Sender2  Promo: https://www.wikipedia.org and http://fake-login-alert.xyz/auth" // EXTRA_TEXT_LINES
        )
        val urls = UrlExtractor.extractUrlsFromTextList(gmailExtras)
        assertEquals(3, urls.size)
        assertEquals(
            listOf(
                "https://github.com/android/security",
                "http://fake-login-alert.xyz/auth",
                "https://www.wikipedia.org"
            ),
            urls
        )
    }

    @Test
    fun testPrivacyFilterPreservesRealOtpWhileScanningPhishingDecoyEmails() {
        // Real 2FA OTP SMS/email without phishing indicators must be skipped
        val realOtp = listOf("Your OTP is 492013. Visit https://accounts.google.com")
        assertTrue(UrlExtractor.shouldSkipForPrivacy(realOtp, UrlExtractor.extractUrlsFromTextList(realOtp)))

        // Phishing email using decoy "verification code" wording without numeric OTP must still scan URL
        val phishDecoy = listOf("Urgent: Verification code expired. Confirm account immediately at http://evil-phish.xyz/verify")
        assertFalse(UrlExtractor.shouldSkipForPrivacy(phishDecoy, UrlExtractor.extractUrlsFromTextList(phishDecoy)))
    }

    @Test
    fun testUniversalAppsSupportedWithoutHardcodedAllowlist() {
        // Known and newly added apps
        assertTrue(UrlExtractor.isSupportedApp("com.snapchat.android"))
        assertTrue(UrlExtractor.isSupportedApp("com.microsoft.office.outlook"))
        assertTrue(UrlExtractor.isSupportedApp("com.microsoft.teams"))
        assertTrue(UrlExtractor.isSupportedApp("com.discord"))
        assertTrue(UrlExtractor.isSupportedApp("com.linkedin.android"))
        assertTrue(UrlExtractor.isSupportedApp("org.thoughtcrime.securesms"))
        // Arbitrary brand-new unlisted third-party app MUST work automatically
        assertTrue(UrlExtractor.isSupportedApp("com.example.brandnewmessenger"))

        // Excluded non-messaging system utility packages stay disabled
        assertFalse(UrlExtractor.isSupportedApp("com.android.calculator2"))
        assertFalse(UrlExtractor.isSupportedApp("com.android.systemui"))
        assertFalse(UrlExtractor.isSupportedApp("com.android.settings"))

        assertEquals("email", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.microsoft.office.outlook"))
        assertEquals("sms", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("org.thoughtcrime.securesms"))
        assertEquals("other", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.snapchat.android"))
        assertEquals("other", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.linkedin.android"))
        assertEquals("other", com.example.linksaveai.data.MonitoringPreferences.getCategoryKeyForPackage("com.example.brandnewmessenger"))

        assertEquals("Snapchat", UrlExtractor.getFriendlyAppName(null, "com.snapchat.android"))
        assertEquals("Microsoft Outlook", UrlExtractor.getFriendlyAppName(null, "com.microsoft.office.outlook"))
        assertEquals("LinkedIn", UrlExtractor.getFriendlyAppName(null, "com.linkedin.android"))
    }

    @Test
    fun testUniversalExtraction_splitLinesShortenersAndUnusualCharacters() {
        // 1. Split-line URLs rejoined cleanly without merging distinct URLs or trailing prose
        val splitBody = """
            Verify your account:
            https://evil-phish.xyz/account/
            verify-login.php?id=9
            Open https://
            split-host.xyz/login
            Separate line links:
            https://www.google.com
            https://github.com/
            Please let me know tomorrow.
        """.trimIndent()
        val splitExtracted = UrlExtractor.extractUrls(splitBody)
        assertEquals(
            listOf(
                "https://evil-phish.xyz/account/verify-login.php?id=9",
                "https://split-host.xyz/login",
                "https://www.google.com",
                "https://github.com/"
            ),
            splitExtracted
        )

        // 2. Shorteners, balanced parentheses, @ userinfo, and unusual characters / IDN homograph
        val specialText = "Short: https://bit.ly/3xYz9a https://t.co/AbCd12 https://lnkd.in/eXampL3 " +
            "Wiki: https://en.wikipedia.org/wiki/Phishing_(security). " +
            "Spoof: https://paypal.com@evil-phish.xyz/claim*1 " +
            "IDN: https://exаmple.xyz/verify"
        val specialUrls = UrlExtractor.extractUrls(specialText)
        assertEquals(
            listOf(
                "https://bit.ly/3xYz9a",
                "https://t.co/AbCd12",
                "https://lnkd.in/eXampL3",
                "https://en.wikipedia.org/wiki/Phishing_(security)",
                "https://paypal.com@evil-phish.xyz/claim*1",
                "https://exаmple.xyz/verify"
            ),
            specialUrls
        )

        // 3. Diagnostic URL redaction never leaks sensitive query parameters/tokens
        val redacted = UrlExtractor.redactUrlForLog("https://evil-phish.xyz/reset?token=secret123&email=victim@gmail.com")
        assertTrue(redacted.startsWith("https://evil-phish.xyz/"))
        assertFalse(redacted.contains("secret123"))
        assertFalse(redacted.contains("victim@gmail.com"))
    }

    @Test
    fun testHardWrappedDomainSuffixAndBareWwwExtraction() {
        val wrappedGmail = """
            https://facebook-security-check.example
            .com/login
            Also check:
            https://facebook-security
            -check.example.com/verify
        """.trimIndent()
        val wrappedUrls = UrlExtractor.extractUrls(wrappedGmail)
        assertEquals(
            listOf(
                "https://facebook-security-check.example.com/login",
                "https://facebook-security-check.example.com/verify"
            ),
            wrappedUrls
        )

        val wwwText = "Friend sent www.paypal-login-check.xyz/auth (ignore contact@www.safe-mail.com)"
        val wwwUrls = UrlExtractor.extractUrls(wwwText)
        assertEquals(listOf("https://www.paypal-login-check.xyz/auth"), wwwUrls)
    }
}
