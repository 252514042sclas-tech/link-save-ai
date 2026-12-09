package com.example.linksaveai.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages high-priority real-time security alerts, sound, hardware vibration, and heads-up notifications
 * when phishing / spam URLs are intercepted or detected.
 */
object NotificationAlertManager {
    private const val TAG = "NotificationAlertMgr"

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

    // Cooldown cache to prevent duplicate alerts on rapid double-events (15 seconds)
    private val recentAlertTimestamps = ConcurrentHashMap<String, Long>()
    private val alertCache = ConcurrentHashMap<String, LinkItem>()
    private const val ALERT_COOLDOWN_MS = 15_000L

    private var appContext: Context? = null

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
     * Directly triggers hardware vibration to immediately alert the user when spam/phishing is detected.
     */
    fun triggerSpamVibration(context: Context) {
        try {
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
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to trigger vibration: ${e.message}")
        }
    }

    /**
     * Checks if this URL was recently alerted to prevent spamming the user.
     */
    fun wasRecentlyAlerted(url: String): Boolean {
        val last = recentAlertTimestamps[url] ?: return false
        return (System.currentTimeMillis() - last) < ALERT_COOLDOWN_MS
    }

    /**
     * Retrieves the cached LinkItem for a detected URL.
     */
    fun getLastAlertScan(url: String): LinkItem? {
        return alertCache[url]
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

        // Enforce cooldown deduplication unless explicitly forced
        if (!force && wasRecentlyAlerted(url)) {
            Log.d(TAG, "Skipping repeated alert for recently flagged URL: $url")
            return
        }

        // Cache scan result
        recentAlertTimestamps[url] = System.currentTimeMillis()
        alertCache[url] = scanItem

        // 1. Immediately trigger device vibration so the phone shakes in the user's hand
        triggerSpamVibration(targetContext)

        val notificationManager = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // Ensure channels are present
        createNotificationChannels(targetContext)

        val targetRoute = if (scanItem.isUnableToVerify) "unable_to_verify_result" else "suspicious_result"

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

        val requestCode = url.hashCode()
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
            scanItem.isUnableToVerify -> "Unable to Verify (Suspicious Context)"
            else -> "Phishing (Suspicious)"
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

        val notification = NotificationCompat.Builder(targetContext, CHANNEL_SECURITY_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(finalTitle)
            .setContentText(finalSummary)
            .setSubText(sourceApp)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigTextContent))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pendingClickIntent)
            .setColor(Color.RED)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
            .addAction(
                R.mipmap.ic_launcher,
                "View Analysis",
                pendingViewAnalysisIntent
            )
            .build()

        try {
            notificationManager.notify(url.hashCode(), notification)
            Log.i(TAG, "Heads-up phishing security alert posted successfully for URL: $url ($sourceApp)")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException posting notification: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Error posting notification: ${e.message}")
        }
    }
}
