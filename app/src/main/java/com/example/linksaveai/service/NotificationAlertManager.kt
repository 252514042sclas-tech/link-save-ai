package com.example.linksaveai.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.linksaveai.MainActivity
import com.example.linksaveai.R
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.data.MonitoringPreferences
import com.example.linksaveai.util.NotificationPermissionHelper
import com.example.linksaveai.util.UrlExtractor
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages high-priority real-time security alerts, sound, hardware vibration, and heads-up notifications
 * when phishing / spam URLs are intercepted or detected.
 */
object NotificationAlertManager {
    private const val TAG = "NotificationAlertMgr"
    private const val TAG_ALERT_GENERATED = "LINKSAFE_ALERT_GENERATED"
    private const val TAG_ERROR = "LINKSAFE_ERROR"

    const val CHANNEL_SECURITY_ALERTS = "linksafe_security_alerts_v4"
    const val CHANNEL_MONITORING_INFO = "linksafe_monitoring_info"

    const val ACTION_VIEW_ANALYSIS = "com.example.linksaveai.ACTION_VIEW_ANALYSIS"
    const val EXTRA_SCAN_ID = "extra_scan_id"
    const val EXTRA_SCAN_URL = "extra_scan_url"
    const val EXTRA_SCAN_STATUS = "extra_scan_status"
    const val EXTRA_SCAN_PREDICTION = "extra_scan_prediction"
    const val EXTRA_SCAN_DETAILS = "extra_scan_details"
    const val EXTRA_SOURCE_APP = "extra_source_app"
    const val EXTRA_TARGET_ROUTE = "extra_target_route"

    // Cooldown cache to prevent duplicate alerts on rapid double-events (15 seconds per source app + URL)
    private val recentAlertTimestamps = ConcurrentHashMap<String, Long>()
    private val alertCache = ConcurrentHashMap<String, LinkItem>()
    private const val ALERT_COOLDOWN_MS = 15_000L
    private const val VIBRATION_DEBOUNCE_MS = 1_200L

    @Volatile
    private var lastVibrationMillis: Long = 0L

    private var appContext: Context? = null

    private fun buildAlertKey(url: String, sourceApp: String): String {
        val cleanSource = sourceApp.trim().lowercase()
        val cleanUrl = url.trim().lowercase()
        return if (cleanSource.isNotEmpty()) "$cleanSource|$cleanUrl" else cleanUrl
    }

    // Distinct urgent cyber threat warning vibration pulse pattern (wait, pulse, pause, pulse, pause, long pulse)
    private val VIBRATION_PATTERN = longArrayOf(0, 450, 150, 450, 150, 600)

    fun init(context: Context) {
        appContext = context.applicationContext
        createNotificationChannels(context.applicationContext)
    }

    /**
     * Creates high-priority notification channels for real-time security warnings.
     */
    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            // 1. High-priority Phishing Security Alert Channel (Heads-up banner + sound + vibration)
            val securityChannel = NotificationChannel(
                CHANNEL_SECURITY_ALERTS,
                "LinkSafe AI – Security Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical alerts for intercepted phishing URLs and malicious cyber threats"
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setShowBadge(true)
                setBypassDnd(true)
            }

            // 2. Monitoring & informational channel
            val infoChannel = NotificationChannel(
                CHANNEL_MONITORING_INFO,
                "LinkSafe AI – Monitoring Info",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Informational updates regarding active URL monitoring"
                enableLights(false)
                enableVibration(false)
            }

