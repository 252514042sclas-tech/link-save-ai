package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Persists captured notification links across app closures and device reboots
 * using Android SharedPreferences and Gson, with deduplication & sync support.
 */
object CapturedLinkStorage {
    private const val PREFS_NAME = "linksafe_captured_links_prefs"
    private const val KEY_LINKS_JSON = "captured_links_json"
    private const val MAX_SAVED_LINKS = 100
    // Short window to collapse simultaneous Android child + group-summary notification bursts
    // without suppressing genuinely new repeat messages/emails arriving shortly after.
    private const val SAME_APP_BURST_DEDUP_MS = 20_000L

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

    private fun isSameSourceApp(a: CapturedLinkItem, b: CapturedLinkItem): Boolean {
        val pkgA = a.packageName.trim()
        val pkgB = b.packageName.trim()
        if (pkgA.isNotEmpty() && pkgB.isNotEmpty()) {
            return pkgA.equals(pkgB, ignoreCase = true)
        }
        return a.sourceApp.trim().equals(b.sourceApp.trim(), ignoreCase = true)
    }

    /**
     * Saves a newly captured link. Returns true if newly stored, false if recent same-app duplicate.
     */
    @Synchronized
    fun saveCapturedLink(item: CapturedLinkItem, context: Context? = null): Boolean {
        val sp = getSharedPreferences(context) ?: return false
        val currentList = getCapturedLinks(context).toMutableList()
        val now = System.currentTimeMillis()

        // Deduplication check: collapse only immediate duplicate bursts from the SAME app (20 seconds),
        // e.g. Android posting child + GROUP_SUMMARY together, while allowing cross-app (WhatsApp -> Gmail)
        // and repeat messages/re-tests arriving after the burst window to re-scan and alert normally.
        val isRecentSameAppDuplicate = currentList.take(25).any { existing ->
            existing.url.equals(item.url, ignoreCase = true) &&
                isSameSourceApp(existing, item) &&
                existing.timestamp > 0L &&
                (now - existing.timestamp) < SAME_APP_BURST_DEDUP_MS &&
                (existing.timestamp - now) < (60 * 1000L)
        }
        if (isRecentSameAppDuplicate) {
            return false
        }

        // Keep unique (url, source_app) entries tidy while preserving other apps' captures
        currentList.removeAll { it.url.equals(item.url, ignoreCase = true) && isSameSourceApp(it, item) }
        currentList.add(0, item)

        val trimmedList = currentList.take(MAX_SAVED_LINKS)
        return try {
            sp.edit().putString(KEY_LINKS_JSON, gson.toJson(trimmedList)).apply()
            true
        } catch (_: Exception) {
            false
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
    fun updateFromRemoteSync(remoteItems: List<CapturedLinkItem>, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val existingList = getCapturedLinks(context)
        val localOnly = existingList.filter { local ->
            local.remoteId == null && remoteItems.none { remote -> remote.url.equals(local.url, ignoreCase = true) }
        }
        val mergedRemote = remoteItems.map { remote ->
            val matchingLocal = existingList.firstOrNull {
                it.url.equals(remote.url, ignoreCase = true) && isSameSourceApp(it, remote)
            }
            if (matchingLocal != null && matchingLocal.timestamp > remote.timestamp) {
                remote.copy(timestamp = matchingLocal.timestamp)
            } else {
                remote
            }
        }
        val merged = (mergedRemote + localOnly).take(MAX_SAVED_LINKS)
        try {
            sp.edit().putString(KEY_LINKS_JSON, gson.toJson(merged)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun updateCapturedItem(updated: CapturedLinkItem, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val currentList = getCapturedLinks(context).toMutableList()
        val idx = currentList.indexOfFirst {
            (updated.remoteId != null && it.remoteId == updated.remoteId) ||
                it.id == updated.id ||
                it.url.equals(updated.url, ignoreCase = true)
        }
        if (idx >= 0) {
            currentList[idx] = updated
        } else {
            currentList.add(0, updated)
        }
        try {
            sp.edit().putString(KEY_LINKS_JSON, gson.toJson(currentList.take(MAX_SAVED_LINKS))).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun markAnalysed(url: String, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val currentList = getCapturedLinks(context).map {
            if (it.url.equals(url, ignoreCase = true)) it.copy(isAnalysed = true) else it
        }
        try {
            sp.edit().putString(KEY_LINKS_JSON, gson.toJson(currentList)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun removeCapturedLink(urlOrId: String, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val filtered = getCapturedLinks(context).filterNot {
            it.id == urlOrId || it.url.equals(urlOrId, ignoreCase = true) || it.remoteId?.toString() == urlOrId
        }
        try {
            sp.edit().putString(KEY_LINKS_JSON, gson.toJson(filtered)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun clearCapturedLinks(context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        sp.edit().remove(KEY_LINKS_JSON).apply()
    }
}
