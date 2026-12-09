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
    }
}
