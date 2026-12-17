package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val cachedUsdFormatter: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
    NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
}

fun formatCurrency(amount: Double, compact: Boolean = false): String {
    if (!amount.isFinite()) return "$0"
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    if (!compact && absVal < 1_000_000.0) {
        val fmt = cachedUsdFormatter.get() ?: NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }
        return sign + fmt.format(absVal)
    }
    return when {
        absVal >= 1_000_000_000_000.0 -> "${sign}$${String.format(Locale.US, "%.2fT", absVal / 1_000_000_000_000.0)}"
        absVal >= 1_000_000_000.0 -> "${sign}$${String.format(Locale.US, "%.2fB", absVal / 1_000_000_000.0)}"
        absVal >= 1_000_000.0 -> "${sign}$${String.format(Locale.US, "%.2fM", absVal / 1_000_000.0)}"
        absVal >= 10_000.0 -> "${sign}$${String.format(Locale.US, "%.1fK", absVal / 1_000.0)}"
        else -> {
            val fmt = cachedUsdFormatter.get() ?: NumberFormat.getCurrencyInstance(Locale.US).apply {
                maximumFractionDigits = 0
            }
            sign + fmt.format(absVal)
        }
    }
}

@Composable
fun AmbientBackdrop(
    modifier: Modifier = Modifier,
    primaryGlow: Color = ElectricBlue,
    secondaryGlow: Color = CyanHighlight
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(MidnightBlack)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.width * 0.85f
            ),
            center = Offset(size.width * 0.18f, size.height * 0.12f),
            radius = size.width * 0.85f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryGlow.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.72f),
                radius = size.width * 0.75f
            ),
            center = Offset(size.width * 0.88f, size.height * 0.72f),
            radius = size.width * 0.75f
        )
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    accentColor: Color = EmpireTheme.colors.glassBorder,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "panelScale"
    )
    val baseModifier = modifier
        .scale(scale)
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xEB162440),
                    Color(0xD90D1629),
                    Color(0xE609101E)
                )
            )
        )
        .drawBehind {
            // Subtle top-left specular atmosphere and machined top rim highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(size.width * 0.2f, 0f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.2f, 0f),
                radius = size.width * 0.65f
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        PlatinumWhite.copy(alpha = 0.22f),
                        accentColor.copy(alpha = 0.45f),
                        Color.Transparent
                    )
                ),
                start = Offset(cornerRadius.toPx(), 1f),
                end = Offset(size.width - cornerRadius.toPx(), 1f),
                strokeWidth = 1.4.dp.toPx()
            )
        }
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.72f), accentColor.copy(alpha = 0.14f))
            ),
            shape = shape
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = CyanHighlight),
                    onClick = onClick
                )
            } else Modifier
        )
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun EmpirePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    goldStyle: Boolean = false,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f),
        label = "btnScale"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btnSheen")
    val sheenPos by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sheenPos"
    )

    val containerBrush = if (goldStyle) {
        Brush.horizontalGradient(listOf(Color(0xFFC99329), MetallicGoldBright, Color(0xFFE0AC3C)))
    } else {
        Brush.horizontalGradient(listOf(ElectricBlue, Color(0xFF179BFF), Color(0xFF00C8EC)))
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = if (goldStyle) MidnightBlack else PlatinumWhite,
            disabledContainerColor = Color(0x441E2B44),
            disabledContentColor = Color(0x888E9BB0)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .height(50.dp)
            .scale(scale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    brush = if (enabled) containerBrush else Brush.horizontalGradient(
                        listOf(Color(0xFF1A253C), Color(0xFF1A253C))
                    )
                )
                .drawBehind {
                    if (enabled) {
                        val sx = size.width * sheenPos
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    PlatinumWhite.copy(alpha = if (goldStyle) 0.28f else 0.18f),
                                    Color.Transparent
                                ),
                                start = Offset(sx - 60f, 0f),
                                end = Offset(sx + 60f, size.height)
                            )
                        )
                        drawLine(
                            color = PlatinumWhite.copy(alpha = 0.35f),
                            start = Offset(12.dp.toPx(), 1f),
                            end = Offset(size.width - 12.dp.toPx(), 1f),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color(0xD90A1222),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier
                .drawBehind {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, accent.copy(alpha = 0.35f), Color.Transparent)
                        ),
                        start = Offset(8.dp.toPx(), 0f),
                        end = Offset(size.width - 8.dp.toPx(), 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmpireTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = PlatinumWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = CyanHighlight,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.15f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = PlatinumWhite
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmpireTheme.colors.mutedText
                )
            }
        }
    }
}

