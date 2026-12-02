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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.components.ForgotPasswordSuccessDialog
import com.example.linksaveai.ui.theme.*

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit = {},
    onSubmitReset: (String, (String) -> Unit, (String) -> Unit) -> Unit = { _, _, _ -> },
    isLoading: Boolean = false
) {
    val themeColors = CyberTheme.colors
    var email by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successEmail by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val isEmailValid = email.isNotBlank() && android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Forgot Password",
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
                Spacer(modifier = Modifier.height(16.dp))

                // Security Lock Icon Badge
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(themeColors.card)
                    .border(2.dp, themeColors.accentCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = null,
                    tint = themeColors.accentCyan,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Forgot Password?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Enter your registered email address below. LinkSafe AI will send secure password reset instructions to your inbox.",
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Error Banner
            if (!localError.isNullOrBlank()) {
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
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Email Input Field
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
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            CyberButton(
                text = "Send Reset Link",
                onClick = {
                    focusManager.clearFocus()
                    if (!isEmailValid) {
                        localError = "Please enter a valid email address."
                        return@CyberButton
                    }
                    val targetEmail = email.trim()
                    isSubmitting = true
                    localError = null
                    onSubmitReset(
                        targetEmail,
                        {
                            isSubmitting = false
                            successEmail = targetEmail
                            showSuccessDialog = true
                        },
                        { err ->
                            isSubmitting = false
                            localError = err
                        }
                    )
                },
                isLoading = isLoading || isSubmitting,
                enabled = isEmailValid && !isLoading && !isSubmitting,
                useGradient = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            CyberOutlinedButton(
                text = "Return to Login",
                onClick = onBack
            )
        }

        // Success Dialog
        if (showSuccessDialog) {
            ForgotPasswordSuccessDialog(
                email = successEmail,
                onBackToLogin = {
                    showSuccessDialog = false
                    onBack()
                },
                onDismiss = {
                    showSuccessDialog = false
                    onBack()
                }
            )
        }
    }
}
}
