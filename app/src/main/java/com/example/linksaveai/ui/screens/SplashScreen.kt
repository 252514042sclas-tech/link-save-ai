package com.example.linksaveai.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
fun SplashScreen(
    isReady: Boolean = true,
    onNavigateToWelcome: () -> Unit = {}
) {
    val currentIsReady by rememberUpdatedState(isReady)
    val currentOnNavigate by rememberUpdatedState(onNavigateToWelcome)

    LaunchedEffect(Unit) {
        delay(900L)
        if (!currentIsReady) {
            snapshotFlow { currentIsReady }.first { it }
        }
        currentOnNavigate()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Glowing Cyber Shield Core
            Box(contentAlignment = Alignment.Center) {
                // Outer glow ring
                Surface(
                    shape = CircleShape,
                    color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.09f else 0.14f),
                    border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(136.dp)
                        .scale(pulseScale)
                ) {}

                // Inner shield container
                Surface(
                    shape = CircleShape,
                    color = themeColors.card,
                    border = BorderStroke(2.dp, themeColors.accentCyan),
                    modifier = Modifier.size(98.dp),
                    shadowElevation = if (!themeColors.isDark) 10.dp else 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "LinkSafe Shield",
                            tint = themeColors.accentCyan,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "LINKSAFE AI",
                color = themeColors.textPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.12f else 0.10f),
                border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "AI-BASED PHISHING DETECTION",
                    color = themeColors.accentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(56.dp))

            CircularProgressIndicator(
                color = themeColors.accentCyan,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "INITIALIZING DEFENSE ENGINE...",
                color = themeColors.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )
        }
    }
}
