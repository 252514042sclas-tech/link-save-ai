package com.example.linksaveai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linksaveai.data.LinkItem
import com.example.linksaveai.navigation.Screen
import com.example.linksaveai.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// SIGNATURE CYBERSECURITY BACKGROUND CONTAINER
// ============================================================================

@Composable
fun CyberBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = CyberTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundGradient)
    ) {
        // Multi-layered ambient cybersecurity glow spheres
        Box(
            modifier = Modifier
                .size(380.dp)
                .offset(x = 120.dp, y = (-70).dp)
                .background(
                    Brush.radialGradient(
                        colors = if (colors.isDark) {
                            listOf(
                                ElectricCyan.copy(alpha = 0.16f),
                                CyberIndigo.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.22f),
                                Color(0xFF818CF8).copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(320.dp)
                .offset(x = (-90).dp, y = 140.dp)
                .background(
                    Brush.radialGradient(
                        colors = if (colors.isDark) {
                            listOf(
                                CyberIndigo.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color(0xFF6366F1).copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 80.dp, y = 80.dp)
                .background(
                    Brush.radialGradient(
                        colors = if (colors.isDark) {
                            listOf(
                                CyanGlow.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color(0xFF0284C7).copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        // High-tech cybersecurity vector canvas (grid, crosshairs, circuit lines, shield watermark, hexagons)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Dynamic colors based on dark vs light mode
            val gridColor = if (colors.isDark) ElectricCyan.copy(alpha = 0.05f) else Color(0xFF0284C7).copy(alpha = 0.045f)
            val crosshairColor = if (colors.isDark) ElectricCyan.copy(alpha = 0.16f) else Color(0xFF0284C7).copy(alpha = 0.13f)
            val shieldWatermarkColor = if (colors.isDark) CyanAccent.copy(alpha = 0.085f) else Color(0xFF0284C7).copy(alpha = 0.06f)
            val innerShieldColor = if (colors.isDark) CyberIndigo.copy(alpha = 0.08f) else Color(0xFF6366F1).copy(alpha = 0.045f)
            val ringColor1 = if (colors.isDark) CyanAccent.copy(alpha = 0.10f) else Color(0xFF0284C7).copy(alpha = 0.07f)
            val ringColor2 = if (colors.isDark) CyanAccent.copy(alpha = 0.22f) else Color(0xFF0284C7).copy(alpha = 0.12f)
            val traceColor = if (colors.isDark) CyanAccent.copy(alpha = 0.12f) else Color(0xFF0284C7).copy(alpha = 0.09f)
            val nodeColor = if (colors.isDark) ElectricCyan.copy(alpha = 0.35f) else Color(0xFF0284C7).copy(alpha = 0.22f)
            val hexColor1 = if (colors.isDark) CyberIndigo.copy(alpha = 0.14f) else Color(0xFF6366F1).copy(alpha = 0.08f)
            val hexColor2 = if (colors.isDark) ElectricCyan.copy(alpha = 0.12f) else Color(0xFF0284C7).copy(alpha = 0.07f)
            val bracketColor = if (colors.isDark) ElectricCyan.copy(alpha = 0.18f) else Color(0xFF0284C7).copy(alpha = 0.14f)

            // 1. Cybersecurity Grid Pattern
            val gridStep = 44.dp.toPx()

            var gx = 0f
            while (gx <= width) {
                drawLine(
                    color = gridColor,
                    start = Offset(gx, 0f),
                    end = Offset(gx, height),
                    strokeWidth = 1f
                )
                gx += gridStep
            }

            var gy = 0f
            while (gy <= height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, gy),
                    end = Offset(width, gy),
                    strokeWidth = 1f
                )
                gy += gridStep
            }

            // 2. Tech Crosshairs at Grid Intersections
            val crossArm = 4.dp.toPx()
            var col = 0
            gx = 0f
            while (gx <= width) {
                var row = 0
                gy = 0f
                while (gy <= height) {
                    if ((col + row) % 3 == 0) {
                        drawLine(
                            color = crosshairColor,
                            start = Offset(gx - crossArm, gy),
                            end = Offset(gx + crossArm, gy),
                            strokeWidth = 1.2f
                        )
                        drawLine(
                            color = crosshairColor,
                            start = Offset(gx, gy - crossArm),
                            end = Offset(gx, gy + crossArm),
                            strokeWidth = 1.2f
                        )
                    }
                    gy += gridStep
                    row++
                }
                gx += gridStep
                col++
            }

            // 3. Stylized Cybersecurity Shield Watermark
            val shieldCenterX = width * 0.78f
            val shieldCenterY = height * 0.16f
            val shieldWidth = 160.dp.toPx()
            val shieldHeight = 200.dp.toPx()
            val halfW = shieldWidth / 2f
            val halfH = shieldHeight / 2f

            val shieldPath = Path().apply {
                moveTo(shieldCenterX, shieldCenterY - halfH)
                cubicTo(
                    shieldCenterX + halfW * 0.5f, shieldCenterY - halfH * 0.95f,
                    shieldCenterX + halfW, shieldCenterY - halfH * 0.8f,
                    shieldCenterX + halfW, shieldCenterY - halfH * 0.2f
                )
                cubicTo(
                    shieldCenterX + halfW, shieldCenterY + halfH * 0.45f,
                    shieldCenterX + halfW * 0.5f, shieldCenterY + halfH * 0.85f,
                    shieldCenterX, shieldCenterY + halfH
                )
                cubicTo(
                    shieldCenterX - halfW * 0.5f, shieldCenterY + halfH * 0.85f,
                    shieldCenterX - halfW, shieldCenterY + halfH * 0.45f,
                    shieldCenterX - halfW, shieldCenterY - halfH * 0.2f
                )
                cubicTo(
                    shieldCenterX - halfW, shieldCenterY - halfH * 0.8f,
                    shieldCenterX - halfW * 0.5f, shieldCenterY - halfH * 0.95f,
                    shieldCenterX, shieldCenterY - halfH
                )
                close()
            }

            drawPath(
                path = shieldPath,
                color = shieldWatermarkColor,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Inner Shield Outline
            val innerHalfW = halfW * 0.75f
            val innerHalfH = halfH * 0.75f
            val innerShieldPath = Path().apply {
                moveTo(shieldCenterX, shieldCenterY - innerHalfH)
                cubicTo(
                    shieldCenterX + innerHalfW * 0.5f, shieldCenterY - innerHalfH * 0.95f,
                    shieldCenterX + innerHalfW, shieldCenterY - innerHalfH * 0.8f,
                    shieldCenterX + innerHalfW, shieldCenterY - innerHalfH * 0.2f
                )
                cubicTo(
                    shieldCenterX + innerHalfW, shieldCenterY + innerHalfH * 0.45f,
                    shieldCenterX + innerHalfW * 0.5f, shieldCenterY + innerHalfH * 0.85f,
                    shieldCenterX, shieldCenterY + innerHalfH
                )
                cubicTo(
                    shieldCenterX - innerHalfW * 0.5f, shieldCenterY + innerHalfH * 0.85f,
                    shieldCenterX - innerHalfW, shieldCenterY + innerHalfH * 0.45f,
                    shieldCenterX - innerHalfW, shieldCenterY - innerHalfH * 0.2f
                )
                cubicTo(
                    shieldCenterX - innerHalfW, shieldCenterY - innerHalfH * 0.8f,
                    shieldCenterX - innerHalfW * 0.5f, shieldCenterY - innerHalfH * 0.95f,
                    shieldCenterX, shieldCenterY - innerHalfH
                )
                close()
            }

            drawPath(
                path = innerShieldPath,
                color = innerShieldColor,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Central Shield Core Rings
            drawCircle(
                color = ringColor1,
                radius = 16.dp.toPx(),
                center = Offset(shieldCenterX, shieldCenterY),
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = ringColor2,
                radius = 6.dp.toPx(),
                center = Offset(shieldCenterX, shieldCenterY)
            )

            // 4. Cyber Circuit Traces & Nodes
            fun drawTrace(points: List<Offset>, radius: Float = 3.5.dp.toPx()) {
                if (points.size < 2) return
                for (i in 0 until points.size - 1) {
                    drawLine(color = traceColor, start = points[i], end = points[i + 1], strokeWidth = 1.2.dp.toPx())
                }
                val last = points.last()
                drawCircle(color = nodeColor, radius = radius, center = last)
                drawCircle(color = nodeColor.copy(alpha = 0.10f), radius = radius + 3.dp.toPx(), center = last, style = Stroke(width = 1.dp.toPx()))
            }

            // Top-Left Circuit
            drawTrace(
                listOf(
                    Offset(0f, 130.dp.toPx()),
                    Offset(70.dp.toPx(), 130.dp.toPx()),
                    Offset(105.dp.toPx(), 165.dp.toPx()),
                    Offset(150.dp.toPx(), 165.dp.toPx())
                )
            )

            // Top-Right Circuit
            drawTrace(
                listOf(
                    Offset(width, 75.dp.toPx()),
                    Offset(width - 60.dp.toPx(), 75.dp.toPx()),
                    Offset(width - 95.dp.toPx(), 110.dp.toPx())
                )
            )

            // Middle-Right Circuit
            drawTrace(
                listOf(
                    Offset(width, height * 0.45f),
                    Offset(width - 45.dp.toPx(), height * 0.45f),
                    Offset(width - 85.dp.toPx(), height * 0.45f + 40.dp.toPx()),
                    Offset(width - 130.dp.toPx(), height * 0.45f + 40.dp.toPx())
                )
            )

            // Bottom-Left Circuit
            drawTrace(
                listOf(
                    Offset(0f, height - 190.dp.toPx()),
                    Offset(55.dp.toPx(), height - 190.dp.toPx()),
                    Offset(85.dp.toPx(), height - 160.dp.toPx())
                )
            )

            // 5. Cyber Defense Hexagons
            fun drawHex(center: Offset, rad: Float, hexColor: Color) {
                val hexPath = Path()
                for (i in 0 until 6) {
                    val angle = (i * 60f + 30f) * (Math.PI / 180f).toFloat()
                    val px = center.x + rad * cos(angle)
                    val py = center.y + rad * sin(angle)
                    if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                }
                hexPath.close()
                drawPath(hexPath, hexColor, style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(hexColor, radius = 2.dp.toPx(), center = center)
            }

            drawHex(Offset(width * 0.16f, height * 0.28f), 22.dp.toPx(), hexColor1)
            drawHex(Offset(width * 0.88f, height * 0.68f), 28.dp.toPx(), hexColor2)

            // 6. Corner Technical Brackets
            val bLen = 14.dp.toPx()
            val bMargin = 16.dp.toPx()
            val bStroke = 1.5.dp.toPx()

            // Top-Left ⌜
            drawLine(bracketColor, Offset(bMargin, bMargin), Offset(bMargin + bLen, bMargin), bStroke)
            drawLine(bracketColor, Offset(bMargin, bMargin), Offset(bMargin, bMargin + bLen), bStroke)

            // Top-Right ⌝
            drawLine(bracketColor, Offset(width - bMargin - bLen, bMargin), Offset(width - bMargin, bMargin), bStroke)
            drawLine(bracketColor, Offset(width - bMargin, bMargin), Offset(width - bMargin, bMargin + bLen), bStroke)
        }

        content()
    }
}

// ============================================================================
// REUSABLE CYBERSECURITY BUTTONS
// ============================================================================

@Composable
fun CyberButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    useGradient: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    height: Dp = 52.dp
) {
    val themeColors = CyberTheme.colors
    val actualContainer = containerColor ?: if (themeColors.isDark) ElectricCyan else Color(0xFF0284C7)
    val actualContent = contentColor ?: if (themeColors.isDark) CyberDark else Color.White
    val effectiveContentColor = if (enabled && !isLoading) actualContent else themeColors.textMuted

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .shadow(if (!themeColors.isDark && enabled) 3.dp else 0.dp, RoundedCornerShape(14.dp)),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (useGradient) Color.Transparent else actualContainer,
            contentColor = actualContent,
            disabledContainerColor = if (themeColors.isDark) themeColors.surface else Color(0xFFE2E8F0),
            disabledContentColor = themeColors.textMuted
        ),
        contentPadding = if (useGradient) PaddingValues(0.dp) else PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (useGradient && enabled && !isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(themeColors.primaryGradient, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                ButtonContent(text = text, icon = icon, isLoading = isLoading, contentColor = Color.White)
            }
        } else {
            ButtonContent(text = text, icon = icon, isLoading = isLoading, contentColor = effectiveContentColor)
        }
    }
}

@Composable
private fun ButtonContent(
    text: String,
    icon: ImageVector?,
    isLoading: Boolean,
    contentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Processing...",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
fun CyberOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    textColor: Color? = null,
    borderColor: Color? = null,
    color: Color? = null,
    height: Dp = 50.dp
) {
    val themeColors = CyberTheme.colors
    val actualBorder = color ?: borderColor ?: themeColors.border
    val actualText = color ?: textColor ?: themeColors.textPrimary

    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, actualBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = actualText,
            containerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = actualText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = actualText
            )
        }
    }
}

// ============================================================================
// CYBER CARDS & CONTAINERS
// ============================================================================

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    elevation: Dp? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val themeColors = CyberTheme.colors
    val actualBg = containerColor ?: themeColors.card
    val actualBorder = borderColor ?: themeColors.border
    val actualElevation = elevation ?: if (!themeColors.isDark) 2.dp else 0.dp

    Card(
        modifier = modifier.shadow(actualElevation, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = actualBg),
        border = BorderStroke(1.dp, actualBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

// ============================================================================
// CYBER STATUS BADGES
// ============================================================================

@Composable
fun CyberBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val isSafe = status.equals("Safe", ignoreCase = true) || status.equals("Legitimate", ignoreCase = true)
    val isSuspicious = status.equals("Suspicious", ignoreCase = true) || status.equals("Phishing", ignoreCase = true)

    val badgeColor = when {
        isSafe -> themeColors.success
        isSuspicious -> themeColors.danger
        else -> themeColors.warning
    }

    val badgeBg = if (themeColors.isDark) {
        badgeColor.copy(alpha = 0.16f)
    } else {
        badgeColor.copy(alpha = 0.12f)
    }

    val icon = when {
        isSafe -> Icons.Default.CheckCircle
        isSuspicious -> Icons.Default.Warning
        else -> Icons.AutoMirrored.Filled.HelpOutline
    }

    val displayLabel = when {
        isSafe -> "LEGITIMATE"
        isSuspicious -> "PHISHING"
        else -> "UNABLE TO VERIFY"
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = badgeBg,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = if (themeColors.isDark) 0.45f else 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = displayLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun CyberBadge(
    text: String,
    color: Color = ElectricCyan,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = if (themeColors.isDark) 0.15f else 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = color,
                modifier = Modifier.size(6.dp)
            ) {}
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                letterSpacing = 0.5.sp
            )
        }
    }
}

// ============================================================================
// CYBER TOP APP BAR
// ============================================================================

@Composable
fun CyberTopAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val themeColors = CyberTheme.colors
    Surface(
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(themeColors.surface)
                        .border(1.dp, themeColors.border, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = themeColors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            actions()
        }
    }
}

// ============================================================================
// CYBER STAT CARD
// ============================================================================

@Composable
fun StatCard(
    title: String,
    count: String = "",
    value: String = count,
    containerColor: Color? = null,
    contentColor: Color? = null,
    color: Color? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val themeColors = CyberTheme.colors
    val displayCount = if (count.isNotEmpty()) count else value
    val actualBg = containerColor ?: themeColors.card
    val actualContentColor = color ?: contentColor ?: themeColors.accentCyan

    Card(
        modifier = modifier.shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = actualBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (icon != null) {
                Surface(
                    shape = CircleShape,
                    color = actualContentColor.copy(alpha = if (themeColors.isDark) 0.14f else 0.10f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = actualContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                text = displayCount,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = themeColors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = themeColors.textSecondary
            )
        }
    }
}

// ============================================================================
// HISTORY / SCAN ITEM CARD
// ============================================================================

@Composable
fun HistoryItemCard(
    item: LinkItem,
    onClick: () -> Unit
) {
    val themeColors = CyberTheme.colors
    val isSafe = item.status.equals("Safe", ignoreCase = true)
    val isUnableToVerify = item.status.equals("Unable to Verify", ignoreCase = true)
    val iconTint = when {
        isSafe -> themeColors.success
        isUnableToVerify -> themeColors.warning
        else -> themeColors.danger
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconTint.copy(alpha = if (themeColors.isDark) 0.15f else 0.10f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            isSafe -> Icons.Default.Shield
                            isUnableToVerify -> Icons.AutoMirrored.Filled.HelpOutline
                            else -> Icons.Default.Warning
                        },
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.domain.ifBlank { item.url },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.timestamp,
                    fontSize = 12.sp,
                    color = themeColors.textMuted
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            CyberBadge(status = item.status)

            Spacer(modifier = Modifier.width(6.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = themeColors.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ============================================================================
// STEP CARD (HOW IT WORKS)
// ============================================================================

@Composable
fun StepCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector? = null
) {
    val themeColors = CyberTheme.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (!themeColors.isDark) 2.dp else 0.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.card),
        border = BorderStroke(1.dp, themeColors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = themeColors.accentCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, themeColors.accentCyan.copy(alpha = 0.35f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = themeColors.accentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = stepNumber,
                            color = themeColors.accentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = themeColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 13.sp,
                    color = themeColors.textSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// ============================================================================
// ============================================================================
// PREMIUM CYBERSECURITY BOTTOM NAVIGATION BAR (2026 NEXT-GEN DESIGN)
// ============================================================================

data class CyberNavItem(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String,
    val badgeCount: Int = 0
)

@Composable
fun LinkSafeBottomBar(
    currentRoute: String? = null,
    continuousPosition: Float? = null,
    unreadAlertsCount: Int = 0,
    onTabSelected: ((Int) -> Unit)? = null,
    onNavigate: (String) -> Unit = {}
) {
    val themeColors = CyberTheme.colors

    val items = listOf(
        CyberNavItem(
            route = Screen.Home.route,
            selectedIcon = Icons.Filled.Security,
            unselectedIcon = Icons.Outlined.Security,
            label = "Home"
        ),
        CyberNavItem(
            route = Screen.Scanner.route,
            selectedIcon = Icons.Filled.Radar,
            unselectedIcon = Icons.Outlined.Radar,
            label = "Scan"
        ),
        CyberNavItem(
            route = Screen.ScanHistory.route,
            selectedIcon = Icons.Filled.History,
            unselectedIcon = Icons.Outlined.History,
            label = "History"
        ),
        CyberNavItem(
            route = Screen.Alerts.route,
            selectedIcon = Icons.Filled.Notifications,
            unselectedIcon = Icons.Outlined.Notifications,
            label = "Alerts",
            badgeCount = unreadAlertsCount
        ),
        CyberNavItem(
            route = Screen.Settings.route,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            label = "Settings"
        )
    )

    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.let { if (it == -1) 0 else it }
    val effectiveBasePosition = continuousPosition ?: selectedIndex.toFloat()
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    // Smooth spring physics animation that tracks dragged or tapped tab transitions
    val targetPosition = dragFraction ?: effectiveBasePosition
    val animatedPosition by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetPosition,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.82f,
            stiffness = 500f
        ),
        label = "circularBottomNavAnimation"
    )

    // Combine navigationBars with mandatorySystemGestures (bottom) so devices with
    // smaller navigationBars insets (e.g. 16dp on hidden-pill gesture OEMs) still keep
    // the floating bar and its drop shadow completely clear of the bottom gesture area.
    val systemBottomInsets = WindowInsets.navigationBars
        .union(WindowInsets.mandatorySystemGestures.only(WindowInsetsSides.Bottom))

    // Floating Navigation Bar Container with Rounded Corners and Subtle Shadow
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(systemBottomInsets)
            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (themeColors.isDark) Color(0xFF0C1527) else Color(0xFFFFFFFF),
            border = BorderStroke(
                width = 1.dp,
                color = if (themeColors.isDark) Color(0xFF1E2D4A) else Color(0xFFE2E8F0)
            ),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .pointerInput(items) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val tabWidthPx = size.width / items.size.toFloat()
                                dragFraction = (offset.x / tabWidthPx).coerceIn(0f, (items.size - 1).toFloat())
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val tabWidthPx = size.width / items.size.toFloat()
                                dragFraction = (change.position.x / tabWidthPx).coerceIn(0f, (items.size - 1).toFloat())
                            },
                            onDragEnd = {
                                val current = dragFraction
                                dragFraction = null
                                if (current != null) {
                                    val target = kotlin.math.round(current).toInt().coerceIn(0, items.size - 1)
                                    if (onTabSelected != null) {
                                        onTabSelected(target)
                                    } else {
                                        onNavigate(items[target].route)
                                    }
                                }
                            },
                            onDragCancel = {
                                dragFraction = null
                            }
                        )
                    }
            ) {
                val tabWidth = maxWidth / items.size
                val labelFontSize = if (tabWidth < 70.dp) 8.5.sp else 9.5.sp

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val distance = kotlin.math.abs(animatedPosition - index)
                        val activeWeight = (1f - (distance * 1.25f)).coerceIn(0f, 1f)
                        val isSelected = distance < 0.5f
                        val icon = if (isSelected) item.selectedIcon else item.unselectedIcon

                        // Active highlighted light-blue vs inactive subtle grey/light-blue circular backgrounds
                        val activeCircleBg = if (themeColors.isDark) Color(0xFF0284C7).copy(alpha = 0.28f) else Color(0xFFE0F2FE)
                        val inactiveCircleBg = if (themeColors.isDark) Color(0xFF141F36) else Color(0xFFF1F5F9)
                        val circleBg = androidx.compose.ui.graphics.lerp(inactiveCircleBg, activeCircleBg, activeWeight)

                        val activeCircleBorder = if (themeColors.isDark) Color(0xFF38BDF8).copy(alpha = 0.85f) else Color(0xFF0284C7).copy(alpha = 0.65f)
                        val inactiveCircleBorder = if (themeColors.isDark) Color(0xFF1E2D4A) else Color(0xFFE2E8F0)
                        val circleBorderColor = androidx.compose.ui.graphics.lerp(inactiveCircleBorder, activeCircleBorder, activeWeight)

                        // Strong blue active icon tint vs subtle grey/slate inactive tint
                        val activeIconColor = if (themeColors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                        val inactiveIconColor = if (themeColors.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                        val iconColor = androidx.compose.ui.graphics.lerp(inactiveIconColor, activeIconColor, activeWeight)
                        val textColor = androidx.compose.ui.graphics.lerp(inactiveIconColor, activeIconColor, activeWeight)
                        val borderWidth = (1.0f + (0.4f * activeWeight)).dp

                        // Dynamic scaling animation for the selected icon container
                        val circleScale = 1.0f + (0.04f * activeWeight)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (onTabSelected != null) {
                                        onTabSelected(index)
                                    } else {
                                        onNavigate(item.route)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Circular icon container for all five items - compact 32dp
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.scale(circleScale)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = circleBg,
                                    border = BorderStroke(
                                        width = borderWidth,
                                        color = circleBorderColor
                                    ),
                                    modifier = Modifier
                                        .requiredSize(32.dp)
                                        .aspectRatio(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = item.label,
                                            tint = iconColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                // Red notification badge for Alerts
                                if (item.badgeCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFEF4444),
                                        border = BorderStroke(1.dp, if (themeColors.isDark) Color(0xFF0C1527) else Color.White),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-2).dp)
                                            .sizeIn(minWidth = 14.dp, minHeight = 14.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        ) {
                                            Text(
                                                text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                                color = Color.White,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = item.label,
                                fontSize = labelFontSize,
                                lineHeight = (labelFontSize.value + 2f).sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
