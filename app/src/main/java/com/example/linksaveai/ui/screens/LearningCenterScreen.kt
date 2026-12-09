package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LearningArticleDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberBadge
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberCard
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

data class LearningArticle(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val content: String,
    val readTime: String = "3 min read"
)

@Composable
fun LearningCenterScreen(
    articles: List<LearningArticleDto> = emptyList(),
    categories: List<String> = emptyList(),
    onCategoryFilter: (String?) -> Unit = {},
    onBack: () -> Unit
) {
    val themeColors = CyberTheme.colors

    val displayArticles = if (articles.isNotEmpty()) {
        articles.map { dto ->
            LearningArticle(
                id = dto.id.toString(),
                title = dto.title,
                category = dto.category,
                summary = dto.summary,
                content = dto.content,
                readTime = "4 min read"
            )
        }
    } else {
        listOf(
            LearningArticle("1", "Understanding Deep Phishing Tactics", "Basics", "How sophisticated adversaries engineer counterfeit domains to impersonate enterprise platforms.", "Phishing attacks use deceptive websites, forged communications, and social engineering to harvest credentials. Always inspect root domain levels and certificate transparency logs.", "3 min read"),
            LearningArticle("2", "Why TLS & Certificate Chains Matter", "Security", "The mechanics of modern web encryption and how attackers exploit self-signed certificates.", "Transport Layer Security (TLS) safeguards in-transit payloads from sniffing. Malicious portals may deploy valid certificates on deceptive domain variants.", "4 min read"),
            LearningArticle("3", "Deconstructing Homoglyphs & Lookalikes", "Advanced", "Spotting visually similar unicode characters used in typosquatting exploits.", "Homoglyph attacks exploit lookalike characters from international alphabets (e.g. Cyrillic 'а' vs Latin 'a'). Heuristic analysis flags these discrepancies immediately.", "5 min read"),
            LearningArticle("4", "Anatomy of Shortened URLs & Redirect Parameters", "Safety", "How intermediate hops and embedded redirect query parameters hide the true destination.", "Link shorteners and query redirect parameters (?redirect=, ?next=, ?url=) can mask a malicious destination. LinkSafe AI inspects embedded redirect targets and shortener domains passively before you tap.", "3 min read")
        )
    }

    val displayCategories = remember(categories) {
        if (categories.isNotEmpty()) listOf("All") + categories else listOf("All", "Basics", "Security", "Advanced", "Safety")
    }

    var selectedCategory by remember { mutableStateOf("All") }
    var selectedArticle by remember { mutableStateOf<LearningArticle?>(null) }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = if (selectedArticle != null) "Article Briefing" else "Security Academy",
                onBack = {
                    if (selectedArticle != null) selectedArticle = null else onBack()
                }
            )

            if (selectedArticle == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Category Chips Bar
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(displayCategories) { cat ->
                            val isSelected = selectedCategory == cat
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) themeColors.accentCyan else themeColors.card,
                                border = BorderStroke(1.dp, if (isSelected) themeColors.accentCyan else themeColors.border),
                                modifier = Modifier.clickable {
                                    selectedCategory = cat
                                    onCategoryFilter(if (cat == "All") null else cat)
                                }
                            ) {
                                Text(
                                    text = cat,
                                    color = if (isSelected) {
                                        if (themeColors.isDark) CyberDark else androidx.compose.ui.graphics.Color.White
                                    } else themeColors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Articles List
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp)
                    ) {
                        items(displayArticles) { article ->
                            CyberCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedArticle = article }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CyberBadge(text = article.category.uppercase(), color = themeColors.accentCyan)
                                        Text(
                                            text = article.readTime,
                                            color = themeColors.textMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = article.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = themeColors.textPrimary,
                                        lineHeight = 22.sp
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = article.summary,
                                        fontSize = 13.sp,
                                        color = themeColors.textSecondary,
                                        lineHeight = 18.sp
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Read Full Brief",
                                            color = themeColors.accentCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = themeColors.accentCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Article Detail View
                val article = selectedArticle!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CyberCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CyberBadge(text = article.category.uppercase(), color = themeColors.accentCyan)
                                Text(
                                    text = article.readTime,
                                    color = themeColors.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = article.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = themeColors.textPrimary,
                                lineHeight = 26.sp
                            )
                        }
                    }

                    CyberCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "CORE BRIEFING",
                                color = themeColors.accentCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            HorizontalDivider(color = themeColors.border, thickness = 1.dp)
                            Text(
                                text = article.content,
                                fontSize = 14.sp,
                                color = themeColors.textPrimary,
                                lineHeight = 22.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    CyberButton(
                        text = "Return to Academy",
                        onClick = { selectedArticle = null },
                        modifier = Modifier.fillMaxWidth(),
                        useGradient = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
