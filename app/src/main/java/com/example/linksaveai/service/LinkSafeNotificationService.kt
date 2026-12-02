package com.example.linksaveai.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.linksaveai.data.CapturedLinkItem
import com.example.linksaveai.data.CapturedLinkStorage
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.repository.LinkSafeRepository
import com.example.linksaveai.data.repository.Resource
import com.example.linksaveai.util.UrlExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android NotificationListenerService that automatically monitors incoming notifications
 * from WhatsApp, SMS, Telegram, and supported messaging applications.
 *
 * Intercepts HTTP/HTTPS URLs, triggers real-time Linear SVM ONNX analysis on the backend,
 * and immediately raises a high-priority heads-up security alert if classified as phishing.
 */
class LinkSafeNotificationService : NotificationListenerService() {

    companion object {
        private const val TAG = "LinkSafeNotification"
        const val CHANNEL_ID = NotificationAlertManager.CHANNEL_SECURITY_ALERTS
        const val EXTRA_CAPTURED_URL = "extra_captured_url"
        const val EXTRA_CAPTURED_SOURCE = "extra_captured_source"

        // Intent action for simulating or testing incoming notifications
        const val ACTION_TEST_NOTIFICATION = "com.example.linksaveai.TEST_NOTIFICATION"
        const val EXTRA_TEST_PACKAGE = "extra_test_package"
        const val EXTRA_TEST_TEXT = "extra_test_text"

        private var isServiceConnected = false

        fun isConnected(): Boolean = isServiceConnected
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository = LinkSafeRepository()

    private val testReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent ?: return
            if (intent.action == ACTION_TEST_NOTIFICATION) {
                val pkg = intent.getStringExtra(EXTRA_TEST_PACKAGE) ?: "com.whatsapp"
                val text = intent.getStringExtra(EXTRA_TEST_TEXT) ?: return
                Log.d(TAG, "Test notification broadcast received for $pkg: $text")
                handleNotificationText(pkg, listOf(text))
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        com.example.linksaveai.data.SessionManager.init(applicationContext)
        com.example.linksaveai.data.MonitoringPreferences.init(applicationContext)
        CapturedLinkStorage.init(applicationContext)
        com.example.linksaveai.data.SpamHistoryStorage.init(applicationContext)
        com.example.linksaveai.data.SecurityAlertStorage.init(applicationContext)
        NotificationAlertManager.init(applicationContext)

        val filter = IntentFilter(ACTION_TEST_NOTIFICATION)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(testReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(testReceiver, filter)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not register test receiver: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        try {
            unregisterReceiver(testReceiver)
        } catch (_: Exception) {}
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isServiceConnected = true
        Log.i(TAG, "LinkSafeNotificationService connected and monitoring incoming notifications.")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isServiceConnected = false
        Log.w(TAG, "LinkSafeNotificationService disconnected.")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn ?: return

        val packageName = sbn.packageName ?: return

        // 1. Ignore our own notifications to prevent recursive notification loops
        if (packageName == applicationContext.packageName) {
            return
        }

        // 2. Respect user monitoring ON/OFF toggle and Notification Access permission
        if (!com.example.linksaveai.data.MonitoringPreferences.isMonitoringEnabled(applicationContext) ||
            !com.example.linksaveai.util.NotificationPermissionHelper.isNotificationAccessGranted(applicationContext)) {
            return
        }

        // 3. Only monitor supported messaging, SMS, and chat applications
        if (!UrlExtractor.isSupportedApp(packageName)) {
            return
        }

        val notification = sbn.notification ?: return
        val textSnippets = UrlExtractor.extractTextSnippetsFromNotification(notification)
        if (textSnippets.isEmpty()) {
            return
        }

        // 4. Privacy filter: never inspect or capture OTPs, PINs, passwords, or sensitive codes
        if (UrlExtractor.containsSensitiveContent(textSnippets)) {
            Log.d(TAG, "Skipped sensitive OTP/credential notification from $packageName.")
            return
        }

        handleNotificationText(packageName, textSnippets)
    }

    /**
     * Core handler for detected notification text and URLs.
     * Privacy rule: Extracts ONLY HTTP/HTTPS URLs; never stores full notification message bodies.
     */
    fun handleNotificationText(packageName: String, textSnippets: List<String>) {
        if (UrlExtractor.containsSensitiveContent(textSnippets)) {
            return
        }
        val extractedUrls = UrlExtractor.extractUrlsFromTextList(textSnippets)
        if (extractedUrls.isEmpty()) {
            return
        }

        // Privacy guarantee: do not store full notification message text
        val friendlyAppName = UrlExtractor.getFriendlyAppName(applicationContext, packageName)
        com.example.linksaveai.data.MonitoringPreferences.recordActivity(friendlyAppName, applicationContext)
        Log.d(TAG, "Processing ${extractedUrls.size} link(s) from $friendlyAppName ($packageName)")

        for (url in extractedUrls) {
            val capturedItem = CapturedLinkItem(
                url = url,
                sourceApp = friendlyAppName,
                packageName = packageName,
                timestamp = System.currentTimeMillis()
            )

            // Persist locally; returns false if already captured
            val isNew = CapturedLinkStorage.saveCapturedLink(capturedItem, applicationContext)

            // Prevent repeated alert spamming if received multiple times
            if (NotificationAlertManager.wasRecentlyAlerted(url)) {
                Log.d(TAG, "URL $url was recently alerted. Skipping duplicate analysis alert.")
                continue
            }

            Log.i(TAG, "Initiating real-time Linear SVM ONNX analysis for intercepted URL: $url ($friendlyAppName)")

            // Asynchronously dispatch URL to backend for Linear SVM ONNX analysis
            serviceScope.launch {
                try {
                    val scanResult = repository.scanUrl(url, source = friendlyAppName)
                    when (scanResult) {
                        is Resource.Success -> {
                            val scanItem = scanResult.data
                            Log.i(TAG, "ML analysis completed for $url: Status=${scanItem.status}, Prediction=${scanItem.prediction}, Confidence=${scanItem.confidence}")

                            // When the ML model confirms a phishing URL, raise security alert & record URL-only metadata
                            if (scanItem.isSuspicious || scanItem.prediction.equals("phishing", ignoreCase = true)) {
                                com.example.linksaveai.data.SpamRecord.fromLinkItem(
                                    item = scanItem,
                                    originalMessage = "",
                                    sourceApp = friendlyAppName
                                )?.let { spamRecord ->
                                    com.example.linksaveai.data.SpamHistoryStorage.saveSpamRecord(spamRecord, applicationContext)
                                }
                                com.example.linksaveai.data.SecurityAlert.fromLinkItem(
                                    item = scanItem,
                                    sourceApp = friendlyAppName,
                                    originalMessage = "",
                                    isRead = false
                                )?.let { securityAlert ->
                                    com.example.linksaveai.data.SecurityAlertStorage.saveAlert(securityAlert, applicationContext)
                                }
                                NotificationAlertManager.showPhishingAlert(
                                    context = applicationContext,
                                    url = url,
                                    sourceApp = friendlyAppName,
                                    scanItem = scanItem,
                                    force = true
                                )
                            } else {
                                // Requirement 4: Do not display phishing alerts for legitimate URLs
                                Log.d(TAG, "Legitimate link verified ($url). Phishing alert suppressed.")
                            }

                            // Propagate analyzed item to ViewModel / UI
                            SharedLinkHolder.onUrlCapturedAndAnalyzed(scanItem, friendlyAppName)
                        }
                        is Resource.Error -> {
                            Log.w(TAG, "ML analysis failed for $url: ${scanResult.message}")
                            // Requirement 7: Backend unavailable: Unable to Verify. Never mark safe when analysis fails.
                            val unverifiedItem = LinkItem(
                                id = "unverified_${System.currentTimeMillis()}",
                                url = url,
                                domain = extractDomain(url),
                                status = "Unable to Verify",
                                timestamp = "Just now",
                                details = "Verification inconclusive: ${scanResult.message}",
                                prediction = "unknown",
                                confidence = 0f
                            )
                            SharedLinkHolder.onUrlCapturedAndAnalyzed(unverifiedItem, friendlyAppName)
                        }
                        is Resource.Loading -> {
                            // Background processing in flight
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error executing URL analysis: ${e.message}", e)
                    val unverifiedItem = LinkItem(
                        id = "error_${System.currentTimeMillis()}",
                        url = url,
                        domain = extractDomain(url),
                        status = "Unable to Verify",
                        timestamp = "Just now",
                        details = "Verification failed due to internal error: ${e.message}",
                        prediction = "unknown",
                        confidence = 0f
                    )
                    SharedLinkHolder.onUrlCapturedAndAnalyzed(unverifiedItem, friendlyAppName)
                }
            }
        }
    }

    private fun extractDomain(url: String): String {
        return try {
            val uri = java.net.URI(if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url")
            val host = uri.host ?: url
            if (host.startsWith("www.")) host.substring(4) else host
        } catch (_: Exception) {
            url.substringAfter("://").substringBefore("/").substringBefore("?")
        }
    }
}

/**
 * Shared in-memory event bridge to notify LinkSafeViewModel when a URL is captured and analyzed.
 */
object SharedLinkHolder {
    var listener: ((String, String) -> Unit)? = null
    var analysisListener: ((LinkItem, String) -> Unit)? = null
    var openScanResultListener: ((LinkItem) -> Unit)? = null
    var pendingOpenResult: LinkItem? = null

    fun onUrlCaptured(url: String, source: String) {
        listener?.invoke(url, source)
    }

    fun onUrlCapturedAndAnalyzed(item: LinkItem, source: String) {
        analysisListener?.invoke(item, source)
        listener?.invoke(item.url, source)
    }

    fun onOpenScanResult(item: LinkItem) {
        pendingOpenResult = item
        openScanResultListener?.invoke(item)
    }
}
