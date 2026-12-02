package com.example.linksaveai.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

object ThemePreferences {
    private const val PREFS_NAME = "linksafe_theme_prefs"
    private const val KEY_THEME_MODE = "app_theme_mode"
    private const val KEY_HAS_USER_SET = "has_user_set_theme"

    private lateinit var prefs: SharedPreferences
    private val _themeMode = MutableStateFlow(AppThemeMode.DARK)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    @Volatile
    private var systemDarkCached: Boolean = false

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedModeStr = prefs.getString(KEY_THEME_MODE, null)
        val initialMode = if (savedModeStr != null) {
            try {
                AppThemeMode.valueOf(savedModeStr)
            } catch (e: Exception) {
                AppThemeMode.DARK
            }
        } else {
            // Default to Cyber Dark Theme
            AppThemeMode.DARK
        }
        _themeMode.value = initialMode
    }

    fun hasUserSetTheme(): Boolean {
        return if (::prefs.isInitialized) prefs.getBoolean(KEY_HAS_USER_SET, false) else false
    }

    fun updateSystemDarkCache(isDark: Boolean) {
        systemDarkCached = isDark
    }

    fun isSystemDark(): Boolean = systemDarkCached

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        if (::prefs.isInitialized) {
            prefs.edit()
                .putString(KEY_THEME_MODE, mode.name)
                .putBoolean(KEY_HAS_USER_SET, true)
                .apply()
        }
    }

    fun setCyberDark(enabled: Boolean) {
        setThemeMode(if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun isDark(systemInDarkTheme: Boolean): Boolean {
        return when (_themeMode.value) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> systemInDarkTheme
        }
    }
}
