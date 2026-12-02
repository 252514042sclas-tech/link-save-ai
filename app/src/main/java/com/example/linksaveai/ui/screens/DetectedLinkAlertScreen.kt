package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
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
fun DetectedLinkAlertScreen(
    detectedUrl: String = "http://free-prize-alert.xyz/claim",
    sourceApp: String = "Incoming Notification",
    onCheckLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val themeColors = CyberTheme.colors

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Threat Intercepted",
                onBack = onDismiss
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Glowing Interception Radar Icon
            Surface(
                shape = CircleShape,
                color = themeColors.card,
                border = BorderStroke(2.dp, themeColors.warning),
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Threat Intercepted",
                        tint = themeColors.warning,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            CyberBadge(text = "INTERCEPTED IN REAL-TIME", color = themeColors.warning)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Link Detected from $sourceApp",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = themeColors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "LinkSafe AI proactive shield intercepted an inbound URL. We recommend executing a heuristic scan before browsing.",
                fontSize = 13.sp,
                color = themeColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // URL Card
            CyberCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = themeColors.card
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "TARGET URL",
                        color = themeColors.accentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = detectedUrl,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = themeColors.textPrimary,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            CyberButton(
                text = "Inspect Link Now",
                onClick = { onCheckLink(detectedUrl) },
                icon = Icons.Default.Search,
                modifier = Modifier.fillMaxWidth(),
                useGradient = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            CyberOutlinedButton(
                text = "Dismiss Threat Alert",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
}
