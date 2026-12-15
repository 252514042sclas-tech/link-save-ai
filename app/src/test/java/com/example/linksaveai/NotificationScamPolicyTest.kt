package com.example.linksaveai

import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.util.LocalWordingResult
import com.example.linksaveai.util.LocalWordingWarning
import com.example.linksaveai.util.MessageRiskEvaluator
import com.example.linksaveai.util.NotificationScamPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationScamPolicyTest {

    @Test
    fun scannedSuspiciousLinkWithScamWording_triggersAlertWithScamIndicators() {
        val scanItem = LinkItem(
            id = "101",
            url = "http://secure-paypa1-verify.com/login",
            domain = "secure-paypa1-verify.com",
            status = "Suspicious",
            prediction = "phishing",
            confidence = 1.0f,
            timestamp = "Just now"
        )
        val wording = MessageRiskEvaluator.analyzeMessageWording(
            "Urgent alert! Your account will be suspended. Verify immediately at http://secure-paypa1-verify.com/login"
        )

        val decision = NotificationScamPolicy.evaluateScannedNotification(
            url = scanItem.url,
            sourceApp = "WhatsApp",
            scanResult = scanItem,
            wordingResult = wording
        )

        assertTrue(decision.shouldAlert)
        assertEquals("LinkSafe AI – Scam Message & Unsafe Link", decision.alertTitle)
        assertTrue(decision.scamIndicators.isNotEmpty())
        assertTrue(decision.alertSummary.contains("WhatsApp"))
    }

    @Test
    fun scannedMaliciousLinkWithScamWording_triggersMaliciousScamAlert() {
        val scanItem = LinkItem(
            id = "102",
            url = "http://evil-drop.top/claim",
            domain = "evil-drop.top",
            status = "Malicious",
            prediction = "malicious",
            confidence = 0.99f,
            timestamp = "Just now"
        )
        val wording = LocalWordingResult(
            riskLevel = "High",
            warnings = listOf(
                LocalWordingWarning(
                    category = "Prize & Reward Scam Claim",
                    severity = "Medium",
                    indicator = "free cash reward",
                    detail = "Scam prize wording"
                )
            )
        )

        val decision = NotificationScamPolicy.evaluateScannedNotification(
            url = scanItem.url,
            sourceApp = "SMS",
            scanResult = scanItem,
            wordingResult = wording
        )

        assertTrue(decision.shouldAlert)
        assertEquals("LinkSafe AI – Malicious Scam Alert", decision.alertTitle)
        assertEquals(listOf("Prize & Reward Scam Claim"), decision.scamIndicators)
    }

    @Test
    fun scannedSafeLinkWithoutScamWording_doesNotTriggerAlert() {
        val scanItem = LinkItem(
            id = "103",
            url = "https://www.google.com",
            domain = "www.google.com",
            status = "Safe",
            prediction = "legitimate",
            confidence = 0.997f,
            timestamp = "Just now"
        )
        val wording = MessageRiskEvaluator.analyzeMessageWording("Check out https://www.google.com")

        val decision = NotificationScamPolicy.evaluateScannedNotification(
            url = scanItem.url,
            sourceApp = "WhatsApp",
            scanResult = scanItem,
            wordingResult = wording
        )

        assertFalse(decision.shouldAlert)
    }

    @Test
    fun scannedUnverifiedLinkInHighRiskScamMessage_triggersScamAlert() {
        val scanItem = LinkItem(
            id = "104",
            url = "http://unknown-unresolvable-portal.example/auth",
            domain = "unknown-unresolvable-portal.example",
            status = "Unable to Verify",
            prediction = "unknown",
            timestamp = "Just now"
        )
        val wording = MessageRiskEvaluator.analyzeMessageWording(
            "Final warning! Account suspended, confirm your identity now at http://unknown-unresolvable-portal.example/auth"
        )

        val decision = NotificationScamPolicy.evaluateScannedNotification(
            url = scanItem.url,
            sourceApp = "Telegram",
            scanResult = scanItem,
            wordingResult = wording
        )

        assertTrue(decision.shouldAlert)
        assertEquals("LinkSafe AI – Scam Message Alert", decision.alertTitle)
        assertTrue(decision.scamIndicators.isNotEmpty())
    }

    @Test
    fun scannedUnverifiedLinkWithoutScamWording_doesNotTriggerFalseAlarm() {
        val scanItem = LinkItem(
            id = "105",
            url = "https://example.com",
            domain = "example.com",
            status = "Unable to Verify",
            prediction = "unknown",
            timestamp = "Just now"
        )
        val wording = MessageRiskEvaluator.analyzeMessageWording("See example page https://example.com")

        val decision = NotificationScamPolicy.evaluateScannedNotification(
            url = scanItem.url,
            sourceApp = "Chrome",
            scanResult = scanItem,
            wordingResult = wording
        )

        assertFalse(decision.shouldAlert)
    }

    @Test
    fun offlineEvaluation_flagsScamNotificationAndIgnoresBenignHttpsLink() {
        val scamWording = MessageRiskEvaluator.analyzeMessageWording(
            "Urgent! Your account will be suspended. Click http://secure-paypa1-verify.com/login"
        )
        val scamDecision = NotificationScamPolicy.evaluateOfflineNotification(
            url = "http://secure-paypa1-verify.com/login",
            sourceApp = "WhatsApp",
            wordingResult = scamWording
        )
        assertTrue(scamDecision.shouldAlert)

        val benignWording = MessageRiskEvaluator.analyzeMessageWording("Check out https://www.google.com")
        val benignDecision = NotificationScamPolicy.evaluateOfflineNotification(
            url = "https://www.google.com",
            sourceApp = "WhatsApp",
            wordingResult = benignWording
        )
        assertFalse(benignDecision.shouldAlert)
    }

    @Test
    fun gmailNotificationPolicy_alertsOnSuspiciousUrlAndSilentOnSafeUrl() {
        val suspiciousGmailItem = LinkItem(
            id = "201",
            url = "http://facebook-login-security.example.com/verify-account",
            domain = "facebook-login-security.example.com",
            status = "Suspicious",
            prediction = "phishing",
            confidence = 0.999f,
            timestamp = "Just now"
        )
        val suspiciousWording = MessageRiskEvaluator.analyzeMessageWording(
            "Security alert: verify your account immediately at http://facebook-login-security.example.com/verify-account"
        )
        val suspiciousDecision = NotificationScamPolicy.evaluateScannedNotification(
            url = suspiciousGmailItem.url,
            sourceApp = "Gmail",
            scanResult = suspiciousGmailItem,
            wordingResult = suspiciousWording
        )
        assertTrue(suspiciousDecision.shouldAlert)
        assertTrue(suspiciousDecision.alertSummary.contains("Gmail"))

        val safeGmailItem = LinkItem(
            id = "202",
            url = "https://www.wikipedia.org",
            domain = "www.wikipedia.org",
            status = "Safe",
            prediction = "legitimate",
            confidence = 0.98f,
            timestamp = "Just now"
        )
        val safeWording = MessageRiskEvaluator.analyzeMessageWording(
            "Study notes available at https://www.wikipedia.org"
        )
        val safeDecision = NotificationScamPolicy.evaluateScannedNotification(
            url = safeGmailItem.url,
            sourceApp = "Gmail",
            scanResult = safeGmailItem,
            wordingResult = safeWording
        )
        assertFalse(safeDecision.shouldAlert)
    }

    @Test
    fun lowMlRiskWithUnableToVerifyAndScamWording_triggersAlertForDiscord() {
        val unverifiedMlLow = LinkItem(
            id = "301",
            url = "http://discord-nitro-gift.top/claim",
            domain = "discord-nitro-gift.top",
            status = "Safe",
            prediction = "legitimate",
            verificationStatus = "Unable to Verify",
            confidence = 0.789f,
            timestamp = "Just now"
        )
        val scamWording = MessageRiskEvaluator.analyzeMessageWording(
            "Urgent alert! Verify account at http://discord-nitro-gift.top/claim"
        )
        val decision = NotificationScamPolicy.evaluateScannedNotification(
            url = unverifiedMlLow.url,
            sourceApp = "Discord",
            scanResult = unverifiedMlLow,
            wordingResult = scamWording
        )
        assertTrue(decision.shouldAlert)
        assertEquals("LinkSafe AI – Scam Message Alert", decision.alertTitle)
    }
}
