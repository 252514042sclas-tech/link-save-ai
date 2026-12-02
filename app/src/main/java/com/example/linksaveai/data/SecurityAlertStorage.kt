package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Permanently stores security alerts intercepted by the LinkSafe AI detection engine.
 * Supports mark as read, delete, and clear operations with atomic SharedPreferences persistence.
 */
object SecurityAlertStorage {
    private const val PREFS_NAME = "linksafe_security_alerts_prefs"
    private const val KEY_ALERTS_JSON = "alerts_records_json"
    private const val MAX_ALERTS = 250

    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun getSharedPreferences(context: Context? = null): SharedPreferences? {
        if (prefs == null && context != null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        return prefs
    }

    @Synchronized
    fun saveAlert(alert: SecurityAlert, context: Context? = null): Boolean {
        val sp = getSharedPreferences(context) ?: return false
        val current = getAlerts(context).toMutableList()

        // Deduplicate by URL and preserve read status if already read
        val existingIndex = current.indexOfFirst {
            it.id == alert.id || it.detectedUrl.equals(alert.detectedUrl, ignoreCase = true)
        }
        val mergedAlert = if (existingIndex >= 0) {
            val existing = current[existingIndex]
            alert.copy(
                isRead = existing.isRead,
                originalMessage = if (alert.originalMessage.isNotBlank()) alert.originalMessage else existing.originalMessage
            )
        } else {
            alert
        }

        current.removeAll {
            it.id == mergedAlert.id || it.detectedUrl.equals(mergedAlert.detectedUrl, ignoreCase = true)
        }
        current.add(0, mergedAlert)

        return try {
            val json = gson.toJson(current.take(MAX_ALERTS))
            sp.edit().putString(KEY_ALERTS_JSON, json).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun getAlerts(context: Context? = null): List<SecurityAlert> {
        val sp = getSharedPreferences(context) ?: return emptyList()
        val json = sp.getString(KEY_ALERTS_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SecurityAlert>>() {}.type
            gson.fromJson<List<SecurityAlert>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun markAsRead(alertId: String, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val current = getAlerts(context).map {
            if (it.id == alertId) it.copy(isRead = true) else it
        }
        try {
            sp.edit().putString(KEY_ALERTS_JSON, gson.toJson(current)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun markAllAsRead(context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val current = getAlerts(context).map { it.copy(isRead = true) }
        try {
            sp.edit().putString(KEY_ALERTS_JSON, gson.toJson(current)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun deleteAlert(alertId: String, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val current = getAlerts(context).filterNot { it.id == alertId }
        try {
            sp.edit().putString(KEY_ALERTS_JSON, gson.toJson(current)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun clearAll(context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        try {
            sp.edit().remove(KEY_ALERTS_JSON).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun getUnreadCount(context: Context? = null): Int {
        return getAlerts(context).count { !it.isRead }
    }
}
