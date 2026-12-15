package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MonitoredAppCategory(
    val key: String,
    val label: String,
    val description: String,
    val packagePrefixes: List<String>
)

/**
 * Privacy-preserving preferences for Notification Monitoring:
 * - Stores user ON/OFF master toggle, per-app monitoring selections, optional custom HTTPS server URL,
 *   and lightweight metadata (last activity time & source app).
 * - Never stores OTPs, passwords, or full notification message bodies.
 */
object MonitoringPreferences {
    private const val PREFS_NAME = "linksafe_monitoring_prefs"
    private const val KEY_MONITORING_ENABLED = "monitoring_enabled"
    private const val KEY_LAST_ACTIVITY_MILLIS = "last_activity_millis"
    private const val KEY_LAST_ACTIVITY_SOURCE = "last_activity_source"
    private const val KEY_APP_PREFIX = "app_enabled_"
    private const val KEY_CUSTOM_SERVER_URL = "custom_server_https_url"
    private const val KEY_PUSH_ALERTS_ENABLED = "push_notification_alerts_enabled"

    val MONITORED_APP_CATEGORIES = listOf(
        MonitoredAppCategory(
            key = "whatsapp",
            label = "WhatsApp & WA Business",
            description = "com.whatsapp, com.whatsapp.w4b",
            packagePrefixes = listOf("com.whatsapp")
        ),
        MonitoredAppCategory(
            key = "instagram",
            label = "Instagram",
            description = "com.instagram.android",
            packagePrefixes = listOf("com.instagram.android")
        ),
        MonitoredAppCategory(
            key = "telegram",
            label = "Telegram & Telegram X",
            description = "org.telegram.messenger, org.thunderdog.challegram",
            packagePrefixes = listOf("org.telegram", "org.thunderdog.challegram")
        ),
        MonitoredAppCategory(
            key = "facebook",
            label = "Facebook & Messenger",
            description = "com.facebook.katana, com.facebook.orca",
            packagePrefixes = listOf("com.facebook")
        ),
        MonitoredAppCategory(
            key = "chrome",
            label = "Google Chrome & Browsers",
            description = "Chrome, Edge, Brave, Firefox, Samsung Internet",
            packagePrefixes = listOf(
                "com.android.chrome",
                "com.chrome",
                "org.mozilla.firefox",
                "com.microsoft.emmx",
                "com.brave.browser",
                "com.opera.browser",
                "com.sec.android.app.sbrowser"
            )
        ),
        MonitoredAppCategory(
            key = "sms",
            label = "SMS, Signal & Messages",
            description = "Google Messages, Samsung Messages, Signal, System MMS",
            packagePrefixes = listOf(
                "com.google.android.apps.messaging",
                "com.samsung.android.messaging",
                "com.android.mms",
                "com.motorola.messaging",
                "com.sonyericsson.conversations",
                "org.thoughtcrime.securesms"
            )
        ),
        MonitoredAppCategory(
            key = "email",
            label = "Gmail, Outlook & Email Clients",
            description = "Gmail, Microsoft Outlook, Yahoo, ProtonMail & mail apps",
            packagePrefixes = listOf(
                "com.google.android.gm",
                "com.microsoft.office.outlook",
                "com.yahoo.mobile.client.android.mail",
                "ch.protonmail.android",
                "net.thunderbird.android",
                "com.readdle.spark",
                "com.samsung.android.email.provider"
            )
        ),
        MonitoredAppCategory(
            key = "other",
            label = "All Other Apps (Universal)",
            description = "Snapchat, Teams, Discord, LinkedIn, Slack, X & new apps",
            packagePrefixes = listOf(
                "com.snapchat.android",
                "com.linkedin.android",
                "com.microsoft.teams",
                "com.discord",
                "com.slack",
                "com.skype",
                "com.viber",
                "com.truecaller",
                "com.twitter.android",
                "com.reddit.frontpage",
                "com.google.android.apps.dynamite",
                "com.android.shell"
            )
        )
    )

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun sp(context: Context? = null): SharedPreferences? {
        if (prefs == null && context != null) {
            init(context)
        }
        return prefs
    }

