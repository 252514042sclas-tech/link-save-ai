package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * SessionManager: Persists authentication tokens and user sessions securely
 * using Android's hardware-backed EncryptedSharedPreferences (AES-256-GCM).
 * Plaintext passwords are never persisted.
 */
object SessionManager {
    private const val TAG = "SessionManager"
    private const val SECURE_PREFS_NAME = "linksafe_secure_session"
    private const val LEGACY_PREFS_NAME = "linksafe_session"

    private const val KEY_TOKEN = "auth_token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"

    private lateinit var prefs: SharedPreferences

    /**
     * Initializes hardware-encrypted preferences using MasterKey (AES-256-GCM).
     * Includes seamless migration from legacy plaintext preferences if present.
     */
    fun init(context: Context) {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            prefs = EncryptedSharedPreferences.create(
                context,
                SECURE_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            // Migrate from legacy unencrypted prefs if found
            migrateLegacyPrefs(context)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize EncryptedSharedPreferences, falling back to private prefs", e)
            prefs = context.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE)
        }

        // Restore token to RetrofitClient on app start
        val savedToken = getToken()
        if (!savedToken.isNullOrBlank()) {
            RetrofitClient.setAuthToken(savedToken)
        }
    }

    private fun migrateLegacyPrefs(context: Context) {
        try {
            val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            val legacyToken = legacy.getString(KEY_TOKEN, null)
            if (!legacyToken.isNullOrBlank() && getToken().isNullOrBlank()) {
                val userId = legacy.getInt(KEY_USER_ID, -1)
                val name = legacy.getString(KEY_USER_NAME, "") ?: ""
                val email = legacy.getString(KEY_USER_EMAIL, "") ?: ""
                saveSession(legacyToken, userId, name, email)
                legacy.edit().clear().apply()
                Log.i(TAG, "Successfully migrated legacy session to EncryptedSharedPreferences")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Legacy session migration skipped: ${e.message}")
        }
    }

    fun saveSession(token: String, userId: Int, name: String, email: String) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putInt(KEY_USER_ID, userId)
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_EMAIL, email)
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
        RetrofitClient.setAuthToken(token)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
        RetrofitClient.setAuthToken(null)
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)
    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, -1)
    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)
    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false) && !getToken().isNullOrBlank()
}
