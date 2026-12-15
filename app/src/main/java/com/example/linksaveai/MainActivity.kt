package com.example.linksaveai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.linksaveai.data.AppThemeMode
import com.example.linksaveai.data.CapturedLinkStorage
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.MonitoringPreferences
import com.example.linksaveai.data.SessionManager
import com.example.linksaveai.data.SecurityAlertStorage
import com.example.linksaveai.data.SpamHistoryStorage
import com.example.linksaveai.data.ThemePreferences
import com.example.linksaveai.navigation.LinkSafeNavGraph
import com.example.linksaveai.service.LinkSafeNotificationService
import com.example.linksaveai.service.NotificationAlertManager
import com.example.linksaveai.service.SharedLinkHolder
import com.example.linksaveai.ui.theme.LinkSaveAiTheme
import com.example.linksaveai.util.UrlExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        Log.i(TAG, "POST_NOTIFICATIONS runtime permission granted: $isGranted")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize fast UI preferences synchronously; defer Keystore/crypto, Gson storage,
        // and notification channel binder IPC to Dispatchers.IO so Frame 1 renders without delay.
        ThemePreferences.init(applicationContext)
        MonitoringPreferences.init(applicationContext)
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            SessionManager.ensureInitialized(appCtx)
            CapturedLinkStorage.init(appCtx)
            SpamHistoryStorage.init(appCtx)
            SecurityAlertStorage.init(appCtx)
            NotificationAlertManager.init(appCtx)
        }

        // 2. Request POST_NOTIFICATIONS runtime permission after first frame is drawn
        window.decorView.post {
            requestNotificationPermissionIfNeeded()
        }

        // 3. Handle any initial intent (Phishing Alert tap, Sharesheet, or Captured notification)
        handleIncomingIntent(intent)

        setContent {
            val themeMode by ThemePreferences.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            ThemePreferences.updateSystemDarkCache(systemDark)
            val isDark = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }

            LinkSaveAiTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LinkSafeNavGraph()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val currentPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            if (currentPerm != PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Requesting POST_NOTIFICATIONS permission.")
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return

        // 1. Phishing Alert Notification Click or "View Analysis" Action
        if (intent.action == NotificationAlertManager.ACTION_VIEW_ANALYSIS ||
            intent.hasExtra(NotificationAlertManager.EXTRA_SCAN_URL)
        ) {
            val url = intent.getStringExtra(NotificationAlertManager.EXTRA_SCAN_URL)
            if (!url.isNullOrBlank()) {
                val sourceApp = intent.getStringExtra(NotificationAlertManager.EXTRA_SOURCE_APP) ?: "Notification"
                val cachedItem = NotificationAlertManager.getLastAlertScan(url, sourceApp)
                val itemToOpen = cachedItem ?: LinkItem(
                    id = intent.getStringExtra(NotificationAlertManager.EXTRA_SCAN_ID) ?: "alert_${System.currentTimeMillis()}",
                    url = url,
                    domain = extractDomain(url),
                    status = intent.getStringExtra(NotificationAlertManager.EXTRA_SCAN_STATUS) ?: "Suspicious",
                    timestamp = "Just now",
                    details = intent.getStringExtra(NotificationAlertManager.EXTRA_SCAN_DETAILS) ?: "Threat flagged by LinkSafe AI detection engine.",
                    prediction = intent.getStringExtra(NotificationAlertManager.EXTRA_SCAN_PREDICTION) ?: "phishing",
                    confidence = 0f,
                    confidenceCalibrated = false,
                    source = sourceApp
                )
                Log.i(TAG, "Opening suspicious result analysis for URL: ${itemToOpen.url}")
                SharedLinkHolder.onOpenScanResult(itemToOpen)
                return
            }
        }

        // 2. Universal Sharesheet send action (WhatsApp, Instagram, Telegram, Facebook, Chrome, other apps)
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedText ->
                val url = UrlExtractor.extractUniversalUrls(sharedText).firstOrNull()
                    ?: extractUrl(sharedText)
                    ?: UrlExtractor.normalizeUrl(sharedText)
                val sourceName = resolveShareSource(intent)
                SharedLinkHolder.onUrlCaptured(url, sourceName)
            }
            return
        }

        // 3. Captured notification link extra
        if (intent.hasExtra(LinkSafeNotificationService.EXTRA_CAPTURED_URL)) {
            val url = intent.getStringExtra(LinkSafeNotificationService.EXTRA_CAPTURED_URL)
            val source = intent.getStringExtra(LinkSafeNotificationService.EXTRA_CAPTURED_SOURCE) ?: "Notification"
            if (!url.isNullOrBlank()) {
                SharedLinkHolder.onUrlCaptured(url, source)
            }
        }
    }

    private fun resolveShareSource(intent: Intent): String {
        val pkgFromReferrer = try {
            val ref = referrer ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_REFERRER)
            } else null
            ref?.host?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } ?: callingPackage

        return if (!pkgFromReferrer.isNullOrBlank()) {
            UrlExtractor.getFriendlyAppName(this, pkgFromReferrer)
        } else {
            "Sharesheet"
        }
    }

    private fun extractUrl(text: String): String? {
        val pattern = android.util.Patterns.WEB_URL
        val matcher = pattern.matcher(text)
        return if (matcher.find()) matcher.group() else null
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
