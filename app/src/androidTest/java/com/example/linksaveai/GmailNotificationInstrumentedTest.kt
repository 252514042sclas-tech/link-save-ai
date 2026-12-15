package com.example.linksaveai

import android.app.Notification
import android.app.Person
import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.URLSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.data.CapturedLinkStorage
import com.example.linksaveai.data.IncomingLinkDto
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.MonitoringPreferences
import com.example.linksaveai.service.NotificationAlertManager
import com.example.linksaveai.util.UrlExtractor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GmailNotificationInstrumentedTest {

    private lateinit var appContext: Context

    @Before
    fun setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().targetContext
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
                    "pm grant ${appContext.packageName} android.permission.POST_NOTIFICATIONS"
                ).close()
            }
        } catch (_: Exception) {}
        MonitoringPreferences.init(appContext)
        CapturedLinkStorage.init(appContext)
        CapturedLinkStorage.clearCapturedLinks(appContext)
        NotificationAlertManager.init(appContext)
        NotificationAlertManager.clearAlertHistory()
    }

    @After
    fun tearDown() {
        CapturedLinkStorage.clearCapturedLinks(appContext)
        NotificationAlertManager.clearAlertHistory()
    }

    @Test
    fun bigTextAndTitleGmailNotification_extractsUrlsAndHtmlEntities() {
        val style = Notification.BigTextStyle()
            .setBigContentTitle("Urgent Security Notice")
            .bigText("Please review &lt;https://account-alert.xyz/verify?ref=1&amp;src=gm&gt; immediately.")

        val notification = Notification.Builder(appContext, NotificationAlertManager.CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Security Team")
            .setContentText("Action needed: https://safe-portal.org/info")
            .setStyle(style)
            .build()

        val snippets = UrlExtractor.extractTextSnippetsFromNotification(notification)
        val urls = UrlExtractor.extractUrlsFromTextList(snippets)

        assertTrue(urls.contains("https://safe-portal.org/info"))
        assertTrue(urls.contains("https://account-alert.xyz/verify?ref=1&src=gm"))
        assertEquals(2, urls.size)
    }

    @Test
    fun inboxStyleGmailNotification_extractsMultipleUrlsAndIgnoresTruncatedHosts() {
        val style = Notification.InboxStyle()
            .setBigContentTitle("3 new emails")
            .addLine("Alice  Compare https://www.wikipedia.org and http://evil-drop.top/claim")
            .addLine("Bob  Truncated preview https://partial-doma...")
            .addLine("Carol  No link in this email")

        val notification = Notification.Builder(appContext, NotificationAlertManager.CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Gmail")
            .setContentText("3 new messages")
            .setStyle(style)
            .build()

        val lines = UrlExtractor.extractInboxLines(notification)
        assertEquals(3, lines.size)

        val urls = UrlExtractor.extractUrlsFromNotification(notification)
        assertEquals(listOf("https://www.wikipedia.org", "http://evil-drop.top/claim"), urls)
    }

    @Test
    fun messagingStyleNotification_extractsExtraMessagesUrls() {
        val sender = Person.Builder().setName("Remote Sender").build()
        val style = Notification.MessagingStyle(sender)
            .addMessage(
                "Verify here: https://www.google.com/url?q=https%3A%2F%2Fpaypa1-verify.xyz%2Fauth&sa=D",
                System.currentTimeMillis(),
                sender
            )

        val notification = Notification.Builder(appContext, NotificationAlertManager.CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setStyle(style)
            .build()

        val urls = UrlExtractor.extractUrlsFromNotification(notification)
        assertEquals(listOf("https://paypa1-verify.xyz/auth"), urls)
    }

    @Test
    fun spannedUrlSpanInGmailNotification_extractsHiddenHref() {
        val anchorText = SpannableString("Click here to verify your Gmail account")
        anchorText.setSpan(
            URLSpan("http://evil-phish.xyz/login"),
            0,
            10,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        val notification = Notification.Builder(appContext, NotificationAlertManager.CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Account Support")
            .setContentText("Click here")
            .setStyle(Notification.BigTextStyle().bigText(anchorText))
            .build()

        val urls = UrlExtractor.extractUrlsFromNotification(notification)
        assertEquals(listOf("http://evil-phish.xyz/login"), urls)
    }

    @Test
    fun crossAppWhatsAppThenGmail_andDuplicateSuppression_worksCorrectly() {
        val url = "https://facebook-login-security.example/verify-account"
        val now = System.currentTimeMillis()

        // 1. WhatsApp captures URL first
        val waSaved = CapturedLinkStorage.saveCapturedLink(
            CapturedLinkItem(
                url = url,
                sourceApp = "WhatsApp",
                packageName = "com.whatsapp",
                timestamp = now
            ),
            appContext
        )
        assertTrue("WhatsApp capture should succeed", waSaved)

        // 2. Same URL arriving via Gmail shortly after MUST NOT be blocked by WhatsApp entry
        val gmailSaved = CapturedLinkStorage.saveCapturedLink(
            CapturedLinkItem(
                url = url,
                sourceApp = "Gmail",
                packageName = "com.google.android.gm",
                timestamp = now + 500
            ),
            appContext
        )
        assertTrue("Gmail capture of same URL after WhatsApp must succeed", gmailSaved)

        // 3. Duplicate Gmail notification within 20s burst MUST be suppressed
        val gmailDupSaved = CapturedLinkStorage.saveCapturedLink(
            CapturedLinkItem(
                url = url,
                sourceApp = "Gmail",
                packageName = "com.google.android.gm",
                timestamp = now + 1000
            ),
            appContext
        )
        assertFalse("Duplicate Gmail burst notification must be suppressed", gmailDupSaved)

        // 3b. Repeat suspicious link arriving later (> 20s burst window) MUST be captured so user gets alerted again
        CapturedLinkStorage.clearCapturedLinks(appContext)
        val thirtySecondsAgo = System.currentTimeMillis() - 30_000L
        assertTrue(
            CapturedLinkStorage.saveCapturedLink(
                CapturedLinkItem(url = url, sourceApp = "WhatsApp", packageName = "com.whatsapp", timestamp = thirtySecondsAgo),
                appContext
            )
        )
        assertTrue(
            CapturedLinkStorage.saveCapturedLink(
                CapturedLinkItem(url = url, sourceApp = "Gmail", packageName = "com.google.android.gm", timestamp = thirtySecondsAgo),
                appContext
            )
        )
        val repeatAfterBurst = CapturedLinkStorage.saveCapturedLink(
            CapturedLinkItem(
                url = url,
                sourceApp = "Gmail",
                packageName = "com.google.android.gm",
                timestamp = System.currentTimeMillis()
            ),
            appContext
        )
        assertTrue("Repeat Gmail link after 20s burst window must re-trigger capture & alert", repeatAfterBurst)
        assertTrue(
            "Cross-app WhatsApp item must remain preserved alongside Gmail item",
            CapturedLinkStorage.getCapturedLinks(appContext).any { it.sourceApp == "WhatsApp" && it.url == url }
        )

        // 4. Synced old server record must NOT poison future Gmail captures
        CapturedLinkStorage.clearCapturedLinks(appContext)
        val oldRemoteUrl = "http://facebook-login-security.example.com/verify-account"
        val oldDto = IncomingLinkDto(
            id = 31,
            url = oldRemoteUrl,
            sourceApp = "Gmail",
            packageName = "com.google.android.gm",
            status = "Suspicious",
            receivedAt = "Dec 09, 2026 12:52 PM",
            receivedAtIso = "2026-12-09 12:52:17"
        )
        CapturedLinkStorage.updateFromRemoteSync(listOf(oldDto.toCapturedLinkItem()), appContext)
        val newGmailAfterOldSync = CapturedLinkStorage.saveCapturedLink(
            CapturedLinkItem(
                url = oldRemoteUrl,
                sourceApp = "Gmail",
                packageName = "com.google.android.gm",
                timestamp = now + 2000
            ),
            appContext
        )
        assertTrue("Old synced backend entry must not block today's Gmail notification", newGmailAfterOldSync)
    }

    @Test
    fun notificationAlertManager_tracksCrossAppAlertsSeparately() {
        val url = "http://secure-paypa1-verify.com/login"
        val scanItem = LinkItem(
            id = "901",
            url = url,
            domain = "secure-paypa1-verify.com",
            status = "Suspicious",
            prediction = "phishing",
            confidence = 0.99f,
            timestamp = "Just now"
        )

        NotificationAlertManager.showPhishingAlert(
            context = appContext,
            url = url,
            sourceApp = "WhatsApp",
            scanItem = scanItem,
            force = false
        )

        assertTrue(NotificationAlertManager.wasRecentlyAlerted(url, "WhatsApp"))
        assertFalse("Gmail alert cooldown must be independent from WhatsApp", NotificationAlertManager.wasRecentlyAlerted(url, "Gmail"))
    }

    @Test
    fun universalNotification_customExtrasWearableAndCrossAppCapture() {
        val pageNotification = Notification.Builder(appContext, NotificationAlertManager.CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Outlook Message")
            .setContentText("Details inside: https://outlook-phish-page.xyz/auth")
            .build()

        val wearableExtender = android.os.Bundle().apply {
            putParcelableArrayList("pages", arrayListOf(pageNotification))
        }
        val mainNotification = Notification.Builder(appContext, NotificationAlertManager.CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Outlook")
            .setContentText("New message")
            .addExtras(android.os.Bundle().apply {
                putBundle("android.wearable.EXTENSIONS", wearableExtender)
                putString("custom_app_preview", "Backup check: https://bit.ly/4abcXYZ")
            })
            .build()

        val urls = UrlExtractor.extractUrlsFromNotification(mainNotification)
        assertTrue(urls.contains("https://outlook-phish-page.xyz/auth"))
        assertTrue(urls.contains("https://bit.ly/4abcXYZ"))

        // Cross-app capture of identical URL across WhatsApp, Gmail, Instagram, Snapchat, Outlook
        val shared = "https://universal-cross-app-test.xyz/verify"
        val now = System.currentTimeMillis()
        val apps = listOf(
            "com.whatsapp" to "WhatsApp",
            "com.google.android.gm" to "Gmail",
            "com.instagram.android" to "Instagram",
            "com.snapchat.android" to "Snapchat",
            "com.microsoft.office.outlook" to "Microsoft Outlook"
        )
        apps.forEachIndexed { idx, (pkg, label) ->
            assertTrue(
                "Cross-app capture failed for $label",
                CapturedLinkStorage.saveCapturedLink(
                    CapturedLinkItem(url = shared, sourceApp = label, packageName = pkg, timestamp = now + idx),
                    appContext
                )
            )
        }
        assertFalse(
            "Duplicate notification from Microsoft Outlook must be suppressed",
            CapturedLinkStorage.saveCapturedLink(
                CapturedLinkItem(url = shared, sourceApp = "Microsoft Outlook", packageName = "com.microsoft.office.outlook", timestamp = now + 50),
                appContext
            )
        )
    }
}
