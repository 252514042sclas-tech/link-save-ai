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
import com.example.linksaveai.data.MonitoringPreferences
import com.example.linksaveai.data.SessionManager
import com.example.linksaveai.data.SpamHistoryStorage
import com.example.linksaveai.data.SpamRecord
import com.example.linksaveai.data.repository.LinkSafeRepository
import com.example.linksaveai.data.repository.Resource
import com.example.linksaveai.util.LocalWordingResult
import com.example.linksaveai.util.MessageRiskEvaluator
import com.example.linksaveai.util.NotificationPermissionHelper
import com.example.linksaveai.util.NotificationScamPolicy
import com.example.linksaveai.util.NotificationThreatDecision
import com.example.linksaveai.util.UrlExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android NotificationListenerService monitoring user-selected apps
 * (WhatsApp, Instagram, Telegram, Facebook, Chrome, SMS, etc.).
 *
 * Security & Privacy Guarantees:
 * - Only operates when Notification Access is granted AND master monitoring + app filter are enabled.
 * - Extracts ONLY HTTP/HTTPS URLs; ignores notifications without URLs and OTP/PIN/password texts.
 * - Never collects or stores complete private conversations.
 * - Never automatically opens received URLs.
 * - Queues captured URLs as 'Pending' in the authenticated PHP backend (/api/incoming-links)
 *   so the user manually triggers Linear SVM ONNX Scanning on demand.
 */
class LinkSafeNotificationService : NotificationListenerService() {

    companion object {
        private const val TAG = "LinkSafeNotification"
        const val CHANNEL_ID = NotificationAlertManager.CHANNEL_SECURITY_ALERTS
        const val EXTRA_CAPTURED_URL = "extra_captured_url"
        const val EXTRA_CAPTURED_SOURCE = "extra_captured_source"

        // Intent action for simulating or testing incoming notifications on emulator/device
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
                if (!MonitoringPreferences.isMonitoringEnabled(applicationContext)) {
                    Log.d(TAG, "Monitoring disabled by user; ignoring test notification.")
                    return
                }
                val pkg = intent.getStringExtra(EXTRA_TEST_PACKAGE) ?: "com.whatsapp"
                val text = intent.getStringExtra(EXTRA_TEST_TEXT) ?: return
                if (!MonitoringPreferences.isPackageAllowedByUser(pkg, applicationContext)) {
                    Log.d(TAG, "App package $pkg is disabled in monitoring preferences; ignoring.")
                    return
                }
                Log.d(TAG, "Test notification broadcast received for $pkg")
                handleNotificationText(pkg, listOf(text))
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        MonitoringPreferences.init(applicationContext)
        serviceScope.launch {
            SessionManager.ensureInitialized(applicationContext)
            CapturedLinkStorage.init(applicationContext)
            SpamHistoryStorage.init(applicationContext)
            NotificationAlertManager.init(applicationContext)
        }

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
        Log.i(TAG, "LinkSafeNotificationService connected and ready.")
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

        // 1. Ignore LinkSafe AI's own notifications
        if (packageName == applicationContext.packageName) {
            return
        }

        // 2. Respect master toggle AND Android Notification Access permission
        if (!MonitoringPreferences.isMonitoringEnabled(applicationContext) ||
            !NotificationPermissionHelper.isNotificationAccessGranted(applicationContext)
        ) {
            return
        }

        // 3. Respect supported apps AND per-app user toggle preferences
        if (!UrlExtractor.isSupportedApp(packageName) ||
            !MonitoringPreferences.isPackageAllowedByUser(packageName, applicationContext)
        ) {
            return
        }

        val notification = sbn.notification ?: return
        val textSnippets = UrlExtractor.extractTextSnippetsFromNotification(notification)
        if (textSnippets.isEmpty()) {
            return
        }

        // 4. Privacy filter: skip OTPs, PINs, passwords, CVVs
        if (UrlExtractor.containsSensitiveContent(textSnippets)) {
            Log.d(TAG, "Skipped sensitive OTP/credential notification from $packageName.")
            return
        }

        handleNotificationText(packageName, textSnippets)
    }

