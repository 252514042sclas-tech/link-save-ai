package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * SessionManager: Persists authentication tokens and user sessions securely
 * using Android's hardware-backed EncryptedSharedPreferences (AES-256-GCM).
 * Plaintext passwords are never persisted.
 *
 * Uses non-blocking in-memory state + serialized background disk writes so
 * UI composition, scrolling, and Keystore initialization never stall the main thread.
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
    private const val KEY_REMEMBER_ME = "remember_me"
    private const val KEY_REMEMBERED_EMAIL = "remembered_email"

    @Volatile
    private var prefs: SharedPreferences? = null
    @Volatile
    private var initialized = false
    private val initLock = Any()
    private val readyDeferred = CompletableDeferred<Unit>()
    private val diskWriter = Executors.newSingleThreadExecutor()

    @Volatile
    private var activeToken: String? = null
    @Volatile
    private var activeUserId: Int = -1
    @Volatile
    private var activeUserName: String? = null
    @Volatile
    private var activeUserEmail: String? = null
    @Volatile
    private var activeLoggedIn: Boolean = false
    @Volatile
    private var activeRememberMe: Boolean = true
    @Volatile
    private var activeRememberedEmail: String? = null

    fun isReady(): Boolean = initialized

    /**
     * Ensures hardware-encrypted preferences are initialized on Dispatchers.IO.
     * Safe to invoke multiple times concurrently without blocking Main Thread.
     */
    suspend fun ensureInitialized(context: Context) {
        if (!initialized) {
            withContext(Dispatchers.IO) {
                init(context.applicationContext)
            }
        }
        readyDeferred.await()
    }

    /**
     * Initializes hardware-encrypted preferences using MasterKey (AES-256-GCM).
     * Idempotent and thread-safe; prefer calling via ensureInitialized() from Dispatchers.IO.
     */
    fun init(context: Context) {
        if (initialized) return
        synchronized(initLock) {
            if (initialized) return
            val appCtx = context.applicationContext
            val loadedPrefs = try {
                val masterKey = MasterKey.Builder(appCtx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()

                EncryptedSharedPreferences.create(
                    appCtx,
                    SECURE_PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize EncryptedSharedPreferences, falling back to private prefs", e)
                appCtx.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE)
            }

            prefs = loadedPrefs
            migrateLegacyPrefs(appCtx, loadedPrefs)

            val savedRememberMe = loadedPrefs.getBoolean(KEY_REMEMBER_ME, true)
            activeRememberMe = savedRememberMe
            activeRememberedEmail = if (savedRememberMe) loadedPrefs.getString(KEY_REMEMBERED_EMAIL, null) else null

            val savedLoggedIn = loadedPrefs.getBoolean(KEY_IS_LOGGED_IN, false)
            val savedToken = loadedPrefs.getString(KEY_TOKEN, null)

            if (savedRememberMe && savedLoggedIn && !savedToken.isNullOrBlank()) {
                activeToken = savedToken
                activeUserId = loadedPrefs.getInt(KEY_USER_ID, -1)
                activeUserName = loadedPrefs.getString(KEY_USER_NAME, null)
                activeUserEmail = loadedPrefs.getString(KEY_USER_EMAIL, null)
                activeLoggedIn = true
                RetrofitClient.setAuthToken(savedToken)
            } else {
                // If user opted out of "Remember me" on their last sign-in, clear auto-login on cold start
                if (!savedRememberMe && (savedLoggedIn || !savedToken.isNullOrBlank())) {
                    loadedPrefs.edit()
                        .remove(KEY_TOKEN)
                        .remove(KEY_USER_ID)
                        .remove(KEY_USER_NAME)
                        .remove(KEY_USER_EMAIL)
                        .putBoolean(KEY_IS_LOGGED_IN, false)
                        .apply()
                }
                activeToken = null
                activeUserId = -1
                activeUserName = null
                activeUserEmail = null
                activeLoggedIn = false
                RetrofitClient.setAuthToken(null)
            }

            initialized = true
            readyDeferred.complete(Unit)
        }
    }

    private fun migrateLegacyPrefs(context: Context, targetPrefs: SharedPreferences) {
        try {
            val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            val legacyToken = legacy.getString(KEY_TOKEN, null)
            val existingToken = targetPrefs.getString(KEY_TOKEN, null)
            if (!legacyToken.isNullOrBlank() && existingToken.isNullOrBlank()) {
                val userId = legacy.getInt(KEY_USER_ID, -1)
                val name = legacy.getString(KEY_USER_NAME, "") ?: ""
                val email = legacy.getString(KEY_USER_EMAIL, "") ?: ""
                targetPrefs.edit().apply {
                    putString(KEY_TOKEN, legacyToken)
                    putInt(KEY_USER_ID, userId)
                    putString(KEY_USER_NAME, name)
                    putString(KEY_USER_EMAIL, email)
                    putBoolean(KEY_IS_LOGGED_IN, true)
                    putBoolean(KEY_REMEMBER_ME, true)
                    if (email.isNotBlank()) putString(KEY_REMEMBERED_EMAIL, email)
                    apply()
                }
                legacy.edit().clear().apply()
                Log.i(TAG, "Successfully migrated legacy session to EncryptedSharedPreferences")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Legacy session migration skipped: ${e.message}")
        }
    }

    @JvmOverloads
    fun saveSession(
        token: String,
        userId: Int,
        name: String,
        email: String,
        rememberMe: Boolean = activeRememberMe
    ) {
        activeToken = token
        activeUserId = userId
        activeUserName = name
        activeUserEmail = email
        activeLoggedIn = true
        activeRememberMe = rememberMe
        activeRememberedEmail = if (rememberMe) email.trim() else null
        RetrofitClient.setAuthToken(token)

        val sp = prefs ?: return
        diskWriter.execute {
            try {
                sp.edit().apply {
                    putBoolean(KEY_REMEMBER_ME, rememberMe)
                    if (rememberMe) {
                        putString(KEY_REMEMBERED_EMAIL, email.trim())
                        putString(KEY_TOKEN, token)
                        putInt(KEY_USER_ID, userId)
                        putString(KEY_USER_NAME, name)
                        putString(KEY_USER_EMAIL, email)
                        putBoolean(KEY_IS_LOGGED_IN, true)
                    } else {
                        // Keep session in RAM for current run only; clear auto-login persistence
                        remove(KEY_REMEMBERED_EMAIL)
                        remove(KEY_TOKEN)
                        remove(KEY_USER_ID)
                        remove(KEY_USER_NAME)
                        remove(KEY_USER_EMAIL)
                        putBoolean(KEY_IS_LOGGED_IN, false)
                    }
                    commit()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed persisting session to encrypted prefs: ${e.message}")
            }
        }
    }

    fun clearSession() {
        val keepEmail = activeRememberMe
        activeToken = null
        activeUserId = -1
        activeUserName = null
        activeUserEmail = null
        activeLoggedIn = false
        if (!keepEmail) {
            activeRememberedEmail = null
        }
        RetrofitClient.setAuthToken(null)

        val sp = prefs ?: return
        diskWriter.execute {
            try {
                sp.edit().apply {
                    remove(KEY_TOKEN)
                    remove(KEY_USER_ID)
                    remove(KEY_USER_NAME)
                    remove(KEY_USER_EMAIL)
                    putBoolean(KEY_IS_LOGGED_IN, false)
                    putBoolean(KEY_REMEMBER_ME, keepEmail)
                    if (!keepEmail) {
                        remove(KEY_REMEMBERED_EMAIL)
                    }
                    commit()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed clearing session from encrypted prefs: ${e.message}")
            }
        }
    }

    fun getToken(): String? = activeToken
    fun getUserId(): Int = activeUserId
    fun getUserName(): String? = activeUserName
    fun getUserEmail(): String? = activeUserEmail
    fun isLoggedIn(): Boolean = activeLoggedIn && !activeToken.isNullOrBlank()
    fun isRememberMeEnabled(): Boolean = activeRememberMe
    fun getRememberedEmail(): String? = if (activeRememberMe) activeRememberedEmail else null
}
