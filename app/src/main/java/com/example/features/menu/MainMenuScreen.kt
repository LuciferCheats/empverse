package com.example.features.menu

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.graphics.DubaiCity3DView
import com.example.core.models.EmpireGameState
import com.example.core.models.GameSettings
import com.example.ui.components.EmpirePrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.MetricPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald

@Composable
fun MainMenuScreen(
    gameState: EmpireGameState,
    settings: GameSettings,
    onContinueEmpire: () -> Unit,
    onNewGameConfirmed: () -> Unit,
    onOpenMyEmpire: () -> Unit,
    onOpenGlobalMap: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenInstallGuide: () -> Unit = {}
) {
    var showNewGameDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBlack)
    ) {
        // Real-time cinematic 3D Dubai city background
        DubaiCity3DView(
            hqLevel = gameState.hqLevel,
            businesses = gameState.businesses,
            selectedPlotId = null,
            timeOfDay = gameState.timeOfDay,
            graphicsQuality = settings.graphicsQuality,
            cameraSensitivity = settings.cameraSensitivity,
            cinematicOrbit = true,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MidnightBlack.copy(alpha = 0.72f),
                            Color(0x55070C17),
                            MidnightBlack.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Executive Profile Header
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {
                GlassPanel(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = gameState.companyName,
                                style = MaterialTheme.typography.titleLarge,
                                color = PlatinumWhite
                            )
                            Text(
                                text = "${gameState.ceoName} • Lv.${gameState.level} ${gameState.empireRank}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicGold
                            )
                        }
                        Surface(
                            color = Color(0x3300E5FF),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Rep ${gameState.reputation}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PlatinumWhite
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (gameState.xp.toFloat() / gameState.xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                        color = MetallicGoldBright,
                        trackColor = Color(0xFF1A2844)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            label = "NET WORTH",
                            value = formatCurrency(gameState.netWorth, compact = true),
                            accent = MetallicGold,
                            icon = Icons.Rounded.AccountBalance,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "CASH",
                            value = formatCurrency(gameState.cash, compact = true),
                            accent = ProfitEmerald,
                            icon = Icons.Rounded.Apartment,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                        color = PlatinumWhite
                    )
                    Text(
                        text = stringResource(R.string.brand_subtitle),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.4.sp),
                        color = MetallicGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmpireTheme.colors.silverText
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Menu Actions
            GlassPanel(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                EmpirePrimaryButton(
                    text = if (gameState.businesses.isEmpty()) "Enter Dubai Empire" else "Continue Empire",
                    icon = Icons.Rounded.PlayArrow,
                    goldStyle = true,
                    onClick = onContinueEmpire,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_continue_button")
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuTileButton(
                        title = "My Empire",
                        icon = Icons.Rounded.Apartment,
                        accent = CyanHighlight,
                        onClick = onOpenMyEmpire,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_empire_button")
                    )
                    MenuTileButton(
                        title = "Global Map",
                        icon = Icons.Rounded.Public,
                        accent = CyanHighlight,
                        onClick = onOpenGlobalMap,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_map_button")
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuTileButton(
                        title = "Achievements",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = MetallicGold,
                        onClick = onOpenAchievements,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_achievements_button")
                    )
                    MenuTileButton(
                        title = "Leaderboards",
                        icon = Icons.Rounded.Leaderboard,
                        accent = MetallicGold,
                        onClick = onOpenLeaderboards,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_leaderboards_button")
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuTileButton(
                        title = "Settings",
                        icon = Icons.Rounded.Settings,
                        accent = EmpireTheme.colors.silverText,
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_settings_button")
                    )
                    MenuTileButton(
                        title = "About AMBITION",
                        icon = Icons.Rounded.Info,
                        accent = CyanHighlight,
                        onClick = onOpenAbout,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_about_button")
                    )
                }

                Spacer(Modifier.height(10.dp))

                MenuTileButton(
                    title = "Install Without USB (QR & Direct APK)",
                    icon = Icons.Rounded.QrCode2,
                    accent = ProfitEmerald,
                    onClick = onOpenInstallGuide,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_install_button")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showNewGameDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmpireTheme.colors.glassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmpireTheme.colors.silverText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("menu_new_game_button")
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New Game", fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Animated Founder Credit Pill (tapping opens About AMBITION Founder Tribute)
            val menuInfinite = rememberInfiniteTransition(label = "menuFounder")
            val shimmerX by menuInfinite.animateFloat(
                initialValue = -0.3f,
                targetValue = 1.3f,
                animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
                label = "shimmerX"
            )
            val crownPulse by menuInfinite.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.10f,
                animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "crownPulse"
            )
            Surface(
                onClick = onOpenAbout,
                shape = CircleShape,
                color = Color(0xD910192D),
                border = BorderStroke(
                    1.3.dp,
                    Brush.linearGradient(
                        colors = listOf(MetallicGold, CyanHighlight, MetallicGoldBright),
                        start = Offset(shimmerX * 420f - 140f, 0f),
                        end = Offset(shimmerX * 420f + 140f, 40f)
                    )
                ),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .heightIn(min = 48.dp)
                    .testTag("menu_founder_credit")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MetallicGoldBright,
                        modifier = Modifier
                            .size(18.dp)
                            .scale(crownPulse)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "AMBITION  •  Founded by ${stringResource(R.string.founder_name)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            brush = Brush.linearGradient(
                                colors = listOf(MetallicGold, MetallicGoldBright, PlatinumWhite, CyanHighlight, MetallicGold),
                                start = Offset(shimmerX * 450f - 150f, 0f),
                                end = Offset(shimmerX * 450f + 150f, 0f)
                            )
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CyanHighlight,
                        modifier = Modifier
                            .size(15.dp)
                            .scale(crownPulse)
                    )
                }
            }
        }
    }

    if (showNewGameDialog) {
        AlertDialog(
            onDismissRequest = { showNewGameDialog = false },
            containerColor = EmpireTheme.colors.deepNavy,
            title = { Text("Start New Empire?", color = PlatinumWhite) },
            text = {
                Text(
                    "Starting a new game resets your businesses, staff, and cash back to $25,000 in Dubai. This action cannot be undone.",
                    color = EmpireTheme.colors.silverText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNewGameDialog = false
                        onNewGameConfirmed()
                    }
                ) {
                    Text("Reset & Start Fresh", color = EmpireTheme.colors.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGameDialog = false }) {
                    Text("Cancel", color = CyanHighlight)
                }
            }
        )
    }
}

@Composable
private fun MenuTileButton(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
        label = "menuTileScale"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .height(54.dp)
            .scale(scale),
        color = Color(0xD9111D35),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = PlatinumWhite,
                maxLines = 1
            )
        }
    }
}
