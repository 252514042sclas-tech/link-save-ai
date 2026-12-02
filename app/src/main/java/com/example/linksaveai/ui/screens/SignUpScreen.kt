package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.linksaveai.ui.components.PasswordRequirementsList
import com.example.linksaveai.ui.components.PasswordStrengthBar
import com.example.linksaveai.ui.components.SignUpSuccessDialog
import com.example.linksaveai.ui.theme.*
import com.example.linksaveai.util.PasswordSecurityUtils

@Composable
fun SignUpScreen(
    onSignUpClick: (String, String, String, () -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onNavigateToLogin: () -> Unit = {},
    onNavigateToHome: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(true) }

    var localError by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var registeredName by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current

    val requirements = remember(password) { PasswordSecurityUtils.getRequirements(password) }
    val strength = remember(password) { PasswordSecurityUtils.calculateStrength(password) }
    val isStrong = remember(password) { PasswordSecurityUtils.isStrong(password) }
    val hasStartedPassword = password.isNotEmpty()

    val passwordsMatch = confirmPassword.isNotEmpty() && password == confirmPassword
    val isPasswordRequirementError = (localError?.contains("strong password", ignoreCase = true) == true) ||
            (localError?.contains("at least", ignoreCase = true) == true) ||
            (errorMessage?.contains("strong password", ignoreCase = true) == true) ||
            (errorMessage?.contains("at least", ignoreCase = true) == true)

    val activeTopBannerError = when {
        isPasswordRequirementError -> null
        !errorMessage.isNullOrBlank() -> errorMessage
        else -> localError
    }

    val activePasswordInlineError = when {
        localError?.contains("strong password", ignoreCase = true) == true ||
        localError?.contains("at least", ignoreCase = true) == true -> localError
        errorMessage?.contains("strong password", ignoreCase = true) == true ||
        errorMessage?.contains("at least", ignoreCase = true) == true -> errorMessage
        else -> null
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // Shield Icon Badge
            Surface(
                shape = CircleShape,
                color = themeColors.card,
                border = BorderStroke(2.dp, themeColors.accentCyan),
                modifier = Modifier.size(72.dp),
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Shield Icon",
                        tint = themeColors.accentCyan,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Create Account",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Join LinkSafe AI to protect yourself against malicious links and phishing attacks",
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Error banner for non-password or external API errors
            if (!activeTopBannerError.isNullOrBlank()) {
                Surface(
                    color = themeColors.dangerContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, themeColors.danger),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeTopBannerError,
                        color = themeColors.textPrimary,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 1. Full Name Field
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    localError = null
                },
                label = { Text("Full Name", color = themeColors.textSecondary) },
                placeholder = { Text("Alex Johnson", color = themeColors.textMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = themeColors.accentCyan
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = themeColors.accentCyan,
                    unfocusedBorderColor = themeColors.border,
                    focusedTextColor = themeColors.textPrimary,
                    unfocusedTextColor = themeColors.textPrimary,
                    focusedContainerColor = themeColors.inputContainer,
                    unfocusedContainerColor = themeColors.inputContainer
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Email Address Field
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    localError = null
                },
                label = { Text("Email Address", color = themeColors.textSecondary) },
                placeholder = { Text("name@example.com", color = themeColors.textMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = themeColors.accentCyan
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = themeColors.accentCyan,
                    unfocusedBorderColor = themeColors.border,
                    focusedTextColor = themeColors.textPrimary,
                    unfocusedTextColor = themeColors.textPrimary,
                    focusedContainerColor = themeColors.inputContainer,
                    unfocusedContainerColor = themeColors.inputContainer
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Password Field with Visibility Toggle
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    localError = null
                },
                label = { Text("Password", color = themeColors.textSecondary) },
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

            // Dynamic Password Strength & Requirements UI
            if (hasStartedPassword) {
                Spacer(modifier = Modifier.height(10.dp))
                PasswordStrengthBar(strength = strength)
                Spacer(modifier = Modifier.height(10.dp))
                PasswordRequirementsList(requirements = requirements)

                if (!isStrong && activePasswordInlineError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = themeColors.dangerContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, themeColors.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = themeColors.danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = activePasswordInlineError,
                                color = themeColors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Confirm Password Field
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    localError = null
                },
                label = { Text("Confirm Password", color = themeColors.textSecondary) },
                placeholder = { Text("Re-enter password", color = themeColors.textMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = themeColors.accentCyan
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (confirmPassword.isNotEmpty()) {
                            Icon(
                                imageVector = if (passwordsMatch) Icons.Default.Check else Icons.Default.Close,
                                contentDescription = if (passwordsMatch) "Passwords match" else "Passwords do not match",
                                tint = if (passwordsMatch) themeColors.success else themeColors.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",
                                tint = themeColors.textSecondary
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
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

            if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Passwords do not match",
                    color = themeColors.danger,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.Start).padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Terms and Privacy Checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = { termsAccepted = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = themeColors.accentCyan,
                        checkmarkColor = if (themeColors.isDark) CyberDark else Color.White,
                        uncheckedColor = themeColors.border
                    )
                )
                Text(
                    text = "I agree to LinkSafe AI Security Terms & Privacy Policy",
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.textSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Create Account Button
            CyberButton(
                text = "Create Account",
                onClick = {
                    focusManager.clearFocus()
                    if (fullName.isBlank()) {
                        localError = "Please enter your full name."
                        return@CyberButton
                    }
                    if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                        localError = "Please enter a valid email address."
                        return@CyberButton
                    }
                    if (!isStrong) {
                        val missing = PasswordSecurityUtils.getMissingRequirementMessages(password)
                        localError = "Please enter a strong password. ${missing.joinToString("; ")}"
                        return@CyberButton
                    }
                    if (password != confirmPassword) {
                        localError = "Passwords do not match."
                        return@CyberButton
                    }
                    if (!termsAccepted) {
                        localError = "Please accept the Terms & Privacy Policy to continue."
                        return@CyberButton
                    }

                    localError = null
                    val nameToRegister = fullName.trim()
                    onSignUpClick(
                        nameToRegister,
                        email.trim(),
                        password,
                        {
                            registeredName = nameToRegister
                            showSuccessDialog = true
                        },
                        { err ->
                            localError = err
                        }
                    )
                },
                isLoading = isLoading,
                enabled = !isLoading && fullName.isNotBlank() && email.isNotBlank() && password.isNotBlank() && confirmPassword.isNotBlank() && termsAccepted,
                useGradient = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Back to Login Link
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Already have an account? ",
                    color = themeColors.textSecondary,
                    fontSize = 14.sp
                )
                TextButton(
                    onClick = onNavigateToLogin,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Log In",
                        color = themeColors.accentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Account Created Success Popup
        if (showSuccessDialog) {
            SignUpSuccessDialog(
                userName = registeredName.ifEmpty { "User" },
                onGetStarted = {
                    showSuccessDialog = false
                    onNavigateToHome()
                }
            )
        }
    }
}
