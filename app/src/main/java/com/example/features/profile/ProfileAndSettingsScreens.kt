package com.example.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.audio.SoundEffect
import com.example.core.models.EmpireGameState
import com.example.core.models.GameSettings
import com.example.core.models.GraphicsQuality
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutFromCloud
import com.example.game.EmpireCatalog
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.EmpirePrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald
import java.util.Locale

@Composable
fun ProfileScreen(
    gameState: EmpireGameState,
    userEmail: String?,
    cloudSyncStatus: String,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    onSyncNow: () -> Unit,
    onBackToMainMenu: () -> Unit,
    onOpenInstallGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var authNotice by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("profile_list"),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassPanel(accentColor = MetallicGoldBright) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gameState.ceoName, style = MaterialTheme.typography.headlineMedium, color = PlatinumWhite)
                            Text("${gameState.companyName} • ${gameState.empireRank}", style = MaterialTheme.typography.bodyMedium, color = MetallicGoldBright)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = userEmail ?: "Guest Account (Local Save)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(MetallicGold.copy(alpha = 0.28f), CyanHighlight.copy(alpha = 0.08f))
                                    )
                                )
                                .border(
                                    1.5.dp,
                                    Brush.linearGradient(listOf(MetallicGoldBright, CyanHighlight)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = PlatinumWhite, modifier = Modifier.size(34.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (gameState.xp.toFloat() / gameState.xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MetallicGoldBright,
                        trackColor = Color(0xFF1A2844)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Level ${gameState.level} • ${gameState.xp}/${gameState.xpForNextLevel} XP • Rep ${gameState.reputation}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmpireTheme.colors.silverText
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("ACHIEVEMENTS", "${gameState.unlockedAchievements.size}/${EmpireCatalog.achievements.size}", MetallicGoldBright, modifier = Modifier.weight(1f))
                        MetricPill("GOLD", "${gameState.gold}", CyanHighlight, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Account Linking / Cloud Save Card
            item {
                GlassPanel(accentColor = CyanHighlight.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CyanHighlight.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(cloudSyncStatus, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (userEmail == null) {
                        EmpirePrimaryButton(
                            text = "Link Google Account for Cloud Save",
                            icon = Icons.Rounded.AccountCircle,
                            onClick = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { authNotice = "Google account linked & synced!" },
                                    onAuthError = { authNotice = it },
                                    scope = scope
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EmpirePrimaryButton(
                                text = "Sync Cloud Now",
                                onClick = onSyncNow,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { signOutFromCloud(credentialManager, scope) },
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = EmpireTheme.colors.loss, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sign Out", color = EmpireTheme.colors.loss)
                            }
                        }
                    }
                    if (authNotice != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(authNotice ?: "", style = MaterialTheme.typography.bodyMedium, color = ProfitEmerald)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileActionCard("Achievements", Icons.Rounded.EmojiEvents, MetallicGoldBright, onOpenAchievements, Modifier.weight(1f).testTag("profile_achievements_card"))
                    ProfileActionCard("Leaderboards", Icons.Rounded.Leaderboard, CyanHighlight, onOpenLeaderboards, Modifier.weight(1f).testTag("profile_leaderboards_card"))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileActionCard("Settings", Icons.Rounded.Settings, PlatinumWhite, onOpenSettings, Modifier.weight(1f).testTag("profile_settings_card"))
                    ProfileActionCard("About AMBITION", Icons.Rounded.Info, CyanHighlight, onOpenAbout, Modifier.weight(1f).testTag("profile_about_card"))
                }
            }

            item {
                ProfileActionCard(
                    title = "Install Without USB (QR & APK)",
                    icon = Icons.Rounded.QrCode2,
                    accent = ProfitEmerald,
                    onClick = onOpenInstallGuide,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_install_card")
                )
            }

            item {
                OutlinedButton(
                    onClick = onBackToMainMenu,
                    border = BorderStroke(1.dp, EmpireTheme.colors.glassBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Return to Main Menu", color = EmpireTheme.colors.silverText)
                }
            }

            item {
                SectionHeader(
                    title = "Executive Feed",
                    subtitle = "Recent milestones & market alerts",
                    icon = Icons.Rounded.Notifications,
                    accent = CyanHighlight
                )
            }
            items(gameState.notifications.take(8), key = { it.id }) { n ->
                val accent = if (n.positive) ProfitEmerald else EmpireTheme.colors.warning
                GlassPanel(contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(n.title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                            Text(n.message, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.mutedText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(onClick = onClick, accentColor = accent.copy(alpha = 0.4f), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.15f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = EmpireTheme.colors.mutedText, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
    }
}

@Composable
fun AchievementsScreen(
    gameState: EmpireGameState,
    onBack: () -> Unit
) {
    val total = EmpireCatalog.achievements.size.coerceAtLeast(1)
    val unlockedCount = gameState.unlockedAchievements.size

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop(primaryGlow = MetallicGold)
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).statusBarsPadding().navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("achievements_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PlatinumWhite)
                }
                Text("Achievements", style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    GlassPanel(accentColor = MetallicGoldBright) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("EMPIRE MILESTONES", style = MaterialTheme.typography.labelSmall, color = MetallicGoldBright)
                                Text("$unlockedCount of $total Unlocked", style = MaterialTheme.typography.headlineMedium, color = PlatinumWhite)
                            }
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (unlockedCount.toFloat() / total).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = MetallicGoldBright,
                            trackColor = Color(0xFF1A2844)
                        )
                    }
                }
                items(EmpireCatalog.achievements, key = { it.id }) { ach ->
                    val unlocked = gameState.unlockedAchievements.contains(ach.id)
                    val accent = if (unlocked) MetallicGoldBright else EmpireTheme.colors.mutedText
                    GlassPanel(accentColor = if (unlocked) MetallicGoldBright else EmpireTheme.colors.glassBorder) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (unlocked) ProfitEmerald else accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(ach.title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                    Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (unlocked) "UNLOCKED" else "+${formatCurrency(ach.rewardCash, compact = true)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (unlocked) ProfitEmerald else MetallicGoldBright
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardsScreen(
    gameState: EmpireGameState,
    onBack: () -> Unit
) {
    val entries = remember(gameState.netWorth, gameState.companyName, gameState.competitors) {
        val rivals = gameState.competitors.map { it.name to (it.capital * 1.4) }
        (rivals + (gameState.companyName to gameState.netWorth)).sortedByDescending { it.second }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop(primaryGlow = CyanHighlight)
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).statusBarsPadding().navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("leaderboards_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PlatinumWhite)
                }
                Text("Global Conglomerate Rankings", style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(entries.withIndex().toList(), key = { it.index }) { (idx, pair) ->
                    val isPlayer = pair.first == gameState.companyName
                    val medalColor = when (idx) {
                        0 -> MetallicGoldBright
                        1 -> Color(0xFFD5DEE9)
                        2 -> Color(0xFFCD7F32)
                        else -> CyanHighlight
                    }
                    GlassPanel(accentColor = if (isPlayer) MetallicGoldBright else medalColor.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(medalColor.copy(alpha = 0.16f))
                                        .border(1.dp, medalColor.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (idx == 0) {
                                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = medalColor, modifier = Modifier.size(18.dp))
                                    } else {
                                        Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, color = medalColor)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = pair.first,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPlayer) MetallicGoldBright else PlatinumWhite
                                    )
                                    if (isPlayer) {
                                        Text("Your Conglomerate", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                                    }
                                }
                            }
                            Text(formatCurrency(pair.second, compact = true), style = MaterialTheme.typography.labelMedium, color = CyanHighlight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    userEmail: String?,
    cloudSyncStatus: String,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSetQuality: (GraphicsQuality) -> Unit,
    onTestAudio: (SoundEffect) -> Unit = {},
    onResetGame: () -> Unit,
    onDeleteCloudAccount: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLegal: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenInstallGuide: () -> Unit = {}
) {
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDeleteCloud by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PlatinumWhite)
                }
                Text("Settings", style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassPanel(accentColor = MetallicGold.copy(alpha = 0.4f)) {
                    SectionHeader(
                        title = "Audio & Soundscape Mixer",
                        subtitle = "Independent channel controls with smooth crossfades",
                        icon = Icons.Rounded.GraphicEq,
                        accent = MetallicGoldBright
                    )
                    Spacer(Modifier.height(12.dp))

                    AudioChannelSlider(
                        label = "Master Volume",
                        value = settings.masterVolume,
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        accent = PlatinumWhite,
                        testTag = "slider_master_volume",
                        onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                    )
                    AudioChannelSlider(
                        label = "Background Music",
                        value = settings.musicVolume,
                        icon = Icons.Rounded.MusicNote,
                        accent = MetallicGoldBright,
                        testTag = "slider_music_volume",
                        onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                    )
                    AudioChannelSlider(
                        label = "City Ambience",
                        value = settings.cityAmbienceVolume,
                        icon = Icons.Rounded.LocationCity,
                        accent = CyanHighlight,
                        testTag = "slider_city_ambience_volume",
                        onValueChange = { v -> onUpdateSettings { it.copy(cityAmbienceVolume = v) } }
                    )
                    AudioChannelSlider(
                        label = "Business Ambience",
                        value = settings.businessAmbienceVolume,
                        icon = Icons.Rounded.Storefront,
                        accent = ProfitEmerald,
                        testTag = "slider_business_ambience_volume",
                        onValueChange = { v -> onUpdateSettings { it.copy(businessAmbienceVolume = v) } }
                    )
                    AudioChannelSlider(
                        label = "Interface & Achievement SFX",
                        value = settings.sfxVolume,
                        icon = Icons.Rounded.TouchApp,
                        accent = CyanHighlight,
                        testTag = "slider_sfx_volume",
                        onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                    )
                    AudioChannelSlider(
                        label = "Cinematic Sound Effects",
                        value = settings.cinematicVolume,
                        icon = Icons.Rounded.Movie,
                        accent = MetallicGoldBright,
                        testTag = "slider_cinematic_volume",
                        onValueChange = { v -> onUpdateSettings { it.copy(cinematicVolume = v) } }
                    )

                    Spacer(Modifier.height(6.dp))
                    Text("Preview Sound Effects", style = MaterialTheme.typography.labelSmall, color = EmpireTheme.colors.mutedText)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AudioPreviewButton(
                            label = "UI Chime",
                            accent = CyanHighlight,
                            onClick = { onTestAudio(SoundEffect.PURCHASE_SUCCESS) },
                            modifier = Modifier.weight(1f).testTag("preview_ui_sfx")
                        )
                        AudioPreviewButton(
                            label = "Achievement",
                            accent = ProfitEmerald,
                            onClick = { onTestAudio(SoundEffect.ACHIEVEMENT) },
                            modifier = Modifier.weight(1f).testTag("preview_achievement_sfx")
                        )
                        AudioPreviewButton(
                            label = "Cinematic",
                            accent = MetallicGoldBright,
                            onClick = { onTestAudio(SoundEffect.CINEMATIC_HQ_TRANSFORM) },
                            modifier = Modifier.weight(1f).testTag("preview_cinematic_sfx")
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    SettingsToggle("Mute All Audio", settings.isMuted, "toggle_mute_all") { m -> onUpdateSettings { it.copy(isMuted = m) } }
                    SettingsToggle("Haptic Vibration", settings.vibrationEnabled, "toggle_vibration") { v -> onUpdateSettings { it.copy(vibrationEnabled = v) } }
                    SettingsToggle("Executive Notifications", settings.notificationsEnabled, "toggle_notifications") { n -> onUpdateSettings { it.copy(notificationsEnabled = n) } }
                }

                GlassPanel {
                    SectionHeader(
                        title = "3D Graphics & Controls",
                        icon = Icons.Rounded.Tune,
                        accent = CyanHighlight
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.graphicsQuality == q,
                                onClick = { onSetQuality(q) },
                                label = { Text(q.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanHighlight.copy(alpha = 0.22f),
                                    selectedLabelColor = CyanHighlight
                                )
                            )
                        }
                    }
                    SettingsToggle("60 FPS Target Frame Rate", settings.targetSixtyFps) { f -> onUpdateSettings { it.copy(targetSixtyFps = f) } }
                    Text("Camera Sensitivity (${String.format(Locale.US, "%.1fx", settings.cameraSensitivity)})", color = PlatinumWhite)
                    Slider(
                        value = settings.cameraSensitivity,
                        onValueChange = { s -> onUpdateSettings { it.copy(cameraSensitivity = s) } },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = CyanHighlight, activeTrackColor = CyanHighlight)
                    )
                }

                GlassPanel {
                    SectionHeader(
                        title = "Account, Legal & Studio",
                        icon = Icons.Rounded.Info,
                        accent = PlatinumWhite
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Cloud Status: $cloudSyncStatus", style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
                    Text("Language: ${settings.language}", style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.mutedText)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenLegal(true) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Privacy Policy", color = PlatinumWhite)
                        }
                        OutlinedButton(onClick = { onOpenLegal(false) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Terms", color = PlatinumWhite)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenInstallGuide,
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanHighlight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_install_guide_button")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Install Without USB (QR & Direct APK)", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    EmpirePrimaryButton(
                        text = "About AMBITION",
                        icon = Icons.Rounded.Info,
                        goldStyle = true,
                        onClick = onOpenAbout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_about_button")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        border = BorderStroke(1.dp, EmpireTheme.colors.loss.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmpireTheme.colors.loss),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reset_button")
                    ) {
                        Text("Reset Empire Progress")
                    }
                    if (userEmail != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { confirmDeleteCloud = true },
                            border = BorderStroke(1.dp, EmpireTheme.colors.loss.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmpireTheme.colors.loss),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Cloud Account Data")
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = DeepNavy,
            title = { Text("Reset Entire Empire?", color = PlatinumWhite) },
            text = { Text("All businesses, employees, and capital will reset to $25,000.", color = EmpireTheme.colors.silverText) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onResetGame()
                }) { Text("Confirm Reset", color = EmpireTheme.colors.loss) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = CyanHighlight) }
            }
        )
    }

    if (confirmDeleteCloud) {
        AlertDialog(
            onDismissRequest = { confirmDeleteCloud = false },
            containerColor = DeepNavy,
            title = { Text("Delete Cloud Save Data?", color = PlatinumWhite) },
            text = { Text("This permanently deletes your synced Firebase cloud save and signs you out.", color = EmpireTheme.colors.silverText) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteCloud = false
                    onDeleteCloudAccount()
                }) { Text("Delete Forever", color = EmpireTheme.colors.loss) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCloud = false }) { Text("Cancel", color = CyanHighlight) }
            }
        )
    }
}

@Composable
private fun AudioChannelSlider(
    label: String,
    value: Float,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium, color = PlatinumWhite)
            }
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AudioPreviewButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = PlatinumWhite, maxLines = 1)
        }
    }
}

@Composable
private fun SettingsToggle(
    label: String,
    checked: Boolean,
    testTag: String = "",
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = PlatinumWhite)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MidnightBlack, checkedTrackColor = CyanHighlight),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}