            notificationManager.createNotificationChannel(securityChannel)
            notificationManager.createNotificationChannel(infoChannel)
            Log.d(TAG, "Notification channels registered successfully.")
        }
    }

    /**
     * Directly triggers hardware vibration according to existing notification and device sound settings.
     */
    fun triggerSpamVibration(context: Context): Boolean {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = nm?.getNotificationChannel(CHANNEL_SECURITY_ALERTS)
                if (channel != null && !channel.shouldVibrate()) {
                    Log.d(TAG, "Security alerts channel vibration disabled by notification settings.")
                    return false
                }
            }
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                Log.d(TAG, "Device ringer is in Silent mode; skipping hardware vibration.")
                return false
            }

            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val vibrationEffect = VibrationEffect.createWaveform(
                        VIBRATION_PATTERN,
                        intArrayOf(0, 255, 0, 255, 0, 255),
                        -1 // No repeat
                    )
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_NOTIFICATION)
                        .build()
                    vibrator.vibrate(vibrationEffect, attrs)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val vibrationEffect = VibrationEffect.createWaveform(
                        VIBRATION_PATTERN,
                        intArrayOf(0, 255, 0, 255, 0, 255),
                        -1 // No repeat
                    )
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(vibrationEffect, audioAttrs)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(VIBRATION_PATTERN, -1)
                }
                Log.i(TAG, "Hardware spam vibration alert triggered successfully.")
                return true
            }
        } catch (e: Exception) {
            Log.e(TAG_ERROR, "Failed to trigger vibration: ${e.message}")
        }
        return false
    }

    /**
     * Checks if this URL (optionally scoped to sourceApp) was recently alerted to prevent spamming the user.
     */
    fun wasRecentlyAlerted(url: String, sourceApp: String = ""): Boolean {
        val key = buildAlertKey(url, sourceApp)
        val now = System.currentTimeMillis()
        val last = recentAlertTimestamps[key]
        if (last != null && (now - last) < ALERT_COOLDOWN_MS) {
            return true
        }
        if (sourceApp.isBlank()) {
            val suffix = "|${url.trim().lowercase()}"
            return recentAlertTimestamps.entries.any { (k, ts) ->
                (k == url.trim().lowercase() || k.endsWith(suffix)) && (now - ts) < ALERT_COOLDOWN_MS
            }
        }
        return false
    }

    /**
     * Retrieves the cached LinkItem for a detected URL.
     */
    fun getLastAlertScan(url: String, sourceApp: String = ""): LinkItem? {
        val key = buildAlertKey(url, sourceApp)
        alertCache[key]?.let { return it }
        if (sourceApp.isBlank()) {
            val suffix = "|${url.trim().lowercase()}"
            return alertCache.entries.firstOrNull { (k, _) ->
                k == url.trim().lowercase() || k.endsWith(suffix)
            }?.value
        }
        return null
    }

    /**
     * Clears all cached alerts and cooldowns.
     */
    fun clearAlertHistory() {
        recentAlertTimestamps.clear()
        alertCache.clear()
    }

    /**
     * Displays an immediate high-priority Android heads-up notification and vibrates the phone
     * when a suspicious/phishing URL is detected or received in a message.
     */
    fun showPhishingAlert(
        context: Context? = null,
        url: String,
        sourceApp: String,
        scanItem: LinkItem,
        force: Boolean = false,
        alertTitle: String? = null,
        alertSummary: String? = null,
        scamIndicators: List<String> = emptyList()
    ) {
        val targetContext = context ?: appContext ?: return
        if (!force && !MonitoringPreferences.arePushAlertsEnabled(targetContext)) {
            Log.d(TAG, "Push security alerts disabled by user settings; skipping alert notification.")
            return
        }
        if (!NotificationPermissionHelper.hasPostNotificationPermission(targetContext)) {
            Log.e(TAG_ERROR, "POST_NOTIFICATIONS permission not granted; cannot show alert for $sourceApp")
            return
        }

        val notificationManager = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (notificationManager == null) {
            Log.e(TAG_ERROR, "NotificationManager unavailable; cannot post alert.")
            return
        }

        // Ensure channels are present before inspecting channel settings
        createNotificationChannels(targetContext)

        val isConfirmedThreat = scanItem.isThreat ||
            scanItem.prediction.equals("phishing", ignoreCase = true) ||
            scanItem.prediction.equals("malicious", ignoreCase = true)
        // Use high-importance alert channel so heads-up banners appear reliably on OEM skins (e.g. ColorOS),
        // while keeping unverified caution labels/routes distinct from confirmed malicious threats.
        val channelId = CHANNEL_SECURITY_ALERTS

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = notificationManager.getNotificationChannel(channelId)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
                Log.e(TAG_ERROR, "Notification channel $channelId is disabled in Android Settings.")
                return
            }
        }

        val alertKey = buildAlertKey(url, sourceApp)

        // Enforce per-app + URL cooldown deduplication unless explicitly forced
        if (!force && wasRecentlyAlerted(url, sourceApp)) {
            Log.d(TAG, "Skipping repeated alert for recently flagged URL ($sourceApp): ${UrlExtractor.redactUrlForLog(url)}")
            return
        }

        // Cache scan result
        recentAlertTimestamps[alertKey] = System.currentTimeMillis()
        alertCache[alertKey] = scanItem

        // 1. Trigger debounced hardware vibration only for confirmed Suspicious/Malicious threats
        var didVibrate = false
        if (isConfirmedThreat) {
            val now = System.currentTimeMillis()
            if (force || (now - lastVibrationMillis) >= VIBRATION_DEBOUNCE_MS) {
                lastVibrationMillis = now
                didVibrate = triggerSpamVibration(targetContext)
            }
        }

        val targetRoute = if (isConfirmedThreat) "suspicious_result" else "unable_to_verify_result"

        // Intent for clicking the notification
        val clickIntent = Intent(targetContext, MainActivity::class.java).apply {
            action = ACTION_VIEW_ANALYSIS
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SCAN_ID, scanItem.id)
            putExtra(EXTRA_SCAN_URL, scanItem.url)
            putExtra(EXTRA_SCAN_STATUS, scanItem.status)
            putExtra(EXTRA_SCAN_PREDICTION, scanItem.prediction)
            putExtra(EXTRA_SCAN_DETAILS, scanItem.details)
            putExtra(EXTRA_SOURCE_APP, sourceApp)
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
        }

        val requestCode = alertKey.hashCode()
        val pendingClickIntent = PendingIntent.getActivity(
            targetContext,
            requestCode,
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Intent specifically for "View Analysis" action button
        val viewAnalysisIntent = Intent(targetContext, MainActivity::class.java).apply {
            action = ACTION_VIEW_ANALYSIS
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SCAN_ID, scanItem.id)
            putExtra(EXTRA_SCAN_URL, scanItem.url)
            putExtra(EXTRA_SCAN_STATUS, scanItem.status)
            putExtra(EXTRA_SCAN_PREDICTION, scanItem.prediction)
            putExtra(EXTRA_SCAN_DETAILS, scanItem.details)
            putExtra(EXTRA_SOURCE_APP, sourceApp)
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
        }

        val pendingViewAnalysisIntent = PendingIntent.getActivity(
            targetContext,
            requestCode + 1,
            viewAnalysisIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val truncatedUrl = if (url.length > 55) url.take(52) + "..." else url
        val confPercent = (scanItem.confidence * 100).toInt()
        val finalTitle = alertTitle?.takeIf { it.isNotBlank() } ?: "LinkSafe AI – Security Alert"
        val finalSummary = alertSummary?.takeIf { it.isNotBlank() }
            ?: "Warning! A potentially dangerous phishing link has been detected."
        val classificationLabel = when {
            scanItem.isMalicious || scanItem.prediction.equals("malicious", true) -> "Malicious"
            scanItem.isThreat || scanItem.prediction.equals("phishing", true) -> "Phishing (Suspicious)"
            else -> "Unable to Verify (Not Confirmed Safe)"
        }

        val bigTextContent = buildString {
            append(finalSummary).append("\n\n")
            append("• Source Application: ").append(sourceApp).append("\n")
            append("• Detected URL: ").append(truncatedUrl).append("\n")
            append("• Classification: ").append(classificationLabel).append("\n")
            if (scamIndicators.isNotEmpty()) {
                append("• Scam Indicators: ").append(scamIndicators.joinToString(", ")).append("\n")
            }
            append("• Engine: ").append(scanItem.detectionMethod)
            if (confPercent > 0 && scanItem.confidenceCalibrated) {
                append(" (${confPercent}% Confidence)")
            }
        }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val largeLogoBitmap = try {
            BitmapFactory.decodeResource(targetContext.resources, R.mipmap.ic_launcher_round)
        } catch (_: Exception) {
            null
        }

        val builder = NotificationCompat.Builder(targetContext, channelId)
            .setSmallIcon(R.drawable.ic_linksafe_notification)
            .setLargeIcon(largeLogoBitmap)
            .setContentTitle(finalTitle)
            .setContentText(finalSummary)
            .setSubText(sourceApp)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigTextContent))
            .setPriority(if (isConfirmedThreat) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isConfirmedThreat) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_RECOMMENDATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pendingClickIntent)
            .setColor(if (isConfirmedThreat) Color.RED else Color.rgb(245, 158, 11))
            .addAction(
                R.drawable.ic_linksafe_notification,
                if (isConfirmedThreat) "View Analysis" else "View Details",
                pendingViewAnalysisIntent
            )

        if (isConfirmedThreat) {
            builder.setSound(soundUri)
                .setVibrate(VIBRATION_PATTERN)
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
        }

        val notification = builder.build()

        try {
            notificationManager.notify(requestCode, notification)
            Log.i(
                TAG_ALERT_GENERATED,
                "channel=$channelId notifId=$requestCode title=\"$finalTitle\" app=\"$sourceApp\" target=${UrlExtractor.redactUrlForLog(url)} vibrated=$didVibrate"
            )
            Log.i(TAG, "Security alert posted ($channelId) for $sourceApp: ${UrlExtractor.redactUrlForLog(url)}")
        } catch (e: SecurityException) {
            Log.e(TAG_ERROR, "SecurityException posting notification ($sourceApp): ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG_ERROR, "Error posting notification ($sourceApp): ${e.message}")
        }
    }
}
