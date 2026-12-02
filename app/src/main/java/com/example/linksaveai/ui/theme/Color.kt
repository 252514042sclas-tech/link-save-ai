package com.example.linksaveai.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// LINKSAFE AI — PREMIUM CYBERSECURITY PALETTE (DARK & LIGHT DUAL THEME)
// ============================================================================

// ─── Dark Mode Specific Palette ─────────────────────────────────────────────
val CyberDarkBgStart = Color(0xFF070D18)         // Deepest space navy start
val CyberDarkBgEnd = Color(0xFF0D1B30)           // Deep blue-navy gradient end
val CyberDark = Color(0xFF080F1E)                // Primary dark background
val CyberSlate = Color(0xFF101B2D)               // Secondary dark surface
val CyberCardDark = Color(0xFF152238)            // Elevated card container
val CyberCardElevatedDark = Color(0xFF1C2E4A)    // High elevation surface
val CyberBorderDark = Color(0xFF223754)          // Modern cyber border
val CyberBorderSubtleDark = Color(0xFF182840)    // Inactive card divider

val TextPrimaryDark = Color(0xFFF8FAFC)          // High contrast white (Slate 50)
val TextSecondaryDark = Color(0xFF94A3B8)        // Cool secondary slate (Slate 400)
val TextMutedDark = Color(0xFF64748B)            // Muted timestamps/hints (Slate 500)

// ─── Light Mode Specific Palette ────────────────────────────────────────────
val CyberLightBgStart = Color(0xFFF3F7FD)        // Soft airy cybersecurity blue start
val CyberLightBgEnd = Color(0xFFE4EEFA)          // Gentle cool gradient end
val CyberLightSurface = Color(0xFFFFFFFF)        // Crisp white card surface
val CyberLightCard = Color(0xFFFFFFFF)           // Clean card background
val CyberLightCardElevated = Color(0xFFF8FAFD)   // Subtly elevated light card
val CyberLightBorder = Color(0xFFD4E2F3)         // Soft high-tech border
val CyberLightBorderSubtle = Color(0xFFE6EFF9)   // Subtle light divider

val TextPrimaryLight = Color(0xFF0B1728)         // Deep cybersecurity navy (crisp & accessible)
val TextSecondaryLight = Color(0xFF475569)       // Professional slate body (Slate 600)
val TextMutedLight = Color(0xFF64748B)           // Muted secondary (Slate 500)

// ─── Core Accents & Indicators (Signature Colors) ───────────────────────────
val ElectricCyan = Color(0xFF00E5FF)             // Vibrant electric cyan highlight
val CyanAccent = Color(0xFF22D3EE)               // Secondary cyan
val CyanGlow = Color(0xFF06B6D4)                 // Deep cyan glow
val CyanLight = Color(0xFFCFFAFE)                // Soft cyan chip background

val CyberIndigo = Color(0xFF6366F1)              // Deep high-tech indigo accent
val IndigoDark = Color(0xFF4338CA)               // Gradient end indigo
val IndigoLight = Color(0xFF4F46E5)

// Status & Security Classification
val CyberSuccess = Color(0xFF10B981)             // Emerald 500 - Legitimate / Verified Safe
val CyberSuccessContainerDark = Color(0xFF064E3B)
val CyberSuccessContainerLight = Color(0xFFD1FAE5)

val CyberDanger = Color(0xFFEF4444)              // Rose 500 - Phishing / Threat Detected
val CyberDangerContainerDark = Color(0xFF7F1D1D)
val CyberDangerContainerLight = Color(0xFFFEE2E2)

val CyberWarning = Color(0xFFF59E0B)             // Amber 500 - Suspicious / Caution
val CyberWarningContainerDark = Color(0xFF78350F)
val CyberWarningContainerLight = Color(0xFFFEF3C7)

val CyberNeutral = Color(0xFF6366F1)             // Neutral / Unable to Verify

// ─── Signature High-Tech Gradients ──────────────────────────────────────────
val CyberPrimaryGradient = Brush.horizontalGradient(
    colors = listOf(CyanAccent, CyberIndigo)
)

val CyberSuccessGradient = Brush.horizontalGradient(
    colors = listOf(CyberSuccess, Color(0xFF059669))
)

val CyberDangerGradient = Brush.horizontalGradient(
    colors = listOf(CyberDanger, Color(0xFFDC2626))
)

val CyberWarningGradient = Brush.horizontalGradient(
    colors = listOf(CyberWarning, Color(0xFFD97706))
)

val CyberDarkBgGradient = Brush.verticalGradient(
    colors = listOf(CyberDarkBgStart, CyberDarkBgEnd)
)

val CyberLightBgGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFF2F7FE),
        Color(0xFFEBF3FC),
        Color(0xFFE1EDFA)
    )
)

val CyberCardDarkGradient = Brush.verticalGradient(
    colors = listOf(CyberCardDark, CyberSlate)
)

val CyberCardLightGradient = Brush.verticalGradient(
    colors = listOf(Color.White, Color(0xFFF8FAFD))
)

// ─── Backward Compatibility Aliases ─────────────────────────────────────────
val CyberCard = CyberCardDark
val CyberCardElevated = CyberCardElevatedDark
val CyberBorder = CyberBorderDark
val CyberBorderFocused = CyanAccent
val TextPrimary = TextPrimaryDark
val TextSecondary = TextSecondaryDark
val TextMuted = TextMutedDark
val CyberDangerContainer = CyberDangerContainerDark
val CyberSuccessContainer = CyberSuccessContainerDark
val CyberWarningContainer = CyberWarningContainerDark
val CyberCardGradient = CyberCardDarkGradient

val NavyPrimary = CyberDark
val DeepBlue = CyberSlate
val SafeGreen = CyberSuccess
val WarningOrange = CyberWarning
val ErrorRed = CyberDanger
val SurfaceDark = CyberCardDark
val BackgroundDark = CyberDark
val SurfaceLight = CyberLightSurface
val BackgroundLight = CyberLightBgStart
