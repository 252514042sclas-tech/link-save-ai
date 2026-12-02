package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Permanently persists detected spam and phishing records on-device using SharedPreferences + Gson.
 * Only suspicious/phishing detections are stored; legitimate/safe items are strictly excluded.
 */
object SpamHistoryStorage {
    private const val PREFS_NAME = "linksafe_spam_history_prefs"
    private const val KEY_SPAM_RECORDS_JSON = "spam_records_json"
    private const val MAX_RECORDS = 200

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
     * Saves a spam/phishing record permanently. Ignores safe/legitimate items.
     */
    @Synchronized
    fun saveSpamRecord(record: SpamRecord, context: Context? = null): Boolean {
        if (record.status.equals("Safe", ignoreCase = true) ||
            record.status.equals("Legitimate", ignoreCase = true) ||
            record.prediction.equals("legitimate", ignoreCase = true)
        ) {
            return false
        }

        val sp = getSharedPreferences(context) ?: return false
        val current = getSpamRecords(context).toMutableList()

        // Preserve richer originalMessage if an existing record already had one for the same URL
        val existingMatch = current.firstOrNull {
            it.id == record.id || it.detectedUrl.equals(record.detectedUrl, ignoreCase = true)
        }
        val mergedRecord = if (existingMatch != null && record.originalMessage.isBlank() && existingMatch.originalMessage.isNotBlank()) {
            record.copy(originalMessage = existingMatch.originalMessage)
        } else {
            record
        }

        current.removeAll {
            it.id == mergedRecord.id || it.detectedUrl.equals(mergedRecord.detectedUrl, ignoreCase = true)
        }
        current.add(0, mergedRecord)

        return try {
            val json = gson.toJson(current.take(MAX_RECORDS))
            sp.edit().putString(KEY_SPAM_RECORDS_JSON, json).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun getSpamRecords(context: Context? = null): List<SpamRecord> {
        val sp = getSharedPreferences(context) ?: return emptyList()
        val json = sp.getString(KEY_SPAM_RECORDS_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SpamRecord>>() {}.type
            (gson.fromJson<List<SpamRecord>>(json, type) ?: emptyList())
                .filterNot {
                    it.status.equals("Safe", ignoreCase = true) ||
                        it.status.equals("Legitimate", ignoreCase = true) ||
                        it.prediction.equals("legitimate", ignoreCase = true)
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun deleteSpamRecord(id: String, context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        val updated = getSpamRecords(context).filterNot { it.id == id }
        try {
            sp.edit().putString(KEY_SPAM_RECORDS_JSON, gson.toJson(updated)).apply()
        } catch (_: Exception) {}
    }

    @Synchronized
    fun clearAll(context: Context? = null) {
        val sp = getSharedPreferences(context) ?: return
        sp.edit().remove(KEY_SPAM_RECORDS_JSON).apply()
    }
}
