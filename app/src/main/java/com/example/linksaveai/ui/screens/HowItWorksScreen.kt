package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.theme.*

@Composable
fun HowItWorksScreen(onNext: () -> Unit = {}) {
    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "How LinkSafe AI Works",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Three automated layers of deep threat defense guarding your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = themeColors.textSecondary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                CyberStepCard(
                    stepNumber = "01",
                    title = "Intercept & Ingest",
                    description = "Paste any suspicious URL, or allow background notification monitoring to scan incoming links automatically.",
                    icon = Icons.Default.Radar
                )

                Spacer(modifier = Modifier.height(14.dp))

                CyberStepCard(
                    stepNumber = "02",
                    title = "Deep AI Feature Extraction",
                    description = "Our AI pipeline tokenizes character n-grams and executes the pre-trained Linear SVM ONNX model in milliseconds.",
                    icon = Icons.Default.Hub
                )

                Spacer(modifier = Modifier.height(14.dp))

                CyberStepCard(
                    stepNumber = "03",
                    title = "Instant Verdict & Shield",
                    description = "Receive immediate Safe, Suspicious, or Unable to Verify verdict with confidence scores and actionable recommendations.",
                    icon = Icons.Default.Shield
                )
            }

            CyberButton(
                text = "Continue to Sign In",
                onClick = onNext,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                useGradient = true
            )
        }
    }
}

@Composable
private fun CyberStepCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector
) {
    val themeColors = CyberTheme.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = themeColors.accentCyan.copy(alpha = if (themeColors.isDark) 0.12f else 0.10f),
                border = BorderStroke(1.5.dp, themeColors.accentCyan),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = themeColors.accentCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = stepNumber,
                        color = themeColors.accentCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