@Composable
fun AnimatedEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color = CyanHighlight,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "emptyPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    GlassPanel(accentColor = accent.copy(alpha = 0.4f), modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.04f))
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = PlatinumWhite, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun StaggeredEntrance(
    index: Int,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay((index.coerceAtMost(8) * 32L))
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + slideInVertically(
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
            initialOffsetY = { it / 5 }
        )
    ) {
        content()
    }
}

@Composable
fun RevenueSparklineChart(
    points: List<Double>,
    modifier: Modifier = Modifier,
    lineColor: Color = CyanHighlight
) {
    val normalizedY = remember(points) {
        val safePoints = if (points.size < 2) listOf(100.0, 120.0, 115.0, 140.0, 180.0, 210.0) else points
        val finitePoints = safePoints.map { if (it.isFinite()) it else 0.0 }
        val minVal = finitePoints.minOrNull() ?: 0.0
        val maxVal = finitePoints.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).coerceAtLeast(1.0)
        FloatArray(finitePoints.size) { index ->
            ((finitePoints[index] - minVal) / range).toFloat()
        }
    }
    val strokePath = remember { Path() }
    val fillPath = remember { Path() }
    val gridFracs = remember { floatArrayOf(0.25f, 0.55f, 0.85f) }
    val fillBrush = remember(lineColor) {
        Brush.verticalGradient(colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent))
    }
    val lineBrush = remember(lineColor) {
        Brush.horizontalGradient(listOf(ElectricBlue, lineColor, MetallicGoldBright))
    }

    val infinite = rememberInfiniteTransition(label = "sparkBeacon")
    val beaconScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.85f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beaconScale"
    )

    Canvas(modifier = modifier) {
        val count = normalizedY.size
        if (count < 2) return@Canvas
        val stepX = size.width / (count - 1).coerceAtLeast(1)

        // Subtle horizontal chart gridlines
        val gridWidth = 1.dp.toPx()
        for (i in gridFracs.indices) {
            val yLine = size.height * gridFracs[i]
            drawLine(
                color = Color(0x18FFFFFF),
                start = Offset(0f, yLine),
                end = Offset(size.width, yLine),
                strokeWidth = gridWidth
            )
        }

        strokePath.rewind()
        fillPath.rewind()

        var prevX = 0f
        var prevY = 0f
        var lastX = 0f
        var lastY = 0f

        for (index in 0 until count) {
            val x = index * stepX
            val y = size.height - (normalizedY[index] * (size.height * 0.74f) + size.height * 0.12f)
            if (index == 0) {
                strokePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val midX = (prevX + x) / 2f
                strokePath.cubicTo(midX, prevY, midX, y, x, y)
                fillPath.cubicTo(midX, prevY, midX, y, x, y)
            }
            prevX = x
            prevY = y
            lastX = x
            lastY = y
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(path = fillPath, brush = fillBrush)
        // Soft ambient glow behind the curve
        drawPath(
            path = strokePath,
            color = lineColor.copy(alpha = 0.25f),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = strokePath,
            brush = lineBrush,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        val lastPt = Offset(lastX, lastY)
        drawCircle(
            color = MetallicGold.copy(alpha = 0.28f),
            radius = 5.dp.toPx() * beaconScale,
            center = lastPt
        )
        drawCircle(
            color = MetallicGoldBright,
            radius = 4.dp.toPx(),
            center = lastPt
        )
    }
}
