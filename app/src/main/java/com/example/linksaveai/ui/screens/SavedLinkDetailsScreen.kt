package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun SavedLinkDetailsScreen(
    linkItem: LinkItem,
    onBack: () -> Unit,
    onScanAgain: (String) -> Unit,
    onRemoveBookmark: (LinkItem) -> Unit
) {
    val themeColors = CyberTheme.colors
    val scrollState = rememberScrollState()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Saved Link Details",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Hero Saved Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "VAULT ENTRY",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = themeColors.accentCyan,
                                        letterSpacing = 1.sp
                                    )
                                }
                                CyberBadge(status = linkItem.status)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = linkItem.domain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = themeColors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = linkItem.url,
                                fontSize = 13.sp,
                                color = themeColors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Vault Metadata
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, themeColors.border)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Vault Record Info",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = themeColors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Saved Date", fontSize = 13.sp, color = themeColors.textSecondary)
                                Text(text = linkItem.timestamp, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = themeColors.textPrimary)
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = themeColors.border)

                            Text(
                                text = "Saved Reason / Threat Notes",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = linkItem.details.ifBlank { "No additional notes saved with this link." },
                                fontSize = 12.sp,
                                color = themeColors.textSecondary,
                                lineHeight = 17.sp
                            )
                        }
                    }

                }

                Spacer(modifier = Modifier.height(28.dp))

                // Actions
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberButton(
                        text = "Scan Link Again",
                        onClick = { onScanAgain(linkItem.url) },
                        icon = Icons.Default.Refresh,
                        useGradient = true
                    )

                    CyberOutlinedButton(
                        text = "Remove from Vault",
                        onClick = {
                            onRemoveBookmark(linkItem)
                            onBack()
                        },
                        icon = Icons.Default.Delete,
                        color = themeColors.danger
                    )
                }
            }
        }
    }
}
