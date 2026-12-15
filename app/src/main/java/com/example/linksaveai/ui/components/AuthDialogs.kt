package com.example.linksaveai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.linksaveai.ui.theme.CyberTheme

@Composable
fun LinkSafeAuthDialog(
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    title: String,
    message: String,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    onDismissRequest: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = themeColors.cardElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.border),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon Badge
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(iconBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Message
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons
                Button(
                    onClick = onPrimaryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = primaryButtonText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                if (secondaryButtonText != null && onSecondaryClick != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onSecondaryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            text = secondaryButtonText,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5.A Login Success Dialog
 */
@Composable
fun LoginSuccessDialog(
    userName: String? = null,
    onContinue: () -> Unit
) {
    val subtitle = if (!userName.isNullOrBlank()) {
        "Login successful. Welcome back, $userName! You are now signed in."
    } else {
        "Login successful. You are now signed in."
    }

    LinkSafeAuthDialog(
        icon = Icons.Default.CheckCircle,
        iconTint = Color(0xFF2E7D32),
        iconBackground = Color(0xFFE8F5E9),
        title = "Welcome Back!",
        message = subtitle,
        primaryButtonText = "Continue",
        onPrimaryClick = onContinue
    )
}

/**
 * 5.B Login Failure Dialog
 */
@Composable
fun LoginFailureDialog(
    message: String = "Incorrect email or password. Please try again.",
    onTryAgain: () -> Unit = {},
    onDismiss: () -> Unit = onTryAgain
) {
    LinkSafeAuthDialog(
        icon = Icons.Default.ErrorOutline,
        iconTint = MaterialTheme.colorScheme.error,
        iconBackground = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
        title = "Login Failed",
        message = message,
        primaryButtonText = "Try Again",
        onPrimaryClick = onTryAgain,
        onDismissRequest = onDismiss
    )
}

/**
 * 5.C Session Expiry Dialog
 */
@Composable
fun SessionExpiredDialog(
    onLoginAgain: () -> Unit
) {
    LinkSafeAuthDialog(
        icon = Icons.Default.Timer,
        iconTint = Color(0xFFE65100),
        iconBackground = Color(0xFFFFF3E0),
        title = "Session Expired",
        message = "Please log in again to continue.",
        primaryButtonText = "Login Again",
        onPrimaryClick = onLoginAgain
    )
}

/**
 * 5.D Logout Confirmation Dialog
 */
@Composable
fun LogoutConfirmationDialog(
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    LinkSafeAuthDialog(
        icon = Icons.AutoMirrored.Filled.Logout,
        iconTint = MaterialTheme.colorScheme.error,
        iconBackground = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        title = "Confirm Logout",
        message = "Are you sure you want to log out of LinkSafe AI?",
        primaryButtonText = "Log Out",
        onPrimaryClick = onConfirmLogout,
        secondaryButtonText = "Cancel",
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    )
}

/**
 * Signup Success Dialog
 */
@Composable
fun SignUpSuccessDialog(
    userName: String,
    onContinue: () -> Unit = {},
    onGetStarted: () -> Unit = onContinue
) {
    LinkSafeAuthDialog(
        icon = Icons.Default.CheckCircle,
        iconTint = Color(0xFF006C50),
        iconBackground = Color(0xFFE0F2F1),
        title = "Account Created!",
        message = "Welcome aboard, $userName! Your LinkSafe AI security shield is active.",
        primaryButtonText = "Get Started",
        onPrimaryClick = {
            onContinue()
            if (onGetStarted !== onContinue) onGetStarted()
        }
    )
}

/**
 * Forgot Password Success Dialog
 */
@Composable
fun ForgotPasswordSuccessDialog(
    email: String,
    isLocalLog: Boolean = false,
    serverMessage: String? = null,
    onEnterToken: (() -> Unit)? = null,
    onBackToLogin: () -> Unit = {},
    onDismiss: () -> Unit = onBackToLogin
) {
    val dialogTitle = if (isLocalLog) "Reset Link Saved Locally" else "Check Your Inbox"
    val dialogMessage = serverMessage?.takeIf { it.isNotBlank() }
        ?: if (isLocalLog) {
            "SMTP is not configured; reset link for $email was saved locally to backend/logs/mail_outbox.log on the server PC."
        } else {
            "Password reset instructions have been sent to $email."
        }

    LinkSafeAuthDialog(
        icon = Icons.Default.LockReset,
        iconTint = Color(0xFF0288D1),
        iconBackground = Color(0xFFE1F5FE),
        title = dialogTitle,
        message = dialogMessage,
        primaryButtonText = if (onEnterToken != null) "Enter Reset Token" else "Back to Login",
        onPrimaryClick = {
            if (onEnterToken != null) onEnterToken() else onBackToLogin()
        },
        secondaryButtonText = if (onEnterToken != null) "Back to Login" else null,
        onSecondaryClick = if (onEnterToken != null) onBackToLogin else null,
        onDismissRequest = onDismiss
    )
}
