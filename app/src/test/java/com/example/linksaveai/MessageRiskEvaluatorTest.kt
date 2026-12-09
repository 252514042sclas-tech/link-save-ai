package com.example.linksaveai

import com.example.linksaveai.util.MessageRiskEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageRiskEvaluatorTest {

    @Test
    fun combinedRisk_highMessageRiskOverridesLowRiskUrl_testB() {
        val assessment = MessageRiskEvaluator.assessCombinedRisk(
            messageRiskLevel = "High",
            urlStatuses = listOf("Safe"),
            urlVerificationStatuses = listOf("Demonstration Domain / Not Verified")
        )
        assertEquals("Suspicious", assessment)
    }

    @Test
    fun combinedRisk_suspiciousUrlOverridesNormalWording_testE() {
        val assessment = MessageRiskEvaluator.assessCombinedRisk(
            messageRiskLevel = "Low",
            urlStatuses = listOf("Suspicious"),
            urlVerificationStatuses = listOf("Flagged Suspicious")
        )
        assertEquals("Suspicious", assessment)
    }

    @Test
    fun combinedRisk_normalMessageWithoutUrlsReturnsLowRisk_testA() {
        val assessment = MessageRiskEvaluator.assessCombinedRisk(
            messageRiskLevel = "Low",
            urlStatuses = emptyList(),
            urlVerificationStatuses = emptyList()
        )
        assertEquals("Low Risk", assessment)
    }

    @Test
    fun combinedRisk_normalMessageWithDemoDomainReturnsUnableToVerify_testD() {
        val assessment = MessageRiskEvaluator.assessCombinedRisk(
            messageRiskLevel = "Low",
            urlStatuses = listOf("Unable to Verify"),
            urlVerificationStatuses = listOf("Demonstration Domain / Not Verified")
        )
        assertEquals("Unable to Verify", assessment)
    }

    @Test
    fun demonstrationDomainDetection_identifiesReservedDomains() {
        assertTrue(MessageRiskEvaluator.isDemonstrationDomain("https://example.com"))
        assertTrue(MessageRiskEvaluator.isDemonstrationDomain("www.example.org"))
        assertTrue(MessageRiskEvaluator.isDemonstrationDomain("sub.example.net"))
        assertTrue(MessageRiskEvaluator.isDemonstrationDomain("portal.test"))
        assertFalse(MessageRiskEvaluator.isDemonstrationDomain("https://www.google.com"))
        assertFalse(MessageRiskEvaluator.isDemonstrationDomain("https://github.com"))
    }

    @Test
    fun wordingAnalysis_detectsPrizeUrgencySuspensionAndPaymentWithoutContaminatingUrls() {
        val testA = MessageRiskEvaluator.analyzeMessageWording(
            "Hey! How are you? We are meeting tomorrow at college. See you there!"
        )
        assertEquals("Low", testA.riskLevel)
        assertTrue(testA.warnings.isEmpty())

        val testB = MessageRiskEvaluator.analyzeMessageWording(
            "URGENT! Your account will be suspended today. Verify your account immediately at https://example.com"
        )
        assertEquals("High", testB.riskLevel)
        assertTrue(testB.warnings.any { it.category == "Account Suspension Threat" })

        val testC = MessageRiskEvaluator.analyzeMessageWording(
            "Congratulations! You have won a free prize. Claim your reward immediately!"
        )
        assertEquals("High", testC.riskLevel)
        assertTrue(testC.warnings.any { it.category == "Prize & Reward Scam Claim" })

        val paymentMsg = MessageRiskEvaluator.analyzeMessageWording(
            "Please send payment now for the processing fee."
        )
        assertEquals("High", paymentMsg.riskLevel)
        assertTrue(paymentMsg.warnings.any { it.category == "Suspicious Payment Request" })

        // Test E: normal wording containing login/verify inside URL must keep Layer 1 Low
        val testE = MessageRiskEvaluator.analyzeMessageWording(
            "Please check this website: http://secure-paypa1-verify.com/login"
        )
        assertEquals("Low", testE.riskLevel)
    }

    @Test
    fun candidateUrlExtraction_deduplicatesAndHandlesMultipleAndUnsupportedUrls() {
        val urls = MessageRiskEvaluator.extractUniqueCandidateUrls(
            "Check https://example.com, https://example.com/ and http://test-site.org/path plus ftp://files.org/a!"
        )
        assertEquals(3, urls.size)
        assertEquals("https://example.com", urls[0])
        assertEquals("http://test-site.org/path", urls[1])
        assertEquals("ftp://files.org/a", urls[2])

        val sameDup = MessageRiskEvaluator.extractUniqueCandidateUrls(
            "Open https://example.com. Wait, open https://EXAMPLE.com again!"
        )
        assertEquals(1, sameDup.size)
        assertEquals("https://example.com", sameDup[0])
    }
}
