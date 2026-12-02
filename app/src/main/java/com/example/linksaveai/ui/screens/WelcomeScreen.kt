package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.theme.*

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit = {},
    onLogin: () -> Unit = {}
) {
    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top ambient badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(themeColors.surface, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = themeColors.success,
                    modifier = Modifier.size(8.dp)
                ) {}
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AI Threat Intelligence 2026",
                    color = themeColors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Center Content: Hero Shield & Highlights
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Shield Hero Badge
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.08f else 0.12f),
                        border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.25f)),
                        modifier = Modifier.size(118.dp)
                    ) {}

                    Surface(
                        shape = CircleShape,
                        color = themeColors.card,
                        border = BorderStroke(2.dp, themeColors.accentCyan),
                        modifier = Modifier.size(88.dp),
                        shadowElevation = if (!themeColors.isDark) 8.dp else 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "Shield",
                                tint = themeColors.accentCyan,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "LinkSafe AI",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Next-Generation Phishing Defense & Autonomous URL Inspection",
                    fontSize = 14.sp,
                    color = themeColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Feature Highlights Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = themeColors.card),
                    border = BorderStroke(1.dp, themeColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (!themeColors.isDark) 3.dp else 0.dp, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        FeatureHighlightRow(
                            icon = Icons.Default.Bolt,
                            title = "Real-Time Zero-Day Detection",
                            subtitle = "Linear SVM ONNX analyzes URLs in milliseconds"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = themeColors.borderSubtle
                        )
                        FeatureHighlightRow(
                            icon = Icons.Default.Shield,
                            title = "Linear SVM (ONNX) AI Detection",
                            subtitle = "Pre-trained pirocheto/phishing-url-detection model"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = themeColors.borderSubtle
                        )
                        FeatureHighlightRow(
                            icon = Icons.Default.Lock,
                            title = "TLS Certificate & Domain Armor",
                            subtitle = "Validates compound TLDs and shorteners"
                        )
                    }
                }
            }

            // Bottom Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CyberButton(
                    text = "Get Started",
                    onClick = onGetStarted,
                    useGradient = true
                )

                CyberOutlinedButton(
                    text = "Sign In",
                    onClick = onLogin
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val themeColors = CyberTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.12f else 0.10f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = themeColors.accentCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = themeColors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = themeColors.textSecondary,
                lineHeight = 16.sp
            )
        }
    }
}
