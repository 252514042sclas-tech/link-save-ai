package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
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
import com.example.linksaveai.ui.components.LoginFailureDialog
import com.example.linksaveai.ui.components.LoginSuccessDialog
import com.example.linksaveai.ui.theme.*

@Composable
fun LoginScreen(
    initialEmail: String = "",
    initialRememberMe: Boolean = true,
    onLoginClick: (String, String, Boolean, (String) -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    onNavigateToSignUp: () -> Unit = {},
    onNavigateToForgotPassword: () -> Unit = {},
    onNavigateToHome: () -> Unit = {}
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(initialRememberMe) }

    var inlineEmailError by remember { mutableStateOf<String?>(null) }
    var inlinePasswordError by remember { mutableStateOf<String?>(null) }

    var showSuccessDialog by remember { mutableStateOf(false) }
    var loggedInUserName by remember { mutableStateOf<String?>(null) }
    var showFailureDialog by remember { mutableStateOf(false) }
    var failureDialogMessage by remember { mutableStateOf("Incorrect email or password. Please try again.") }

    val focusManager = LocalFocusManager.current
    val themeColors = CyberTheme.colors

    // Clear any stale ViewModel error when entering LoginScreen cleanly
    LaunchedEffect(Unit) {
        onClearError()
    }

    // Apply pre-filled remembered email once loaded asynchronously if field is still empty
    LaunchedEffect(initialEmail) {
        if (initialEmail.isNotBlank() && email.isBlank()) {
            email = initialEmail
        }
    }

    val submitLogin = {
        if (!isLoading) {
            focusManager.clearFocus()
            val cleanEmail = email.trim()
            email = cleanEmail

            var hasValidationError = false
            if (cleanEmail.isEmpty()) {
                inlineEmailError = "Please enter your email address."
                hasValidationError = true
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                inlineEmailError = "Please enter a valid email address."
                hasValidationError = true
            } else {
                inlineEmailError = null
            }

            if (password.isEmpty()) {
                inlinePasswordError = "Please enter your password."
                hasValidationError = true
            } else {
                inlinePasswordError = null
            }

            if (!hasValidationError) {
                onClearError()
                onLoginClick(
                    cleanEmail,
                    password,
                    rememberMe,
                    { userName ->
                        loggedInUserName = userName
                        showSuccessDialog = true
                    },
                    { err ->
                        failureDialogMessage = err.ifBlank { "Incorrect email or password. Please try again." }
                        showFailureDialog = true
                    }
                )
            }
        }
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Brand Shield Icon Badge
            Surface(
                shape = CircleShape,
                color = themeColors.card,
                border = BorderStroke(2.dp, themeColors.accentCyan),
                modifier = Modifier.size(80.dp),
                shadowElevation = if (!themeColors.isDark) 8.dp else 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "LinkSafe AI Logo",
                        tint = themeColors.accentCyan,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Sign in to keep your links and browsing secure with LinkSafe AI threat protection",
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Inline error alert if passed externally while failure dialog isn't active
            if (!errorMessage.isNullOrBlank() && !showFailureDialog) {
                Surface(
                    color = themeColors.dangerContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, themeColors.danger),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = if (themeColors.isDark) TextPrimaryDark else themeColors.danger,
                        modifier = Modifier.padding(14.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Email Address Input Field
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    inlineEmailError = null
                    if (!errorMessage.isNullOrBlank()) {
                        onClearError()
                    }
                },
                enabled = !isLoading,
                isError = inlineEmailError != null,
                supportingText = inlineEmailError?.let { msg ->
                    { Text(text = msg, color = themeColors.danger, fontSize = 12.sp) }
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
                    errorBorderColor = themeColors.danger,
                    focusedTextColor = themeColors.textPrimary,
                    unfocusedTextColor = themeColors.textPrimary,
                    focusedContainerColor = themeColors.inputContainer,
                    unfocusedContainerColor = themeColors.inputContainer,
                    errorContainerColor = themeColors.inputContainer
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Password Field with Show/Hide Eye Toggle
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    inlinePasswordError = null
                    if (!errorMessage.isNullOrBlank()) {
                        onClearError()
                    }
                },
                enabled = !isLoading,
                isError = inlinePasswordError != null,
                supportingText = inlinePasswordError?.let { msg ->
                    { Text(text = msg, color = themeColors.danger, fontSize = 12.sp) }
                },
                label = { Text("Password", color = themeColors.textSecondary) },
                placeholder = { Text("Enter your password", color = themeColors.textMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = themeColors.accentCyan
                    )
                },
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        enabled = !isLoading
                    ) {
                        Icon(
                            imageVector = image,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = themeColors.textSecondary
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = themeColors.accentCyan,
                    unfocusedBorderColor = themeColors.border,
                    errorBorderColor = themeColors.danger,
                    focusedTextColor = themeColors.textPrimary,
                    unfocusedTextColor = themeColors.textPrimary,
                    focusedContainerColor = themeColors.inputContainer,
                    unfocusedContainerColor = themeColors.inputContainer,
                    errorContainerColor = themeColors.inputContainer
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitLogin() }
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Remember Me (full row clickable) and Forgot Password
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            enabled = !isLoading,
                            role = Role.Checkbox
                        ) { rememberMe = !rememberMe }
                        .padding(end = 8.dp)
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = null,
                        enabled = !isLoading,
                        colors = CheckboxDefaults.colors(
                            checkedColor = themeColors.accentCyan,
                            checkmarkColor = if (themeColors.isDark) CyberDark else Color.White,
                            uncheckedColor = themeColors.border
                        )
                    )
                    Text(
                        text = "Remember me",
                        style = MaterialTheme.typography.bodyMedium,
                        color = themeColors.textSecondary
                    )
                }

                TextButton(
                    onClick = onNavigateToForgotPassword,
                    enabled = !isLoading,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Forgot password?",
                        color = themeColors.accentCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sign In Button
            CyberButton(
                text = "Sign In",
                onClick = { submitLogin() },
                isLoading = isLoading,
                useGradient = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Navigation to Sign Up
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Don't have an account?",
                    color = themeColors.textSecondary,
                    fontSize = 14.sp
                )
                TextButton(
                    onClick = onNavigateToSignUp,
                    enabled = !isLoading
                ) {
                    Text(
                        text = "Create Account",
                        color = themeColors.accentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    if (showSuccessDialog) {
        LoginSuccessDialog(
            userName = loggedInUserName,
            onContinue = {
                showSuccessDialog = false
                onNavigateToHome()
            }
        )
    }

    if (showFailureDialog) {
        LoginFailureDialog(
            message = failureDialogMessage,
            onTryAgain = {
                showFailureDialog = false
                onClearError()
            },
            onDismiss = {
                showFailureDialog = false
                onClearError()
            }
        )
    }
}
