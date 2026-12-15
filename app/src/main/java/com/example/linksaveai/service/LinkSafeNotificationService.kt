package com.example.linksaveai.service

import android.app.Notification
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Android NotificationListenerService monitoring user-selected apps
 * (WhatsApp, Gmail, Instagram, Telegram, Facebook, Chrome, SMS, etc.).
 *
 * Security & Privacy Guarantees:
 * - Only operates when Notification Access is granted AND master monitoring + app filter are enabled.
 * - Extracts ONLY HTTP/HTTPS URLs; ignores notifications without URLs and OTP/PIN/password texts.
 * - Never collects or stores complete private conversations.
 * - Never automatically opens received URLs.
 * - Queues captured URLs in the authenticated PHP backend (/api/incoming-links)
 *   so Linear SVM ONNX analyzes them and alerts the user when suspicious/malicious.
 */
class LinkSafeNotificationService : NotificationListenerService() {

    companion object {
        private const val TAG = "LinkSafeNotification"
        private const val TAG_NOTIF_RECEIVED = "LINKSAFE_NOTIFICATION_RECEIVED"
        private const val TAG_SOURCE_APP = "LINKSAFE_SOURCE_APP"
        private const val TAG_NOTIF_CONTENT = "LINKSAFE_NOTIFICATION_CONTENT"
        private const val TAG_URL_EXTRACTED = "LINKSAFE_URL_EXTRACTED"
        private const val TAG_API_REQUEST = "LINKSAFE_API_REQUEST"
        private const val TAG_API_RESPONSE = "LINKSAFE_API_RESPONSE"
        private const val TAG_THREAT_RESULT = "LINKSAFE_THREAT_RESULT"
        private const val TAG_ERROR = "LINKSAFE_ERROR"

        const val CHANNEL_ID = NotificationAlertManager.CHANNEL_SECURITY_ALERTS
        const val EXTRA_CAPTURED_URL = "extra_captured_url"
        const val EXTRA_CAPTURED_SOURCE = "extra_captured_source"

        // Intent action for simulating or testing incoming notifications on emulator/device
        const val ACTION_TEST_NOTIFICATION = "com.example.linksaveai.TEST_NOTIFICATION"
        const val EXTRA_TEST_PACKAGE = "extra_test_package"
        const val EXTRA_TEST_TEXT = "extra_test_text"
        const val EXTRA_TEST_TITLE = "extra_test_title"
        const val EXTRA_TEST_BIG_TEXT = "extra_test_big_text"
        const val EXTRA_TEST_TEXT_LINES = "extra_test_text_lines"

        private const val NOTIFICATION_REPOST_DEDUP_MS = 10_000L

        private var isServiceConnected = false

        fun isConnected(): Boolean = isServiceConnected
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository = LinkSafeRepository()
    private val recentNotificationFingerprints = ConcurrentHashMap<String, Long>()
    private val seenSummaryLineCountsByKey = ConcurrentHashMap<String, Map<String, Int>>()

    private val testReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent ?: return
            if (intent.action == ACTION_TEST_NOTIFICATION) {
                if (!MonitoringPreferences.isMonitoringEnabled(applicationContext)) {
                    Log.d(TAG, "Monitoring disabled by user; ignoring test notification.")
                    return
                }
                val pkg = intent.getStringExtra(EXTRA_TEST_PACKAGE) ?: "com.whatsapp"
                val snippets = mutableListOf<String>()
                intent.getStringExtra(EXTRA_TEST_TITLE)?.takeIf { it.isNotBlank() }?.let { snippets.add(it) }
                intent.getStringExtra(EXTRA_TEST_TEXT)?.takeIf { it.isNotBlank() }?.let { snippets.add(it) }
                intent.getStringExtra(EXTRA_TEST_BIG_TEXT)?.takeIf { it.isNotBlank() }?.let { snippets.add(it) }
                intent.getStringArrayExtra(EXTRA_TEST_TEXT_LINES)?.forEach { line ->
                    if (!line.isNullOrBlank()) snippets.add(line)
                }
                if (snippets.isEmpty()) return

                if (!UrlExtractor.isSupportedApp(pkg) ||
                    !MonitoringPreferences.isPackageAllowedByUser(pkg, applicationContext)
                ) {
                    Log.d(TAG_SOURCE_APP, "app=$pkg enabled=false (ignored test broadcast)")
                    return
                }
                Log.i(TAG_NOTIF_RECEIVED, "pkg=$pkg source=test_broadcast snippetCount=${snippets.size}")
                Log.i(
                    TAG_NOTIF_CONTENT,
                    "pkg=$pkg extras=[TEST_NOTIFICATION] snippetCount=${snippets.size} truncated=false"
                )
                handleNotificationText(pkg, snippets)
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

        // 3. Universal monitoring: allow any non-excluded user app enabled in user category preferences
        if (UrlExtractor.isExcludedSystemPackage(packageName) ||
            !MonitoringPreferences.isPackageAllowedByUser(packageName, applicationContext)
        ) {
            return
        }

        val notification = sbn.notification ?: return
        // Ignore ongoing persistent foreground status notifications (music/calls/VPN/timers)
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 &&
            packageName != "com.android.shell"
        ) {
            return
        }
        val sbnKey = sbn.key ?: "${packageName}_${sbn.id}"
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        Log.i(TAG_NOTIF_RECEIVED, "pkg=$packageName id=${sbn.id} isGroupSummary=$isGroupSummary")

        val inspection = UrlExtractor.inspectNotificationContent(notification)
        val allSnippets = inspection.snippets
        Log.i(
            TAG_NOTIF_CONTENT,
            "pkg=$packageName extras=${inspection.populatedExtraKeys} snippetCount=${allSnippets.size} hasTruncatedMarker=${inspection.hasTruncatedMarker}"
        )
        if (allSnippets.isEmpty()) {
            return
        }

        // For Gmail/InboxStyle group summaries, ignore previously processed inbox lines while
        // still detecting genuinely new lines even when a repeat message has identical text
        var pendingSummaryKey: String? = null
        var pendingInboxLineCountsWithUrls: Map<String, Int> = emptyMap()
        val effectiveSnippets = if (isGroupSummary) {
            val inboxLines = UrlExtractor.extractInboxLines(notification)
            if (inboxLines.isNotEmpty()) {
                val previousCounts = seenSummaryLineCountsByKey[sbnKey]
                val currentUrlLineCounts = inboxLines
                    .filter { UrlExtractor.extractUrls(it).isNotEmpty() }
                    .groupingBy { it }
                    .eachCount()
                pendingSummaryKey = sbnKey
                pendingInboxLineCountsWithUrls = currentUrlLineCounts
                if (previousCounts != null) {
                    val remainingPrevious = previousCounts.toMutableMap()
                    val newLines = mutableListOf<String>()
                    for (line in inboxLines) {
                        val prevCount = remainingPrevious[line] ?: 0
                        if (prevCount > 0) {
                            remainingPrevious[line] = prevCount - 1
                        } else {
                            newLines.add(line)
                        }
                    }
                    val nonLineSnippets = allSnippets.filter { it !in inboxLines }
                    (nonLineSnippets + newLines).distinct()
                } else {
                    allSnippets
                }
            } else {
                allSnippets
            }
        } else {
            allSnippets
        }

        if (effectiveSnippets.isEmpty()) {
            return
        }

        // Suppress exact back-to-back Android notification re-posts only when content, timestamp, and message count are unchanged
        val msgCount = extractNotificationMessageCount(notification)
        val fingerprintKey = "$packageName|$sbnKey|w=${notification.`when`}|c=$msgCount|${effectiveSnippets.joinToString("\n").hashCode()}"
        val now = System.currentTimeMillis()
        val prevFingerprintTime = recentNotificationFingerprints[fingerprintKey]
        if (prevFingerprintTime != null && (now - prevFingerprintTime) < NOTIFICATION_REPOST_DEDUP_MS) {
            Log.d(TAG, "Skipped immediate duplicate re-post from $packageName ($sbnKey).")
            return
        }
        if (recentNotificationFingerprints.size > 100) {
            recentNotificationFingerprints.clear()
        }
        recentNotificationFingerprints[fingerprintKey] = now

        val processedCount = handleNotificationText(packageName, effectiveSnippets)
        if (pendingSummaryKey != null && processedCount > 0 && pendingInboxLineCountsWithUrls.isNotEmpty()) {
            if (seenSummaryLineCountsByKey.size > 50) {
                seenSummaryLineCountsByKey.clear()
            }
            seenSummaryLineCountsByKey[pendingSummaryKey] = pendingInboxLineCountsWithUrls
        }
    }

