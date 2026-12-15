package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.components.LinkSafeAuthDialog
import com.example.linksaveai.ui.components.PasswordRequirementsList
import com.example.linksaveai.ui.components.PasswordStrengthBar
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.PasswordSecurityUtils

@Composable
fun ResetPasswordScreen(
    email: String = "",
    resetGrant: String = "",
    isLoading: Boolean = false,
    onBack: () -> Unit = {},
    onSubmitNewPassword: (String, String, String, (String) -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onResetComplete: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successMessage by remember {
        mutableStateOf("Your password has been updated. You can now sign in with your new credentials.")
    }

    val focusManager = LocalFocusManager.current
    val requirements = remember(newPassword) { PasswordSecurityUtils.getRequirements(newPassword) }
    val strength = remember(newPassword) { PasswordSecurityUtils.calculateStrength(newPassword) }
    val isStrong = remember(newPassword) { PasswordSecurityUtils.isStrong(newPassword) }
    val hasValidGrant = email.isNotBlank() && resetGrant.isNotBlank()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Reset Password",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(themeColors.card)
                        .border(2.dp, themeColors.accentCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LockReset,
                        contentDescription = null,
                        tint = themeColors.accentCyan,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Set New Password",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = themeColors.successContainer,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, themeColors.success.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = themeColors.success,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (email.isNotBlank()) "Gmail OTP Verified • $email" else "Gmail OTP Verified",
                            color = themeColors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (!hasValidGrant) {
                    Surface(
                        color = themeColors.dangerContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, themeColors.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "OTP verification session missing or expired. Please request a new 6-digit OTP.",
                            color = themeColors.textPrimary,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                } else if (!localError.isNullOrBlank()) {
                    Surface(
                        color = themeColors.dangerContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, themeColors.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = localError!!,
                            color = themeColors.textPrimary,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        localError = null
                    },
                    label = { Text("New Password", color = themeColors.textSecondary) },
                    placeholder = { Text("Create strong password", color = themeColors.textMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = themeColors.accentCyan
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = themeColors.textSecondary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    enabled = hasValidGrant,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = themeColors.accentCyan,
                        unfocusedBorderColor = themeColors.border,
                        focusedTextColor = themeColors.textPrimary,
                        unfocusedTextColor = themeColors.textPrimary,
                        focusedContainerColor = themeColors.inputContainer,
                        unfocusedContainerColor = themeColors.inputContainer
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                if (newPassword.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    PasswordStrengthBar(strength = strength)
                    Spacer(modifier = Modifier.height(10.dp))
                    PasswordRequirementsList(requirements = requirements)
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        localError = null
                    },
                    label = { Text("Confirm New Password", color = themeColors.textSecondary) },
                    placeholder = { Text("Re-enter new password", color = themeColors.textMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = themeColors.accentCyan
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(
                                imageVector = if (confirmVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (confirmVisible) "Hide password" else "Show password",
                                tint = themeColors.textSecondary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    enabled = hasValidGrant,
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = themeColors.accentCyan,
                        unfocusedBorderColor = themeColors.border,
                        focusedTextColor = themeColors.textPrimary,
                        unfocusedTextColor = themeColors.textPrimary,
                        focusedContainerColor = themeColors.inputContainer,
                        unfocusedContainerColor = themeColors.inputContainer
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    )
                )

                Spacer(modifier = Modifier.height(22.dp))

                CyberButton(
                    text = "Update Password",
                    onClick = {
                        focusManager.clearFocus()
                        if (!hasValidGrant) {
                            localError = "OTP verification session missing. Please request a new OTP."
                            return@CyberButton
                        }
                        if (!isStrong) {
                            localError = PasswordSecurityUtils.getMissingRequirementMessages(newPassword).firstOrNull()
                                ?: "Please choose a stronger password."
                            return@CyberButton
                        }
                        if (newPassword != confirmPassword) {
                            localError = "Passwords do not match."
                            return@CyberButton
                        }
                        isSubmitting = true
                        localError = null
                        onSubmitNewPassword(
                            email,
                            resetGrant,
                            newPassword,
                            { msg ->
                                isSubmitting = false
                                successMessage = msg
                                showSuccessDialog = true
                            },
                            { err ->
                                isSubmitting = false
                                localError = err
                            }
                        )
                    },
                    isLoading = isLoading || isSubmitting,
                    enabled = hasValidGrant && isStrong && confirmPassword.isNotBlank() && !isLoading && !isSubmitting,
                    useGradient = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                CyberOutlinedButton(
                    text = "Back",
                    onClick = onBack
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        if (showSuccessDialog) {
            LinkSafeAuthDialog(
                icon = Icons.Default.CheckCircle,
                iconTint = Color(0xFF2E7D32),
                iconBackground = Color(0xFFE8F5E9),
                title = "Password Updated",
                message = successMessage,
                primaryButtonText = "Sign In",
                onPrimaryClick = {
                    showSuccessDialog = false
                    onResetComplete()
                }
            )
        }
    }
}