    fun isMonitoringEnabled(context: Context? = null): Boolean {
        return sp(context)?.getBoolean(KEY_MONITORING_ENABLED, true) ?: true
    }

    fun setMonitoringEnabled(enabled: Boolean, context: Context? = null) {
        sp(context)?.edit()?.putBoolean(KEY_MONITORING_ENABLED, enabled)?.apply()
    }

    fun arePushAlertsEnabled(context: Context? = null): Boolean {
        return sp(context)?.getBoolean(KEY_PUSH_ALERTS_ENABLED, true) ?: true
    }

    fun setPushAlertsEnabled(enabled: Boolean, context: Context? = null) {
        sp(context)?.edit()?.putBoolean(KEY_PUSH_ALERTS_ENABLED, enabled)?.apply()
    }

    fun isAppCategoryEnabled(categoryKey: String, context: Context? = null): Boolean {
        return sp(context)?.getBoolean(KEY_APP_PREFIX + categoryKey, true) ?: true
    }

    fun setAppCategoryEnabled(categoryKey: String, enabled: Boolean, context: Context? = null) {
        sp(context)?.edit()?.putBoolean(KEY_APP_PREFIX + categoryKey, enabled)?.apply()
    }

    fun getCategoryKeyForPackage(packageName: String): String {
        val lower = packageName.lowercase(Locale.ROOT)
        for (cat in MONITORED_APP_CATEGORIES) {
            if (cat.packagePrefixes.any { prefix -> lower.startsWith(prefix) || lower.contains(prefix) }) {
                return cat.key
            }
        }
        if (lower.contains("sms") || lower.contains("mms") || lower.contains("message") || lower.contains("messaging")) {
            return "sms"
        }
        if (lower.contains("mail")) {
            return "email"
        }
        return "other"
    }

    fun isPackageAllowedByUser(packageName: String, context: Context? = null): Boolean {
        val categoryKey = getCategoryKeyForPackage(packageName)
        return isAppCategoryEnabled(categoryKey, context)
    }

    fun getCustomServerHttpsUrl(context: Context? = null): String? {
        return sp(context)?.getString(KEY_CUSTOM_SERVER_URL, null)?.trim()?.ifBlank { null }
    }

    fun setCustomServerHttpsUrl(url: String?, context: Context? = null) {
        val clean = url?.trim()?.ifBlank { null }
        val editor = sp(context)?.edit() ?: return
        if (clean == null) {
            editor.remove(KEY_CUSTOM_SERVER_URL)
        } else {
            editor.putString(KEY_CUSTOM_SERVER_URL, clean)
        }
        editor.apply()
    }

    fun recordActivity(sourceApp: String, context: Context? = null) {
        sp(context)?.edit()
            ?.putLong(KEY_LAST_ACTIVITY_MILLIS, System.currentTimeMillis())
            ?.putString(KEY_LAST_ACTIVITY_SOURCE, sourceApp.take(60))
            ?.apply()
    }

    fun getLastActivitySummary(context: Context? = null): String? {
        val store = sp(context) ?: return null
        val millis = store.getLong(KEY_LAST_ACTIVITY_MILLIS, 0L)
        if (millis <= 0L) return null
        val source = store.getString(KEY_LAST_ACTIVITY_SOURCE, null)
        val formatted = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(millis))
        return if (!source.isNullOrBlank()) "$formatted ($source)" else formatted
    }

    fun clearActivity(context: Context? = null) {
        sp(context)?.edit()
            ?.remove(KEY_LAST_ACTIVITY_MILLIS)
            ?.remove(KEY_LAST_ACTIVITY_SOURCE)
            ?.apply()
    }
}