    private fun extractNotificationMessageCount(notification: Notification): Int {
        val extras = notification.extras ?: return 0
        var count = 0
        try {
            @Suppress("DEPRECATION")
            val msgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            if (msgs != null) count += msgs.size
        } catch (_: Exception) {}
        try {
            @Suppress("DEPRECATION")
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (lines != null) count += lines.size
        } catch (_: Exception) {}
        return count
    }

    /**
     * Extracts ONLY HTTP/HTTPS URLs from notification snippets, deduplicates them per app,
     * skips real numeric 2FA/OTP/password secrets, never stores full message content,
     * and queues + scans each URL via PHP + Linear SVM ONNX.
     */
    fun handleNotificationText(packageName: String, textSnippets: List<String>): Int {
        // Extract HTTP/HTTPS URLs only; notifications without URLs are ignored
        val extractedUrls = UrlExtractor.extractUrlsFromTextList(textSnippets)
            .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            .distinctBy { it.lowercase() }

        val friendlyAppName = UrlExtractor.getFriendlyAppName(applicationContext, packageName)
        val categoryKey = MonitoringPreferences.getCategoryKeyForPackage(packageName)
        Log.i(TAG_SOURCE_APP, "app=\"$friendlyAppName\" pkg=$packageName category=$categoryKey enabled=true")

        if (extractedUrls.isEmpty()) {
            return 0
        }

        // Privacy filter: skip real numeric OTP/PIN/CVV/password notifications while still catching phishing emails
        if (UrlExtractor.shouldSkipForPrivacy(textSnippets, extractedUrls)) {
            Log.d(TAG, "Skipped sensitive OTP/credential notification from $packageName.")
            return 0
        }

        val redactedSummary = extractedUrls.joinToString(", ") { UrlExtractor.redactUrlForLog(it) }
        Log.i(
            TAG_URL_EXTRACTED,
            "app=\"$friendlyAppName\" pkg=$packageName count=${extractedUrls.size} urls=[$redactedSummary]"
        )

        // Analyze message wording strictly in memory (never stored on disk or backend DB)
        val wordingResult = MessageRiskEvaluator.analyzeMessageWording(textSnippets.joinToString(" "))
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

        var processedCount = 0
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

            // Persist locally with same-app duplicate suppression (cross-app WhatsApp -> Gmail is preserved)
            val isNewLocal = CapturedLinkStorage.saveCapturedLink(capturedItem, applicationContext)
            if (!isNewLocal) {
                Log.d(TAG, "Duplicate incoming URL skipped for $friendlyAppName ($packageName): ${UrlExtractor.redactUrlForLog(url)}")
                continue
            }

            processedCount++
            SharedLinkHolder.onIncomingLinkCaptured(capturedItem)

            // Automatically analyze incoming link via authenticated PHP + Linear SVM ONNX backend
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

        if (processedCount > 0) {
            MonitoringPreferences.recordActivity(friendlyAppName, applicationContext)
        }
        return processedCount
    }