    /**
     * Extracts ONLY HTTP/HTTPS URLs from notification snippets, deduplicates them,
     * never stores full message content, and queues each URL as 'Pending' in PHP backend + local queue.
     */
    fun handleNotificationText(packageName: String, textSnippets: List<String>) {
        if (UrlExtractor.containsSensitiveContent(textSnippets)) {
            return
        }

        // Extract HTTP/HTTPS URLs only; notifications without URLs are ignored
        val extractedUrls = UrlExtractor.extractUrlsFromTextList(textSnippets)
            .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            .distinctBy { it.lowercase() }

        if (extractedUrls.isEmpty()) {
            return
        }

        // Analyze message wording strictly in memory (never stored on disk or backend DB)
        val wordingResult = MessageRiskEvaluator.analyzeMessageWording(textSnippets.joinToString(" "))
        val friendlyAppName = UrlExtractor.getFriendlyAppName(applicationContext, packageName)
        MonitoringPreferences.recordActivity(friendlyAppName, applicationContext)
        Log.d(
            TAG,
            "Detected ${extractedUrls.size} HTTP/HTTPS URL(s) from $friendlyAppName ($packageName), wordingRisk=${wordingResult.riskLevel}"
        )

        val nowMillis = System.currentTimeMillis()
        val formattedTime = try {
            java.text.SimpleDateFormat("MMM dd, yyyy hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(nowMillis))
        } catch (_: Exception) {
            "Just now"
        }

        for (url in extractedUrls) {
            val capturedItem = CapturedLinkItem(
                url = url,
                sourceApp = friendlyAppName,
                packageName = packageName,
                timestamp = nowMillis,
                formattedTime = formattedTime,
                status = "Pending",
                isHttps = url.startsWith("https://", ignoreCase = true),
                isAnalysed = false
            )

            // Persist locally with duplicate suppression (skip repeats within 10 minutes)
            val isNewLocal = CapturedLinkStorage.saveCapturedLink(capturedItem, applicationContext)
            if (!isNewLocal) {
                Log.d(TAG, "Duplicate incoming URL skipped: $url")
                continue
            }

            SharedLinkHolder.onIncomingLinkCaptured(capturedItem)

            // Automatically analyze incoming link via authenticated PHP + Linear SVM ONNX backend
            // and immediately alert + vibrate when the link is unsafe or scam context is unverified.
            serviceScope.launch {
                analyzeIncomingNotificationLink(
                    url = url,
                    friendlyAppName = friendlyAppName,
                    packageName = packageName,
                    capturedItem = capturedItem,
                    wordingResult = wordingResult
                )
            }
        }
    }

    private suspend fun analyzeIncomingNotificationLink(
        url: String,
        friendlyAppName: String,
        packageName: String,
        capturedItem: CapturedLinkItem,
        wordingResult: LocalWordingResult
    ) {
        try {
            SessionManager.ensureInitialized(applicationContext)
            if (!SessionManager.isLoggedIn()) {
                Log.d(TAG, "User not authenticated; running offline scam notification policy.")
                val offlineDecision = NotificationScamPolicy.evaluateOfflineNotification(url, friendlyAppName, wordingResult)
                if (offlineDecision.shouldAlert) {
                    val offlineItem = buildOfflineThreatItem(url, friendlyAppName, offlineDecision)
                    persistAndTriggerAlert(offlineItem, friendlyAppName, offlineDecision)
                }
                return
            }

            var syncedCaptured = capturedItem
            when (val createRes = repository.createIncomingLink(url, friendlyAppName, packageName)) {
                is Resource.Success -> {
                    syncedCaptured = createRes.data.item.toCapturedLinkItem()
                    CapturedLinkStorage.updateCapturedItem(syncedCaptured, applicationContext)
                    SharedLinkHolder.onIncomingLinkCaptured(syncedCaptured)
                    Log.i(TAG, "Synced incoming URL #${syncedCaptured.remoteId} to PHP backend (${syncedCaptured.status})")
                }
                is Resource.Error -> {
                    Log.w(TAG, "Could not queue incoming URL (${createRes.message}); falling back to direct scan.")
                }
                is Resource.Loading -> {}
            }

            val remoteId = syncedCaptured.remoteId
            var scannedLink: LinkItem? = null
            var updatedCaptured: CapturedLinkItem? = null

            if (remoteId != null) {
                when (val scanRes = repository.scanIncomingLink(remoteId)) {
                    is Resource.Success -> {
                        scannedLink = scanRes.data.scan.toLinkItem()
                        updatedCaptured = scanRes.data.item.toCapturedLinkItem()
                    }
                    is Resource.Error -> {
                        Log.w(TAG, "scanIncomingLink failed (${scanRes.message}); falling back to offline policy.")
                    }
                    is Resource.Loading -> {}
                }
            } else {
                when (val directRes = repository.scanUrl(url, source = friendlyAppName)) {
                    is Resource.Success -> {
                        scannedLink = directRes.data
                        updatedCaptured = syncedCaptured.copy(
                            scanId = scannedLink.id.toIntOrNull(),
                            status = scannedLink.status,
                            confidence = scannedLink.confidence,
                            confidenceCalibrated = scannedLink.confidenceCalibrated,
                            detectionMethod = scannedLink.detectionMethod,
                            explanation = scannedLink.details,
                            xaiReasons = scannedLink.xaiReasons,
                            isAnalysed = true
                        )
                    }
                    is Resource.Error -> {
                        Log.w(TAG, "Direct scanUrl failed (${directRes.message}); falling back to offline policy.")
                    }
                    is Resource.Loading -> {}
                }
            }

            if (scannedLink != null && updatedCaptured != null) {
                CapturedLinkStorage.updateCapturedItem(updatedCaptured, applicationContext)
                SharedLinkHolder.onIncomingLinkCaptured(updatedCaptured)
                SharedLinkHolder.onUrlCapturedAndAnalyzed(scannedLink, friendlyAppName)

                val decision = NotificationScamPolicy.evaluateScannedNotification(
                    url = url,
                    sourceApp = friendlyAppName,
                    scanResult = scannedLink,
                    wordingResult = wordingResult
                )
                if (decision.shouldAlert) {
                    persistAndTriggerAlert(scannedLink, friendlyAppName, decision)
                }
            } else {
                val offlineDecision = NotificationScamPolicy.evaluateOfflineNotification(url, friendlyAppName, wordingResult)
                if (offlineDecision.shouldAlert) {
                    val offlineItem = buildOfflineThreatItem(url, friendlyAppName, offlineDecision)
                    persistAndTriggerAlert(offlineItem, friendlyAppName, offlineDecision)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing incoming notification link: ${e.message}", e)
        }
    }

    private fun buildOfflineThreatItem(
        url: String,
        sourceApp: String,
        decision: NotificationThreatDecision
    ): LinkItem {
        val domain = try {
            android.net.Uri.parse(url).host?.ifBlank { url } ?: url
        } catch (_: Exception) {
            url
        }
        return LinkItem(
            id = "offline_${System.currentTimeMillis()}",
            url = url,
            domain = domain,
            status = "Unable to Verify",
            timestamp = "Just now",
            details = decision.alertSummary,
            prediction = "unknown",
            confidence = 0f,
            confidenceCalibrated = false,
            detectionMethod = "Local Scam & URL Heuristic (Offline)",
            modelName = "Offline Heuristic Guard",
            source = sourceApp,
            xaiReasons = decision.scamIndicators
        )
    }

    private fun persistAndTriggerAlert(
        scanItem: LinkItem,
        sourceApp: String,
        decision: NotificationThreatDecision
    ) {
        if (scanItem.isThreat ||
            scanItem.prediction.equals("phishing", ignoreCase = true) ||
            scanItem.prediction.equals("malicious", ignoreCase = true)
        ) {
            SpamRecord.fromLinkItem(
                item = scanItem,
                originalMessage = "",
                sourceApp = sourceApp
            )?.let { spamRecord ->
                SpamHistoryStorage.saveSpamRecord(spamRecord, applicationContext)
            }
        }

        if (MonitoringPreferences.arePushAlertsEnabled(applicationContext)) {
            NotificationAlertManager.showPhishingAlert(
                context = applicationContext,
                url = scanItem.url,
                sourceApp = sourceApp,
                scanItem = scanItem,
                force = false,
                alertTitle = decision.alertTitle,
                alertSummary = decision.alertSummary,
                scamIndicators = decision.scamIndicators
            )
        }
    }
}

/**
 * Shared in-memory event bridge between LinkSafeNotificationService and UI/ViewModel.
 */
object SharedLinkHolder {
    var listener: ((String, String) -> Unit)? = null
    var incomingLinkListener: ((CapturedLinkItem) -> Unit)? = null
    var analysisListener: ((LinkItem, String) -> Unit)? = null
    var openScanResultListener: ((LinkItem) -> Unit)? = null
    var pendingOpenResult: LinkItem? = null
    var pendingCapturedLink: Pair<String, String>? = null

    fun onIncomingLinkCaptured(item: CapturedLinkItem) {
        incomingLinkListener?.invoke(item)
    }

    fun onUrlCaptured(url: String, source: String) {
        val currentListener = listener
        if (currentListener != null) {
            currentListener.invoke(url, source)
        } else {
            pendingCapturedLink = Pair(url, source)
        }
    }

    fun onUrlCapturedAndAnalyzed(item: LinkItem, source: String) {
        analysisListener?.invoke(item, source)
    }

    fun onOpenScanResult(item: LinkItem) {
        pendingOpenResult = item
        openScanResultListener?.invoke(item)
    }
}
