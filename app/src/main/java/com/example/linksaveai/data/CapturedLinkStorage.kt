package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Persists captured notification links across app closures and device reboots
 * using Android SharedPreferences and Gson.
 */
object CapturedLinkStorage {
    private const val PREFS_NAME = "linksafe_captured_links_prefs"
    private const val KEY_LINKS_JSON = "captured_links_json"
    private const val MAX_SAVED_LINKS = 50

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

    /**
     * Saves a newly captured link. Returns true if saved, or false if it is a duplicate.
     */
    @Synchronized
    fun saveCapturedLink(item: CapturedLinkItem, context: Context? = null): Boolean {
        val sp = getSharedPreferences(context) ?: return false
        val currentList = getCapturedLinks(context).toMutableList()

        // Deduplication check: ignore if URL was captured within the last 10 minutes or exists at the top
        val isRecentDuplicate = currentList.take(10).any { existing ->
            existing.url.equals(item.url, ignoreCase = true) &&
                    (System.currentTimeMillis() - existing.timestamp < 10 * 60 * 1000L)
        }
        if (isRecentDuplicate) {
            return false
        }

        // Remove exact same URL if already exists anywhere in list, so it moves to top
        currentList.removeAll { it.url.equals(item.url, ignoreCase = true) }

        // Insert at the front (most recent)
        currentList.add(0, item)

        // Limit maximum history size
        val trimmedList = currentList.take(MAX_SAVED_LINKS)

        try {
            val json = gson.toJson(trimmedList)
            sp.edit().putString(KEY_LINKS_JSON, json).apply()
            return true
        } catch (_: Exception) {
            return false
        }
    }

    @Synchronized
    fun getCapturedLinks(context: Context? = null): List<CapturedLinkItem> {
        val sp = getSharedPreferences(context) ?: return emptyList()
        val json = sp.getString(KEY_LINKS_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<CapturedLinkItem>>() {}.type
            gson.fromJson<List<CapturedLinkItem>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun getLatestCapturedLink(context: Context? = null): CapturedLinkItem? {
        return getCapturedLinks(context).firstOrNull()
    }

    @Synchronized
    fun markAnalysed(url: String, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val currentList = getCapturedLinks(context).map {
            if (it.url.equals(url, ignoreCase = true)) it.copy(isAnalysed = true) else it
        }
        try {
            val json = gson.toJson(currentList)
            sp.edit().putString(KEY_LINKS_JSON, json).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun clearCapturedLinks(context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        sp.edit().remove(KEY_LINKS_JSON).apply()
    }
}
