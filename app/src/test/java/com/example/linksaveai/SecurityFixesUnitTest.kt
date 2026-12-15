package com.example.linksaveai

import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.NotificationDto
import com.example.linksaveai.data.SecurityAlert
import com.example.linksaveai.ui.screens.computeUniqueBlockedThreatsCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityFixesUnitTest {

    @Test
    fun threatRadar_deduplicatesIdenticalThreatUrlsAcrossScansAndAlerts() {
        val detections = listOf(
            LinkItem(
                id = "1",
                url = "https://paypal-verify-alert.xyz/login/",
                domain = "paypal-verify-alert.xyz",
                status = "Suspicious",
                timestamp = "Just now"
            ),
            LinkItem(
                id = "2",
                url = "https://malware-host.top/payload",
                domain = "malware-host.top",
                status = "Malicious",
                timestamp = "Just now"
            ),
            LinkItem(
                id = "3",
                url = "https://github.com",
                domain = "github.com",
                status = "Safe",
                timestamp = "Just now"
            )
        )
        val alerts = listOf(
            SecurityAlert(
                id = "a1",
                detectedUrl = "https://paypal-verify-alert.xyz/login",
                domain = "paypal-verify-alert.xyz",
                status = "Suspicious",
                prediction = "phishing"
            ),
            SecurityAlert(
                id = "a2",
                detectedUrl = "https://extra-sms-phish.xyz/claim",
                domain = "extra-sms-phish.xyz",
                status = "Suspicious",
                prediction = "phishing"
            ),
            SecurityAlert(
                id = "api_3",
                detectedUrl = "Security Advisory",
                domain = "Security Advisory",
                status = "Advisory",
                prediction = "legitimate"
            )
        )

        // Two threats in detections + one unique new alert (excluding the duplicate URL and advisory)
        assertEquals(3, computeUniqueBlockedThreatsCount(detections, alerts))
    }

    @Test
    fun securityAlert_mapsNotificationDtoAccurately() {
        val alertDto = NotificationDto(
            id = 42,
            userId = 10,
            title = "Suspicious Link Detected",
            message = "WhatsApp scan (Suspicious): http://free-prize-win.xyz/login",
            type = "ALERT",
            isUnread = 1,
            formattedTime = "Dec 04, 08:30 AM"
        )
        val mapped = SecurityAlert.fromNotificationDto(alertDto)
        assertEquals("api_42", mapped.id)
        assertEquals("http://free-prize-win.xyz/login", mapped.detectedUrl)
        assertEquals("free-prize-win.xyz", mapped.domain)
        assertEquals("WhatsApp", mapped.sourceApp)
        assertEquals("Suspicious", mapped.status)
        assertEquals("High", mapped.riskLevel)
        assertFalse(mapped.isRead)
        assertTrue(mapped.isSuspiciousLink)

        val readMaliciousDto = NotificationDto(
            id = 43,
            userId = 10,
            title = "Malicious Link Detected",
            message = "Manual scan (Malicious): https://evil.top/drop",
            type = "ALERT",
            isUnread = 0,
            formattedTime = "Dec 04, 08:31 AM"
        )
        val mappedMal = SecurityAlert.fromNotificationDto(readMaliciousDto)
        assertEquals("Malicious", mappedMal.status)
        assertTrue(mappedMal.isRead)
        assertTrue(mappedMal.isSuspiciousLink)
    }

    @Test
    fun incomingLinkDto_parsesOldServerTimestampWithoutPoisoningRecentDedup() {
        val oldRemote = com.example.linksaveai.data.IncomingLinkDto(
            id = 31,
            url = "http://facebook-login-security.example.com/verify-account",
            domain = "facebook-login-security.example.com",
            sourceApp = "Gmail",
            packageName = "com.google.android.gm",
            status = "Suspicious",
            receivedAt = "Dec 09, 2026 12:52 PM",
            receivedAtIso = "2026-12-09 12:52:17"
        )
        val captured = oldRemote.toCapturedLinkItem()
        val tenMinutesAgo = System.currentTimeMillis() - (10 * 60 * 1000L)
        assertTrue(
            "Synced old item timestamp (${captured.timestamp}) must not default to now",
            captured.timestamp in 1L until tenMinutesAgo
        )

        val unparseable = com.example.linksaveai.data.IncomingLinkDto(
            id = 32,
            url = "https://example.com",
            receivedAt = "Unknown time",
            receivedAtIso = null
        )
        assertEquals(0L, unparseable.toCapturedLinkItem().timestamp)
    }
}