    private suspend fun analyzeIncomingNotificationLink(
        url: String,
        friendlyAppName: String,
        packageName: String,
        capturedItem: CapturedLinkItem,
        wordingResult: LocalWordingResult
    ) {
        val redactedUrl = UrlExtractor.redactUrlForLog(url)
        val startedAt = System.currentTimeMillis()
        try {
            SessionManager.ensureInitialized(applicationContext)
            if (!SessionManager.isLoggedIn()) {
                // Do not generate false alerts when authenticated backend analysis cannot run
                Log.e(
                    TAG_ERROR,
                    "User not authenticated; skipping backend analysis and suppressing alert to prevent false alarm (app=\"$friendlyAppName\" target=$redactedUrl)"
                )
                return
            }

            var syncedCaptured = capturedItem
            Log.i(TAG_API_REQUEST, "POST /api/incoming-links app=\"$friendlyAppName\" target=$redactedUrl")
            when (val createRes = repository.createIncomingLink(url, friendlyAppName, packageName)) {
                is Resource.Success -> {
                    val remoteItem = createRes.data.item.toCapturedLinkItem()
                    syncedCaptured = if (remoteItem.timestamp < capturedItem.timestamp) {
                        remoteItem.copy(timestamp = capturedItem.timestamp)
                    } else {
                        remoteItem
                    }
                    CapturedLinkStorage.updateCapturedItem(syncedCaptured, applicationContext)
                    SharedLinkHolder.onIncomingLinkCaptured(syncedCaptured)
                    Log.i(
                        TAG_API_RESPONSE,
                        "endpoint=/api/incoming-links remoteId=${syncedCaptured.remoteId} status=${syncedCaptured.status} elapsedMs=${System.currentTimeMillis() - startedAt}"
                    )
                }
                is Resource.Error -> {
                    Log.e(
                        TAG_ERROR,
                        "endpoint=/api/incoming-links failed: ${createRes.message}; falling back to /api/scans"
                    )
                }
                is Resource.Loading -> {}
            }

            val remoteId = syncedCaptured.remoteId
            var scannedLink: LinkItem? = null
            var updatedCaptured: CapturedLinkItem? = null

            if (remoteId != null) {
                Log.i(TAG_API_REQUEST, "POST /api/incoming-links/$remoteId/scan app=\"$friendlyAppName\" target=$redactedUrl")
                when (val scanRes = repository.scanIncomingLink(remoteId)) {
                    is Resource.Success -> {
                        scannedLink = scanRes.data.scan.toLinkItem()
                        val remoteUpdated = scanRes.data.item.toCapturedLinkItem()
                        updatedCaptured = if (remoteUpdated.timestamp < syncedCaptured.timestamp) {
                            remoteUpdated.copy(timestamp = syncedCaptured.timestamp)
                        } else {
                            remoteUpdated
                        }
                        Log.i(
                            TAG_API_RESPONSE,
                            "endpoint=/api/incoming-links/$remoteId/scan scanId=${scannedLink.id} status=${scannedLink.status} elapsedMs=${System.currentTimeMillis() - startedAt}"
                        )
                    }
                    is Resource.Error -> {
                        Log.e(
                            TAG_ERROR,
                            "endpoint=/api/incoming-links/$remoteId/scan failed: ${scanRes.message} (suppressing false alert)"
                        )
                    }
                    is Resource.Loading -> {}
                }
            } else {
                Log.i(TAG_API_REQUEST, "POST /api/scans app=\"$friendlyAppName\" target=$redactedUrl")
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
                        Log.i(
                            TAG_API_RESPONSE,
                            "endpoint=/api/scans scanId=${scannedLink.id} status=${scannedLink.status} elapsedMs=${System.currentTimeMillis() - startedAt}"
                        )
                    }
                    is Resource.Error -> {
                        Log.e(
                            TAG_ERROR,
                            "endpoint=/api/scans failed: ${directRes.message} (suppressing false alert)"
                        )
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
                Log.i(
                    TAG_THREAT_RESULT,
                    "app=\"$friendlyAppName\" target=$redactedUrl status=${scannedLink.status} prediction=${scannedLink.prediction} verif=${scannedLink.verificationStatus} wording=${wordingResult.riskLevel} shouldAlert=${decision.shouldAlert}"
                )
                if (decision.shouldAlert) {
                    persistAndTriggerAlert(scannedLink, friendlyAppName, decision)
                }
            } else {
                // Backend/network failure: retain item as Pending without generating false security alerts
                Log.e(
                    TAG_ERROR,
                    "Backend URL analysis incomplete/failed for $redactedUrl ($friendlyAppName); no warning alert generated."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG_ERROR, "Unexpected exception analyzing incoming URL ($friendlyAppName): ${e.message}", e)
        }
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
