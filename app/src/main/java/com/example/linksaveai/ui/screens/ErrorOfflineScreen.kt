package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberCard
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun ErrorOfflineScreen(
    errorMessage: String = "LinkSafe threat intelligence gateway is temporarily unreachable. Please check your network connection.",
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Connectivity Status",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = themeColors.card,
                    border = BorderStroke(2.dp, themeColors.danger),
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = "Offline",
                            modifier = Modifier.size(46.dp),
                            tint = themeColors.danger
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                CyberBadge(text = "NETWORK UNREACHABLE", color = themeColors.danger)

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Connection Offline",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = themeColors.textPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = errorMessage,
                    fontSize = 13.sp,
                    color = themeColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                CyberCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = themeColors.card
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DIAGNOSTIC HINTS",
                            color = themeColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "• Verify your device has an active Wi-Fi or cellular data link.",
                            fontSize = 12.sp,
                            color = themeColors.textSecondary
                        )
                        Text(
                            text = "• Verify XAMPP Apache is online if testing in a local environment.",
                            fontSize = 12.sp,
                            color = themeColors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                CyberButton(
                    text = "Retry Gateway Connection",
                    onClick = onRetry,
                    icon = Icons.Default.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                    useGradient = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                CyberOutlinedButton(
                    text = "Return to Dashboard",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
