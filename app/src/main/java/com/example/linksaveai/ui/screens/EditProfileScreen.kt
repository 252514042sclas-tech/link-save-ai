package com.example.linksaveai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.ProfileDto
import com.example.linksaveai.ui.components.CyberBackground
import com.example.linksaveai.ui.components.CyberButton
import com.example.linksaveai.ui.components.CyberOutlinedButton
import com.example.linksaveai.ui.components.CyberTopAppBar
import com.example.linksaveai.ui.theme.*

@Composable
fun EditProfileScreen(
    currentProfile: ProfileDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit,
    onSaveProfile: (String, String) -> Unit
) {
    val themeColors = CyberTheme.colors
    var name by remember(currentProfile) { mutableStateOf(currentProfile?.name ?: "Security Operator") }
    var email by remember(currentProfile) { mutableStateOf(currentProfile?.email ?: "operator@linksafeai.edu") }
    val scrollState = rememberScrollState()

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CyberTopAppBar(
                title = "Edit Profile Info",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Avatar Circle
                    Surface(
                        shape = CircleShape,
                        color = themeColors.card,
                        border = BorderStroke(2.dp, themeColors.accentCyan),
                        modifier = Modifier.size(80.dp),
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = name.take(1).uppercase(),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.accentCyan
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // User History Stats in Edit Profile
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeColors.card,
                        border = BorderStroke(1.dp, themeColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${currentProfile?.totalScans ?: 0}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = themeColors.textPrimary
                                )
                                Text(
                                    text = "Total Scans",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(themeColors.borderSubtle)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${currentProfile?.safeScans ?: 0}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = themeColors.success
                                )
                                Text(
                                    text = "Safe Links",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(themeColors.borderSubtle)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${currentProfile?.threatScans ?: 0}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = themeColors.danger
                                )
                                Text(
                                    text = "Threats",
                                    fontSize = 11.sp,
                                    color = themeColors.textSecondary
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = themeColors.dangerContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, themeColors.danger),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = themeColors.textPrimary,
                                modifier = Modifier.padding(12.dp),
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Display Name
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name", color = themeColors.textSecondary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = themeColors.accentCyan
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = themeColors.accentCyan,
                            unfocusedBorderColor = themeColors.border,
                            focusedTextColor = themeColors.textPrimary,
                            unfocusedTextColor = themeColors.textPrimary,
                            focusedContainerColor = themeColors.inputContainer,
                            unfocusedContainerColor = themeColors.inputContainer
                        )
                    )

                    // Email Address
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address", color = themeColors.textSecondary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = themeColors.accentCyan
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = themeColors.accentCyan,
                            unfocusedBorderColor = themeColors.border,
                            focusedTextColor = themeColors.textPrimary,
                            unfocusedTextColor = themeColors.textPrimary,
                            focusedContainerColor = themeColors.inputContainer,
                            unfocusedContainerColor = themeColors.inputContainer
                        )
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberButton(
                        text = "Save Profile Changes",
                        onClick = {
                            if (name.isNotBlank() && email.isNotBlank()) {
                                onSaveProfile(name.trim(), email.trim())
                            }
                        },
                        isLoading = isLoading,
                        enabled = !isLoading && name.isNotBlank() && email.isNotBlank(),
                        icon = Icons.Default.Save,
                        useGradient = true
                    )

                    CyberOutlinedButton(
                        text = "Cancel",
                        onClick = onBack
                    )
                }
            }
        }
    }
}
