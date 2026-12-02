package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Privacy-preserving preferences for Notification Monitoring:
 * - Stores ONLY user ON/OFF monitoring toggle and lightweight metadata (last activity time & source app).
 * - Never stores OTPs, passwords, or full notification message bodies.
 */
object MonitoringPreferences {
    private const val PREFS_NAME = "linksafe_monitoring_prefs"
    private const val KEY_MONITORING_ENABLED = "monitoring_enabled"
    private const val KEY_LAST_ACTIVITY_MILLIS = "last_activity_millis"
    private const val KEY_LAST_ACTIVITY_SOURCE = "last_activity_source"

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
