package com.example.linksaveai.util

import androidx.compose.ui.graphics.Color

/**
 * LinkSafe AI Password Security Engine
 * Enforces cybersecurity standards for password complexity and provides real-time strength scoring.
 */
object PasswordSecurityUtils {

    data class RequirementStatus(
        val id: String,
        val label: String,
        val isMet: Boolean
    )

    enum class StrengthLevel(
        val title: String,
        val score: Int, // 1 to 4
        val progress: Float, // 0.25f to 1.0f
        val color: Color
    ) {
        VERY_WEAK("Very Weak", 1, 0.25f, Color(0xFFE53935)),   // Red
        WEAK("Weak", 2, 0.50f, Color(0xFFFB8C00)),             // Orange
        MEDIUM("Medium", 3, 0.75f, Color(0xFFFDD835)),         // Amber / Gold
        STRONG("Strong", 4, 1.00f, Color(0xFF43A047))          // Green
    }

    private val SPECIAL_CHARS_REGEX = Regex("[!@#\$%^&*?_\\-]")

    fun hasMinLength(password: String): Boolean = password.length >= 8

    fun hasUppercase(password: String): Boolean = password.any { it.isUpperCase() }

    fun hasLowercase(password: String): Boolean = password.any { it.isLowerCase() }

    fun hasDigit(password: String): Boolean = password.any { it.isDigit() }

    fun hasSpecialChar(password: String): Boolean = password.contains(SPECIAL_CHARS_REGEX)

    fun getRequirements(password: String): List<RequirementStatus> {
        return listOf(
            RequirementStatus("length", "Minimum 8 characters", hasMinLength(password)),
            RequirementStatus("upper", "One uppercase letter (A–Z)", hasUppercase(password)),
            RequirementStatus("lower", "One lowercase letter (a–z)", hasLowercase(password)),
            RequirementStatus("digit", "One number (0–9)", hasDigit(password)),
            RequirementStatus("special", "One special character (!@#\$%^&*?_-)", hasSpecialChar(password))
        )
    }

    fun isStrong(password: String): Boolean {
        return hasMinLength(password) &&
                hasUppercase(password) &&
                hasLowercase(password) &&
                hasDigit(password) &&
                hasSpecialChar(password)
    }

    fun calculateStrength(password: String): StrengthLevel {
        if (password.isEmpty()) return StrengthLevel.VERY_WEAK

        var criteriaPassed = 0
        if (hasMinLength(password)) criteriaPassed++
        if (hasUppercase(password)) criteriaPassed++
        if (hasLowercase(password)) criteriaPassed++
        if (hasDigit(password)) criteriaPassed++
        if (hasSpecialChar(password)) criteriaPassed++

        return when {
            criteriaPassed == 5 -> StrengthLevel.STRONG
            criteriaPassed >= 4 && password.length >= 8 -> StrengthLevel.MEDIUM
            criteriaPassed >= 2 -> StrengthLevel.WEAK
            else -> StrengthLevel.VERY_WEAK
        }
    }

    fun getMissingRequirementMessages(password: String): List<String> {
        val messages = mutableListOf<String>()
        if (password.isEmpty()) {
            messages.add("Password is required.")
            return messages
        }
        if (!hasMinLength(password)) {
            messages.add("Password must contain at least 8 characters.")
        }
        if (!hasUppercase(password)) {
            messages.add("Add at least one uppercase letter.")
        }
        if (!hasLowercase(password)) {
            messages.add("Add at least one lowercase letter.")
        }
        if (!hasDigit(password)) {
            messages.add("Add at least one number.")
        }
        if (!hasSpecialChar(password)) {
            messages.add("Add at least one special character (!@#\$%^&*?_-).")
        }
        return messages
    }
}

