package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.ForgotPasswordDto
import com.example.linksaveai.data.VerifyOtpDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.CyberTheme
import kotlinx.coroutines.delay

@Composable
fun OTPVerificationScreen(
    email: String,
    initialCooldownSeconds: Int = 60,
    infoMessage: String? = null,
    isLoading: Boolean = false,
    onBack: () -> Unit = {},
    onVerifyOtp: (String, String, (VerifyOtpDto) -> Unit, (String) -> Unit) -> Unit = { _, _, _, _ -> },
    onResendOtp: (String, (ForgotPasswordDto) -> Unit, (String) -> Unit) -> Unit = { _, _, _ -> },
    onOtpVerified: (String, String) -> Unit = { _, _ -> }
) {
    val themeColors = CyberTheme.colors
    val focusManager = LocalFocusManager.current
    val focusRequesters = remember { List(6) { FocusRequester() } }
    val digits = remember { mutableStateListOf("", "", "", "", "", "") }
    var focusedIndex by remember { mutableIntStateOf(0) }

    var isVerifying by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf(infoMessage) }
    var cooldownSeconds by remember { mutableIntStateOf(initialCooldownSeconds.coerceIn(0, 120)) }

    LaunchedEffect(Unit) {
        runCatching { focusRequesters[0].requestFocus() }
    }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds--
        }
    }

    val enteredOtp = digits.joinToString("")
    val isOtpComplete = enteredOtp.length == 6 && enteredOtp.all { it.isDigit() }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Verify OTP",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(themeColors.card)
                        .border(2.dp, themeColors.accentCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MarkEmailRead,
                        contentDescription = null,
                        tint = themeColors.accentCyan,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Enter 6-Digit Code",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter the 6-digit verification code sent to $email. The OTP expires in 10 minutes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = themeColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                if (!statusNotice.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = themeColors.accentCyan.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusNotice!!,
                            color = themeColors.textPrimary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = themeColors.dangerContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, themeColors.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = themeColors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // 6 individual Instagram-style OTP boxes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (index in 0 until 6) {
                        val digit = digits[index]
                        val isFocused = focusedIndex == index
                        val boxBorderColor = when {
                            !errorMessage.isNullOrBlank() -> themeColors.danger
                            isFocused || digit.isNotEmpty() -> themeColors.accentCyan
                            else -> themeColors.border
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(themeColors.inputContainer)
                                .border(
                                    width = if (isFocused) 2.dp else 1.2.dp,
                                    color = boxBorderColor,
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = digit,
                                onValueChange = { rawValue ->
                                    errorMessage = null
                                    val cleanDigits = rawValue.filter { it.isDigit() }
                                    when {
                                        cleanDigits.length >= 6 -> {
                                            val firstSix = cleanDigits.take(6)
                                            for (i in 0 until 6) {
                                                digits[i] = firstSix[i].toString()
                                            }
                                            focusManager.clearFocus()
                                        }
                                        digits[index].isNotEmpty() && cleanDigits.length == 2 -> {
                                            val typedChar = cleanDigits.removePrefix(digits[index]).ifEmpty {
                                                cleanDigits.last().toString()
                                            }
                                            digits[index] = typedChar.takeLast(1)
                                            if (index < 5) {
                                                runCatching { focusRequesters[index + 1].requestFocus() }
                                            } else {
                                                focusManager.clearFocus()
                                            }
                                        }
                                        cleanDigits.length > 1 -> {
                                            var cursor = index
                                            for (ch in cleanDigits) {
                                                if (cursor < 6) {
                                                    digits[cursor] = ch.toString()
                                                    cursor++
                                                }
                                            }
                                            val nextIdx = cursor.coerceAtMost(5)
                                            runCatching { focusRequesters[nextIdx].requestFocus() }
                                        }
                                        cleanDigits.length == 1 -> {
                                            digits[index] = cleanDigits
                                            if (index < 5) {
                                                runCatching { focusRequesters[index + 1].requestFocus() }
                                            } else {
                                                focusManager.clearFocus()
                                            }
                                        }
                                        else -> {
                                            digits[index] = ""
                                        }
                                    }
                                },
                                singleLine = true,
                                cursorBrush = SolidColor(themeColors.accentCyan),
                                textStyle = TextStyle(
                                    color = themeColors.textPrimary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = if (index == 5) ImeAction.Done else ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequesters[index])
                                    .onFocusChanged { state ->
                                        if (state.isFocused) focusedIndex = index
                                    }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown &&
                                            keyEvent.key == Key.Backspace &&
                                            digits[index].isEmpty() &&
                                            index > 0
                                        ) {
                                            digits[index - 1] = ""
                                            runCatching { focusRequesters[index - 1].requestFocus() }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                CyberButton(
                    text = "Verify OTP",
                    onClick = {
                        focusManager.clearFocus()
                        if (!isOtpComplete) {
                            errorMessage = "Please enter all 6 digits of your OTP."
                            return@CyberButton
                        }
                        isVerifying = true
                        errorMessage = null
                        onVerifyOtp(
                            email,
                            enteredOtp,
                            { dto ->
                                isVerifying = false
                                onOtpVerified(email, dto.resetGrant)
                            },
                            { err ->
                                isVerifying = false
                                errorMessage = err
                            }
                        )
                    },
                    isLoading = isLoading || isVerifying,
                    enabled = isOtpComplete && !isLoading && !isVerifying && !isResending,
                    useGradient = true
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 60-second Resend Cooldown & Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (cooldownSeconds > 0) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = themeColors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Resend OTP in ${cooldownSeconds}s",
                            color = themeColors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        TextButton(
                            enabled = !isResending && !isVerifying,
                            onClick = {
                                isResending = true
                                errorMessage = null
                                onResendOtp(
                                    email,
                                    { dto ->
                                        isResending = false
                                        for (i in 0 until 6) digits[i] = ""
                                        cooldownSeconds = dto.resendCooldownSeconds.coerceAtLeast(60)
                                        statusNotice = "A new 6-digit OTP was sent to $email. Previous codes are now invalid."
                                        runCatching { focusRequesters[0].requestFocus() }
                                    },
                                    { err ->
                                        isResending = false
                                        errorMessage = err
                                    }
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isResending) "Sending OTP..." else "Resend OTP",
                                color = themeColors.accentCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(onClick = onBack) {
                    Text(
                        text = "Change Email Address",
                        color = themeColors.textMuted,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
