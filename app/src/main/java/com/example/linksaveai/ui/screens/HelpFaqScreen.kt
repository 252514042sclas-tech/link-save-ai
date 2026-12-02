package com.example.linksaveai.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.FaqDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

data class FaqItem(val question: String, val answer: String)

@Composable
fun HelpFaqScreen(
    faqs: List<FaqDto> = emptyList(),
    onBack: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val displayFaqs = if (faqs.isNotEmpty()) {
        faqs.map { FaqItem(question = it.question, answer = it.answer) }
    } else {
        listOf(
            FaqItem("How does the Autonomous URL Scanner work?", "LinkSafe AI uses the pre-trained Linear SVM (ONNX) model along with domain structure and SSL/TLS checks to inspect URLs in real time before giving you a definitive verdict."),
            FaqItem("What should I do if a link is flagged as Suspicious?", "Do not enter passwords, credit cards, or personal credentials. You can save the link into your vault for forensic evidence or file a threat report."),
            FaqItem("How does Notification Monitoring protect me?", "The service passively scans incoming text messages and app notifications for URLs. If a malicious link is found, a warning banner appears before you open your browser."),
            FaqItem("Is my scanning activity private?", "Yes. LinkSafe AI adheres to zero-knowledge telemetry principles. Your scan history is stored locally in your database session.")
        )
    }

    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Security Help & Threat FAQ",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(displayFaqs.indices.toList()) { index ->
                    val faq = displayFaqs[index]
                    val isExpanded = expandedIndex == index

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedIndex = if (isExpanded) null else index },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = themeColors.card),
                        border = BorderStroke(1.dp, if (isExpanded) themeColors.accentCyan.copy(alpha = 0.5f) else themeColors.border)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HelpOutline,
                                        contentDescription = null,
                                        tint = themeColors.accentCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = faq.question,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = themeColors.textPrimary
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = if (isExpanded) themeColors.accentCyan else themeColors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = themeColors.border)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = faq.answer,
                                        fontSize = 13.sp,
                                        color = themeColors.textSecondary,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
