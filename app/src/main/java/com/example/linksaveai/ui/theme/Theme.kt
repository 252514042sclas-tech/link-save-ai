package com.example.linksaveai.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ============================================================================
// DYNAMIC CYBERSECURITY DESIGN SYSTEM PALETTE
// ============================================================================

data class CyberPalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundGradient: Brush,
    val surface: Color,
    val surfaceElevated: Color,
    val card: Color,
    val cardElevated: Color,
    val cardGradient: Brush,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val primaryGradient: Brush,
    val secondary: Color,
    val accentCyan: Color,
    val accentIndigo: Color,
    val success: Color,
    val successContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val neutral: Color,
    val inputContainer: Color,
    val bottomBarBackground: Color
)

// ─── Cyber Dark Palette (High-Contrast Defensive Theme) ─────────────────────
val DarkCyberPalette = CyberPalette(
    isDark = true,
    background = CyberDark,
    backgroundGradient = CyberDarkBgGradient,
    surface = CyberSlate,
    surfaceElevated = CyberCardElevatedDark,
    card = CyberCardDark,
    cardElevated = CyberCardElevatedDark,
    cardGradient = CyberCardDarkGradient,
    border = CyberBorderDark,
    borderSubtle = CyberBorderSubtleDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark,
    primary = CyanAccent,
    primaryGradient = CyberPrimaryGradient,
    secondary = CyberIndigo,
    accentCyan = CyanAccent,
    accentIndigo = CyberIndigo,
    success = CyberSuccess,
    successContainer = CyberSuccessContainerDark,
    danger = CyberDanger,
    dangerContainer = CyberDangerContainerDark,
    warning = CyberWarning,
    warningContainer = CyberWarningContainerDark,
    neutral = CyberNeutral,
    inputContainer = CyberSlate,
    bottomBarBackground = CyberDarkBgStart
)

// ─── Cyber Light Palette (Modern Crisp Theme) ───────────────────────────────
val LightCyberPalette = CyberPalette(
    isDark = false,
    background = CyberLightBgStart,
    backgroundGradient = CyberLightBgGradient,
    surface = CyberLightSurface,
    surfaceElevated = CyberLightCardElevated,
    card = CyberLightCard,
    cardElevated = CyberLightCardElevated,
    cardGradient = CyberCardLightGradient,
    border = CyberLightBorder,
    borderSubtle = CyberLightBorderSubtle,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextMutedLight,
    primary = Color(0xFF0284C7),
    primaryGradient = Brush.horizontalGradient(listOf(Color(0xFF0284C7), CyberIndigo)),
    secondary = CyberIndigo,
    accentCyan = Color(0xFF0284C7),
    accentIndigo = CyberIndigo,
    success = Color(0xFF059669),
    successContainer = CyberSuccessContainerLight,
    danger = Color(0xFFDC2626),
    dangerContainer = CyberDangerContainerLight,
    warning = Color(0xFFD97706),
    warningContainer = CyberWarningContainerLight,
    neutral = CyberNeutral,
    inputContainer = Color(0xFFF1F5F9),
    bottomBarBackground = Color.White
)

val LocalCyberPalette = compositionLocalOf { DarkCyberPalette }

object CyberTheme {
    val colors: CyberPalette
        @Composable
        get() = LocalCyberPalette.current
}

// ─── Material 3 Dark Color Scheme ──────────────────────────────────────────
private val CybersecurityDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = CyberDark,
    primaryContainer = CyberCardElevatedDark,
    onPrimaryContainer = CyanAccent,
    secondary = CyberIndigo,
    onSecondary = Color.White,
    secondaryContainer = CyberSlate,
    onSecondaryContainer = Color(0xFFC7D2FE),
    background = CyberDark,
    onBackground = TextPrimaryDark,
    surface = CyberSlate,
    onSurface = TextPrimaryDark,
    surfaceVariant = CyberCardDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = CyberBorderDark,
    outlineVariant = CyberBorderSubtleDark,
    error = CyberDanger,
    onError = Color.White,
    errorContainer = CyberDangerContainerDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

// ─── Material 3 Light Color Scheme ─────────────────────────────────────────
private val CybersecurityLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0369A1),
    secondary = CyberIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEF2FF),
    onSecondaryContainer = Color(0xFF3730A3),
    background = CyberLightBgStart,
    onBackground = TextPrimaryLight,
    surface = CyberLightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = CyberLightCardElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = CyberLightBorder,
    outlineVariant = CyberLightBorderSubtle,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = CyberDangerContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun LinkSaveAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val cyberPalette = if (darkTheme) DarkCyberPalette else LightCyberPalette
    val materialColorScheme = if (darkTheme) CybersecurityDarkColorScheme else CybersecurityLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, darkTheme) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                val barColor = if (darkTheme) CyberDarkBgStart.toArgb() else CyberLightBgStart.toArgb()
                @Suppress("DEPRECATION")
                window.statusBarColor = barColor
                @Suppress("DEPRECATION")
                window.navigationBarColor = barColor
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            onDispose {}
        }
    }

    CompositionLocalProvider(LocalCyberPalette provides cyberPalette) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content
        )
    }
}
