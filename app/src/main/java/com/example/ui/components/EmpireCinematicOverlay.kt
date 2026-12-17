package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.models.IndustryType
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

sealed interface CinematicEvent {
    val id: String

    data class BusinessOpening(
        override val id: String,
        val businessName: String,
        val industry: IndustryType,
        val cityName: String,
        val plotName: String,
        val capitalInvested: Double,
        val revenuePerHour: Double
    ) : CinematicEvent

    data class HqTransformation(
        override val id: String,
        val oldTierTitle: String,
        val newTierLevel: Int,
        val newTierTitle: String,
        val newSubtitle: String,
        val revenueBonusPct: Int,
        val unlockedWings: List<String>
    ) : CinematicEvent

    data class AchievementUnlocked(
        override val id: String,
        val title: String,
        val description: String,
        val rewardCash: Double,
        val rewardGold: Int
    ) : CinematicEvent
}

private data class SparkSeed(
    val angleRad: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val isGold: Boolean
)

@Composable
fun EmpireCinematicOverlay(
    event: CinematicEvent?,
    hasQueuedMore: Boolean,
    onDismiss: () -> Unit,
    onSkipAll: () -> Unit
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320)),
        exit = fadeOut(tween(220)) + scaleOut(targetScale = 1.03f, animationSpec = tween(220))
    ) {
        if (event == null) return@AnimatedVisibility

        val progressAnim = remember(event.id) { Animatable(0f) }
        val emblemScale = remember(event.id) { Animatable(0.72f) }

        LaunchedEffect(event.id) {
            emblemScale.snapTo(0.72f)
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        LaunchedEffect(event.id) {
            progressAnim.snapTo(0f)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 4800, easing = LinearEasing)
            )
            delay(80L)
            onDismiss()
        }

        val accent = when (event) {
            is CinematicEvent.BusinessOpening -> ProfitEmerald
            is CinematicEvent.HqTransformation -> CyanHighlight
            is CinematicEvent.AchievementUnlocked -> MetallicGoldBright
        }
        val secondaryAccent = when (event) {
            is CinematicEvent.BusinessOpening -> CyanHighlight
            is CinematicEvent.HqTransformation -> MetallicGoldBright
            is CinematicEvent.AchievementUnlocked -> ElectricBlue
        }

        // Pre-computed particle seeds — zero per-frame object allocations in Canvas
        val sparks = remember(event.id) {
            List(28) { idx ->
                val angle = (idx / 28f) * (2f * PI.toFloat()) + (idx % 3) * 0.14f
                SparkSeed(
                    angleRad = angle,
                    speedFactor = 0.55f + (idx % 5) * 0.14f,
                    radiusDp = 2.0f + (idx % 3) * 1.1f,
                    isGold = idx % 2 == 0
                )
            }
        }

        val infinite = rememberInfiniteTransition(label = "cinematicGlow")
        val sweepAngle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Restart),
            label = "sweepAngle"
        )
        val haloPulse by infinite.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "haloPulse"
        )

        val backdropInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightBlack.copy(alpha = 0.84f))
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = {}
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            // GPU-light vector Canvas backdrop (radial spotlight + expanding particles)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.42f)
                val maxR = size.minDimension * 0.58f
                val burstProgress = progressAnim.value

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.24f),
                            secondaryAccent.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR * haloPulse
                    ),
                    radius = maxR * haloPulse,
                    center = center
                )

                // Rotating spotlight rays
                val radA = (sweepAngle * PI / 180.0).toFloat()
                val radB = ((sweepAngle + 90f) * PI / 180.0).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.28f), Color.Transparent),
                        start = Offset(center.x - cos(radA) * maxR, center.y - sin(radA) * maxR),
                        end = Offset(center.x + cos(radA) * maxR, center.y + sin(radA) * maxR)
                    ),
                    start = Offset(center.x - cos(radA) * maxR, center.y - sin(radA) * maxR),
                    end = Offset(center.x + cos(radA) * maxR, center.y + sin(radA) * maxR),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, secondaryAccent.copy(alpha = 0.20f), Color.Transparent),
                        start = Offset(center.x - cos(radB) * maxR * 0.85f, center.y - sin(radB) * maxR * 0.85f),
                        end = Offset(center.x + cos(radB) * maxR * 0.85f, center.y + sin(radB) * maxR * 0.85f)
                    ),
                    start = Offset(center.x - cos(radB) * maxR * 0.85f, center.y - sin(radB) * maxR * 0.85f),
                    end = Offset(center.x + cos(radB) * maxR * 0.85f, center.y + sin(radB) * maxR * 0.85f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Expanding particles (strongest in first 65% of scene)
                val particleAlpha = (1f - burstProgress).coerceIn(0f, 1f) * 0.85f
                if (particleAlpha > 0.02f) {
                    val travelDist = burstProgress * maxR * 0.95f
                    for (s in sparks) {
                        val rDist = travelDist * s.speedFactor
                        val px = center.x + cos(s.angleRad) * rDist
                        val py = center.y + sin(s.angleRad) * rDist
                        drawCircle(
                            color = (if (s.isGold) MetallicGoldBright else accent).copy(alpha = particleAlpha),
                            radius = s.radiusDp.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = event,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240))) togetherWith
                        fadeOut(tween(180))
                },
                label = "cinematicCard"
            ) { currentEvent ->
                GlassPanel(
                    accentColor = accent,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .testTag("cinematic_overlay_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val badgeLabel = when (currentEvent) {
                            is CinematicEvent.BusinessOpening -> "GRAND OPENING CEREMONY"
                            is CinematicEvent.HqTransformation -> "HEADQUARTERS TRANSFORMATION"
                            is CinematicEvent.AchievementUnlocked -> "EXECUTIVE MILESTONE UNLOCKED"
                        }
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        val emblemIcon = when (currentEvent) {
                            is CinematicEvent.BusinessOpening -> Icons.Rounded.Storefront
                            is CinematicEvent.HqTransformation -> Icons.Rounded.Apartment
                            is CinematicEvent.AchievementUnlocked -> Icons.Rounded.EmojiEvents
                        }

                        Box(
                            modifier = Modifier
                                .scale(emblemScale.value * haloPulse)
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(accent.copy(alpha = 0.34f), DeepNavy)
                                    )
                                )
                                .border(2.dp, accent.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = emblemIcon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        when (currentEvent) {
                            is CinematicEvent.BusinessOpening -> {
                                Text(
                                    text = currentEvent.businessName,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PlatinumWhite,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${currentEvent.industry.displayName} • ${currentEvent.plotName}, ${currentEvent.cityName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanHighlight,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MetricPill(
                                        label = "INVESTED",
                                        value = formatCurrency(currentEvent.capitalInvested, compact = true),
                                        accent = MetallicGoldBright,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MetricPill(
                                        label = "PROJECTED REV",
                                        value = "${formatCurrency(currentEvent.revenuePerHour, compact = true)}/hr",
                                        accent = ProfitEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            is CinematicEvent.HqTransformation -> {
                                Text(
                                    text = "Tier ${currentEvent.newTierLevel}: ${currentEvent.newTierTitle}",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PlatinumWhite,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = currentEvent.oldTierTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EmpireTheme.colors.mutedText
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MetallicGoldBright,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = currentEvent.newSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MetallicGoldBright
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                MetricPill(
                                    label = "EMPIRE REVENUE MULTIPLIER",
                                    value = "+${currentEvent.revenueBonusPct}% Global Output",
                                    accent = ProfitEmerald,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (currentEvent.unlockedWings.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        currentEvent.unlockedWings.take(3).forEach { wing ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = ProfitEmerald,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Unlocked $wing",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = PlatinumWhite
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            is CinematicEvent.AchievementUnlocked -> {
                                Text(
                                    text = currentEvent.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PlatinumWhite,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = currentEvent.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmpireTheme.colors.silverText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MetricPill(
                                        label = "CASH BONUS",
                                        value = "+${formatCurrency(currentEvent.rewardCash, compact = true)}",
                                        accent = ProfitEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MetricPill(
                                        label = "GOLD REWARD",
                                        value = "+${currentEvent.rewardGold} Gold",
                                        accent = MetallicGoldBright,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { (1f - progressAnim.value).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = accent,
                            trackColor = Color(0xFF1A2844)
                        )
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasQueuedMore) {
                                TextButton(
                                    onClick = onSkipAll,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cinematic_skip_button")
                                ) {
                                    Text("Skip All", color = EmpireTheme.colors.mutedText)
                                }
                            }
                            EmpirePrimaryButton(
                                text = if (hasQueuedMore) "Next Scene" else "Continue",
                                goldStyle = currentEvent !is CinematicEvent.BusinessOpening,
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cinematic_continue_button")
                            )
                        }
                    }
                }
            }
        }
    }
}
