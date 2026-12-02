package com.example.linksaveai.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun ScanningProgressScreen(
    url: String = "https://example.com/secure-login",
    onScanFinished: () -> Unit = {}
) {
    var stepIndex by remember { mutableStateOf(0) }
    val steps = listOf(
        "Parsing URL syntax & extracting lexical features...",
        "Validating compound TLD & shortener status...",
        "Evaluating TLS/SSL encryption & certificate...",
        "Running Linear SVM ONNX phishing inference...",
        "Synthesizing threat verdict & Trust Score..."
    )

    val progressAnim = remember { Animatable(0.1f) }

    LaunchedEffect(Unit) {
        progressAnim.animateTo(0.3f, animationSpec = tween(600))
        delay(600L)
        stepIndex = 1
        progressAnim.animateTo(0.55f, animationSpec = tween(700))
        delay(700L)
        stepIndex = 2
        progressAnim.animateTo(0.75f, animationSpec = tween(600))
        delay(600L)
        stepIndex = 3
        progressAnim.animateTo(0.9f, animationSpec = tween(600))
        delay(600L)
        stepIndex = 4
        progressAnim.animateTo(1.0f, animationSpec = tween(400))
        delay(500L)
        onScanFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scanPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Radar Hero Pulse
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.08f else 0.12f),
                    border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(130.dp)
                        .scale(pulseScale)
                ) {}

                Surface(
                    shape = CircleShape,
                    color = themeColors.card,
                    border = BorderStroke(2.dp, themeColors.accentCyan),
                    modifier = Modifier.size(96.dp),
                    shadowElevation = if (!themeColors.isDark) 8.dp else 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { progressAnim.value },
                            modifier = Modifier.size(80.dp),
                            color = themeColors.accentCyan,
                            strokeWidth = 4.dp,
                            trackColor = themeColors.surface
                        )
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Radar",
                            tint = themeColors.accentCyan,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "INSPECTING URL...",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // URL badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = themeColors.surface,
                border = BorderStroke(1.dp, themeColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = url,
                    fontSize = 12.sp,
                    color = themeColors.accentCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Progress Bar & Percentage
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Defense Pipeline",
                        fontSize = 12.sp,
                        color = themeColors.textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${(progressAnim.value * 100).toInt()}%",
                        fontSize = 12.sp,
                        color = themeColors.accentCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressAnim.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = themeColors.accentCyan,
                    trackColor = themeColors.surface
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Inspection Step Card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = themeColors.card),
                border = BorderStroke(1.dp, themeColors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    steps.forEachIndexed { index, text ->
                        val isDone = index < stepIndex
                        val isCurrent = index == stepIndex
                        val iconTint = when {
                            isDone -> themeColors.success
                            isCurrent -> themeColors.accentCyan
                            else -> themeColors.textMuted
                        }
                        val textColor = when {
                            isDone -> themeColors.textPrimary
                            isCurrent -> themeColors.textPrimary
                            else -> themeColors.textMuted
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isDone -> Icons.Default.CheckCircle
                                    isCurrent -> Icons.Default.HourglassTop
                                    else -> Icons.Default.Shield
                                },
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = text,
                                fontSize = 12.sp,
                                color = textColor,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
