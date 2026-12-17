package com.example.features.empire

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.graphics.DubaiCity3DView
import com.example.core.models.BusinessBlueprint
import com.example.core.models.EmpireGameState
import com.example.core.models.Employee
import com.example.core.models.GameSettings
import com.example.core.models.OwnedBusiness
import com.example.game.EmpireCatalog
import com.example.game.EmpireEconomyEngine
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.AnimatedEmptyState
import com.example.ui.components.EmpirePrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.MetricPill
import com.example.ui.components.RevenueSparklineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald

@Composable
fun HomeDashboardScreen(
    gameState: EmpireGameState,
    settings: GameSettings,
    onCollectDividend: () -> Unit,
    onOpenBusinesses: () -> Unit,
    onOpenCity: () -> Unit,
    onOpenEmpireHq: () -> Unit,
    onOpenGlobalMap: () -> Unit,
    onCompleteTutorial: () -> Unit
) {
    val activeCity = EmpireCatalog.cities.firstOrNull { it.id == gameState.activeCityId }
        ?: EmpireCatalog.cities.first()
    val hqTier = EmpireCatalog.headquartersTiers.firstOrNull { it.level == gameState.hqLevel }
        ?: EmpireCatalog.headquartersTiers.first()

    val infinite = rememberInfiniteTransition(label = "liveNetDot")
    val liveAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "liveAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!settings.tutorialCompleted) {
                item {
                    val stepNumber = when {
                        gameState.businesses.isEmpty() -> 1
                        gameState.employees.isEmpty() -> 2
                        else -> 3
                    }
                    val step = when {
                        gameState.businesses.isEmpty() -> "Open your first business (Convenience Store, Cafe, or Tech Startup) in Dubai."
                        gameState.employees.isEmpty() -> "Recruit your first employee in Empire > Recruit to boost productivity."
                        gameState.hqLevel < 2 -> "Grow net profit and upgrade your Headquarters in Empire > HQ."
                        else -> "Tutorial Complete! Expand globally across 6 international cities."
                    }
                    GlassPanel(accentColor = MetallicGoldBright) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MetallicGold.copy(alpha = 0.18f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "STEP $stepNumber OF 3 • ONBOARDING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MetallicGoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            TextButton(
                                onClick = onCompleteTutorial,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dismiss_tutorial_button")
                            ) {
                                Text("Dismiss", color = CyanHighlight)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(text = step, style = MaterialTheme.typography.bodyLarge, color = PlatinumWhite)
                        Spacer(Modifier.height(12.dp))
                        EmpirePrimaryButton(
                            text = if (gameState.businesses.isEmpty()) "Open First Business" else "Manage Empire",
                            goldStyle = true,
                            onClick = { if (gameState.businesses.isEmpty()) onOpenBusinesses() else onOpenEmpireHq() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (gameState.activeEvent != null) {
                item {
                    val evt = gameState.activeEvent
                    val evtAccent = if (evt.positive) ProfitEmerald else EmpireTheme.colors.warning
                    GlassPanel(accentColor = evtAccent) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(evtAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = evtAccent, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(evt.title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                Text(evt.description, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                            }
                        }
                    }
                }
            }

            // Net Worth & Live Cash Flow Hero Card
            item {
                GlassPanel(accentColor = CyanHighlight.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${gameState.companyName.uppercase()} • ${activeCity.name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(gameState.netWorth),
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = PlatinumWhite
                            )
                            Text(
                                text = "${gameState.empireRank} • Lv.${gameState.level}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicGoldBright
                            )
                        }
                        Surface(
                            color = Color(0x331FD68A),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ProfitEmerald.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .alpha(liveAlpha)
                                            .clip(CircleShape)
                                            .background(ProfitEmerald)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("NET / HR", style = MaterialTheme.typography.labelSmall, color = ProfitEmerald)
                                }
                                Text(
                                    text = formatCurrency(gameState.netProfitPerHour, compact = true),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PlatinumWhite
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    RevenueSparklineChart(
                        points = gameState.cashHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            label = "REVENUE/HR",
                            value = formatCurrency(gameState.totalRevenuePerHour, compact = true),
                            accent = ProfitEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "EXPENSE/HR",
                            value = formatCurrency(gameState.totalExpensePerHour, compact = true),
                            accent = EmpireTheme.colors.loss,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "STAFF",
                            value = "${gameState.employees.size}",
                            accent = CyanHighlight,
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    val dividendRemainingMs = EmpireEconomyEngine.dividendCooldownRemainingMs(
                        gameState,
                        gameState.lastActiveTimestampMs
                    )
                    val dividendReady = dividendRemainingMs <= 0L
                    val cooldownSec = (dividendRemainingMs + 999L) / 1000L
                    EmpirePrimaryButton(
                        text = if (dividendReady) "Collect Executive Dividend" else "Dividend Ready in ${cooldownSec}s",
                        icon = Icons.Rounded.AttachMoney,
                        goldStyle = true,
                        enabled = dividendReady,
                        onClick = onCollectDividend,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collect_dividend_button")
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Executive Command",
                    subtitle = "Jump straight into operations & global expansion",
                    icon = Icons.Rounded.Apartment,
                    accent = MetallicGold
                )
            }

            // Quick Command Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CommandTileCard(
                        title = "3D City View",
                        subtitle = "Explore ${activeCity.name}",
                        icon = Icons.Rounded.LocationCity,
                        accent = CyanHighlight,
                        onClick = onOpenCity,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_city_tile")
                    )
                    CommandTileCard(
                        title = "HQ Tier ${hqTier.level}",
                        subtitle = hqTier.title,
                        icon = Icons.Rounded.Apartment,
                        accent = MetallicGoldBright,
                        onClick = onOpenEmpireHq,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CommandTileCard(
                        title = "${gameState.businesses.size} Businesses",
                        subtitle = "Expand & Manage",
                        icon = Icons.Rounded.Storefront,
                        accent = ProfitEmerald,
                        onClick = onOpenBusinesses,
                        modifier = Modifier.weight(1f)
                    )
                    CommandTileCard(
                        title = "${gameState.unlockedCities.size}/6 Cities",
                        subtitle = "Global Markets",
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accent = ElectricBlue,
                        onClick = onOpenGlobalMap,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        onClick = onClick,
        accentColor = accent.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = EmpireTheme.colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite, maxLines = 1)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.mutedText, maxLines = 1)
    }
}

@Composable
fun EmpireHqAndStaffScreen(
    gameState: EmpireGameState,
    onUpgradeHq: () -> Unit,
    onHireCandidate: (Employee, String) -> Unit,
    onRefreshCandidates: () -> Unit,
    onAssignEmployee: (String, String) -> Unit,
    onTrainEmployee: (String) -> Unit,
    onRaiseEmployee: (String) -> Unit,
    onTerminateEmployee: (String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var candidateToAssign by remember { mutableStateOf<Employee?>(null) }
    var employeeToManage by remember { mutableStateOf<Employee?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedSubTab,
                containerColor = Color(0xEB0A1120),
                contentColor = CyanHighlight,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSubTab]),
                        height = 2.5.dp,
                        color = CyanHighlight
                    )
                }
            ) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("Headquarters", fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Medium) }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("Staff (${gameState.employees.size})", fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Medium) }
                )
                Tab(
                    selected = selectedSubTab == 2,
                    onClick = { selectedSubTab = 2 },
                    text = { Text("Recruit (${gameState.candidates.size})", fontWeight = if (selectedSubTab == 2) FontWeight.Bold else FontWeight.Medium) }
                )
            }

            AnimatedContent(
                targetState = selectedSubTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "hqSubTab"
            ) { subTab ->
                when (subTab) {
                    0 -> HeadquartersTabContent(gameState, onUpgradeHq)
                    1 -> StaffRosterTabContent(
                        employees = gameState.employees,
                        businesses = gameState.businesses,
                        onManage = { employeeToManage = it }
                    )
                    else -> RecruitmentTabContent(
                        candidates = gameState.candidates,
                        cash = gameState.cash,
                        onRefresh = onRefreshCandidates,
                        onHireClick = { candidate ->
                            if (gameState.businesses.isEmpty()) {
                                onHireCandidate(candidate, "")
                            } else {
                                candidateToAssign = candidate
                            }
                        }
                    )
                }
            }
        }
    }

    if (candidateToAssign != null) {
        val cand = candidateToAssign!!
        AlertDialog(
            onDismissRequest = { candidateToAssign = null },
            containerColor = DeepNavy,
            title = { Text("Assign ${cand.name}", color = PlatinumWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose where ${cand.role.title} will operate (Signing bonus: ${formatCurrency(cand.salaryPerHour * 4.0)}):",
                        color = EmpireTheme.colors.silverText
                    )
                    OutlinedButton(
                        onClick = {
                            onHireCandidate(cand, "")
                            candidateToAssign = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Corporate Headquarters (Empire-Wide)", color = MetallicGold)
                    }
                    gameState.businesses.forEach { biz ->
                        OutlinedButton(
                            onClick = {
                                onHireCandidate(cand, biz.id)
                                candidateToAssign = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(biz.name, color = CyanHighlight)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { candidateToAssign = null }) {
                    Text("Cancel", color = EmpireTheme.colors.mutedText)
                }
            }
        )
    }

    if (employeeToManage != null) {
        val emp = gameState.employees.firstOrNull { it.id == employeeToManage!!.id }
        if (emp != null) {
            AlertDialog(
                onDismissRequest = { employeeToManage = null },
                containerColor = DeepNavy,
                title = { Text(emp.name, color = PlatinumWhite) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${emp.role.title} • Lv.${emp.level}", color = MetallicGold)
                        Text(
                            "Skill ${emp.skill} • Prod ${emp.productivity} • Exp ${emp.experience} • Sat ${emp.satisfaction}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmpireTheme.colors.silverText
                        )
                        Text(
                            "Salary: ${formatCurrency(emp.salaryPerHour)}/hr",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanHighlight
                        )
                        Spacer(Modifier.height(4.dp))
                        EmpirePrimaryButton(
                            text = if (emp.level >= EmpireEconomyEngine.MAX_EMPLOYEE_LEVEL) "Max Mastery Reached" else "Train (+Skill) • ${formatCurrency(EmpireEconomyEngine.trainingCostFor(emp))}",
                            icon = Icons.Rounded.School,
                            enabled = emp.level < EmpireEconomyEngine.MAX_EMPLOYEE_LEVEL && gameState.cash >= EmpireEconomyEngine.trainingCostFor(emp),
                            onClick = { onTrainEmployee(emp.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { onRaiseEmployee(emp.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Give 12% Raise (+Satisfaction)", color = ProfitEmerald)
                        }
                        Text("Assignment:", style = MaterialTheme.typography.labelSmall, color = EmpireTheme.colors.mutedText)
                        TextButton(onClick = { onAssignEmployee(emp.id, "") }) {
                            Text(
                                text = if (emp.businessId.isBlank()) "✓ Corporate HQ (Empire-Wide)" else "Move to Corporate HQ (Empire-Wide)",
                                color = MetallicGold
                            )
                        }
                        gameState.businesses.forEach { b ->
                            TextButton(onClick = { onAssignEmployee(emp.id, b.id) }) {
                                Text(
                                    text = if (emp.businessId == b.id) "✓ ${b.name}" else "Assign to ${b.name}",
                                    color = CyanHighlight
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { employeeToManage = null }) {
                        Text("Close", color = PlatinumWhite)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        onTerminateEmployee(emp.id)
                        employeeToManage = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = EmpireTheme.colors.loss, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Terminate", color = EmpireTheme.colors.loss)
                    }
                }
            )
        }
    }
}

@Composable
private fun HeadquartersTabContent(
    gameState: EmpireGameState,
    onUpgradeHq: () -> Unit
) {
    val currentTier = EmpireCatalog.headquartersTiers.firstOrNull { it.level == gameState.hqLevel }
        ?: EmpireCatalog.headquartersTiers.first()
    val nextTier = EmpireCatalog.headquartersTiers.firstOrNull { it.level == gameState.hqLevel + 1 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassPanel(accentColor = MetallicGold) {
            Text("CURRENT HEADQUARTERS • TIER ${currentTier.level}/6", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
            Spacer(Modifier.height(6.dp))
            Text(currentTier.title, style = MaterialTheme.typography.headlineLarge, color = PlatinumWhite)
            Text(currentTier.subtitle, style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill("REVENUE BONUS", "+${currentTier.revenueBonusPct}%", ProfitEmerald, modifier = Modifier.weight(1f))
                MetricPill("REPUTATION", "+${currentTier.reputationBonus}", MetallicGold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Text("Active Corporate Wings:", style = MaterialTheme.typography.labelMedium, color = EmpireTheme.colors.silverText)
            Spacer(Modifier.height(6.dp))
            currentTier.departmentsUnlocked.forEach { dept ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 3.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ProfitEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(dept, style = MaterialTheme.typography.bodyMedium, color = PlatinumWhite)
                }
            }
        }

        if (nextTier != null) {
            GlassPanel(accentColor = CyanHighlight) {
                Text("NEXT UPGRADE • TIER ${nextTier.level}", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                Spacer(Modifier.height(4.dp))
                Text(nextTier.title, style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
                Text(nextTier.subtitle, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Unlocks: ${nextTier.departmentsUnlocked.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicGold
                )
                Spacer(Modifier.height(14.dp))
                EmpirePrimaryButton(
                    text = "Upgrade HQ • ${formatCurrency(nextTier.upgradeCost)}",
                    icon = Icons.Rounded.Upgrade,
                    goldStyle = true,
                    enabled = gameState.cash >= nextTier.upgradeCost,
                    onClick = onUpgradeHq,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upgrade_hq_button")
                )
            }
        }

        EmpireCatalog.headquartersTiers.forEach { tier ->
            val unlocked = gameState.hqLevel >= tier.level
            GlassPanel(
                accentColor = if (unlocked) ProfitEmerald.copy(alpha = 0.45f) else EmpireTheme.colors.glassBorder,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tier ${tier.level}: ${tier.title}", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                        Text("+${tier.revenueBonusPct}% Global Revenue", style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.mutedText)
                    }
                    Text(
                        text = if (unlocked) "UNLOCKED" else formatCurrency(tier.upgradeCost, compact = true),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unlocked) ProfitEmerald else MetallicGold
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffRosterTabContent(
    employees: List<Employee>,
    businesses: List<OwnedBusiness>,
    onManage: (Employee) -> Unit
) {
    if (employees.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            AnimatedEmptyState(
                icon = Icons.Rounded.Groups,
                title = "No Employees Yet",
                subtitle = "Switch to the Recruit tab to hire Sales Executives, Accountants, Managers, and C-Suite leaders.",
                accent = CyanHighlight,
                modifier = Modifier.widthIn(max = 420.dp)
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(employees, key = { it.id }) { emp ->
            val assignedName = businesses.firstOrNull { it.id == emp.businessId }?.name ?: "Corporate HQ"
            GlassPanel(onClick = { onManage(emp) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(emp.name, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                        Text("${emp.role.title} • $assignedName", style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
                    }
                    Text(
                        text = "${formatCurrency(emp.salaryPerHour)}/hr",
                        style = MaterialTheme.typography.labelMedium,
                        color = MetallicGold
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { emp.performance / 100f },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = ProfitEmerald,
                    trackColor = Color(0xFF1A2844)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Skill ${emp.skill} • Prod ${emp.productivity} • Sat ${emp.satisfaction}% • Lv.${emp.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmpireTheme.colors.mutedText
                )
            }
        }
    }
}

@Composable
private fun RecruitmentTabContent(
    candidates: List<Employee>,
    cash: Double,
    onRefresh: () -> Unit,
    onHireClick: (Employee) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Executive Talent Market", style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
                TextButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("refresh_candidates_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh", color = CyanHighlight)
                }
            }
        }
        items(candidates, key = { it.id }) { cand ->
            val signingBonus = cand.salaryPerHour * 4.0
            GlassPanel(accentColor = CyanHighlight.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(ElectricBlue.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = CyanHighlight)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(cand.name, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                            Text(cand.role.title, style = MaterialTheme.typography.bodyMedium, color = MetallicGold)
                        }
                    }
                    Text("${formatCurrency(cand.salaryPerHour)}/hr", style = MaterialTheme.typography.labelMedium, color = PlatinumWhite)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Skill ${cand.skill} • Exp ${cand.experience}% • +${(cand.role.revenueBoostPct * 100).toInt()}% Revenue Boost",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmpireTheme.colors.silverText
                )
                Spacer(Modifier.height(10.dp))
                EmpirePrimaryButton(
                    text = "Recruit • ${formatCurrency(signingBonus)} Signing",
                    icon = Icons.Rounded.PersonAdd,
                    enabled = cash >= signingBonus,
                    onClick = { onHireClick(cand) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun DubaiCityExplorerScreen(
    gameState: EmpireGameState,
    settings: GameSettings,
    onSetDayNight: (Float) -> Unit,
    onEstablishBusiness: (BusinessBlueprint, String, String) -> Unit,
    onOpenBusinessDetail: (String) -> Unit,
    onOpenHq: () -> Unit
) {
    var selectedPlotId by remember { mutableStateOf<String?>(null) }
    var tourOrbit by remember { mutableStateOf(false) }
    var resetCameraTrigger by remember { mutableIntStateOf(0) }
    val activeCity = EmpireCatalog.cities.firstOrNull { it.id == gameState.activeCityId }
        ?: EmpireCatalog.cities.first()

    Box(modifier = Modifier.fillMaxSize().background(MidnightBlack)) {
        DubaiCity3DView(
            hqLevel = gameState.hqLevel,
            businesses = gameState.businesses,
            selectedPlotId = selectedPlotId,
            timeOfDay = gameState.timeOfDay,
            graphicsQuality = settings.graphicsQuality,
            cameraSensitivity = settings.cameraSensitivity,
            cinematicOrbit = tourOrbit,
            activeCityId = gameState.activeCityId,
            targetSixtyFps = settings.targetSixtyFps,
            resetCameraTrigger = resetCameraTrigger,
            onPlotTapped = { picked ->
                tourOrbit = false
                selectedPlotId = picked
            },
            modifier = Modifier.fillMaxSize()
        )

        val lightingLabel = when {
            gameState.timeOfDay < 0.35f -> "Daylight"
            gameState.timeOfDay < 0.72f -> "Golden Hour"
            else -> "Night Skyline"
        }

        // Top Control Bar (Time of Day + Active City Badge + Camera Controls)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPanel(
                accentColor = CyanHighlight.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${activeCity.name} 3D • Drag, Pinch, Tap Plots",
                            style = MaterialTheme.typography.labelSmall,
                            color = PlatinumWhite
                        )
                    }
                    Surface(
                        color = MetallicGold.copy(alpha = 0.16f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(lightingLabel, style = MaterialTheme.typography.labelSmall, color = MetallicGoldBright)
                        }
                    }
                }
                Slider(
                    value = gameState.timeOfDay,
                    onValueChange = onSetDayNight,
                    colors = SliderDefaults.colors(thumbColor = MetallicGoldBright, activeTrackColor = CyanHighlight),
                    modifier = Modifier.height(30.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        tourOrbit = !tourOrbit
                        if (tourOrbit) selectedPlotId = null
                    },
                    color = if (tourOrbit) CyanHighlight.copy(alpha = 0.24f) else Color(0xCC0A1222),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (tourOrbit) CyanHighlight else EmpireTheme.colors.glassBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("city_orbit_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (tourOrbit) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (tourOrbit) "Pause orbit tour" else "Start orbit tour",
                            tint = CyanHighlight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (tourOrbit) "Orbiting" else "Tour Orbit",
                            style = MaterialTheme.typography.labelSmall,
                            color = PlatinumWhite
                        )
                    }
                }

                Surface(
                    onClick = {
                        tourOrbit = false
                        selectedPlotId = null
                        resetCameraTrigger++
                    },
                    color = Color(0xCC0A1222),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("city_reset_camera_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Reset camera overview",
                            tint = MetallicGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Reset View",
                            style = MaterialTheme.typography.labelSmall,
                            color = PlatinumWhite
                        )
                    }
                }
            }
        }

        // Bottom Interactive Plot Inspector with smooth slide-up animation
        AnimatedVisibility(
            visible = selectedPlotId != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            if (selectedPlotId != null) {
                val isHq = selectedPlotId == "HQ"
                val plot = EmpireCatalog.dubaiPlots.firstOrNull { it.id == selectedPlotId }
                val existingBiz = gameState.businesses.firstOrNull { it.plotId == selectedPlotId && it.cityId == activeCity.id }

                GlassPanel(accentColor = MetallicGoldBright) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isHq -> "Corporate Headquarters (Tier ${gameState.hqLevel})"
                                    existingBiz != null -> existingBiz.name
                                    plot != null -> plot.label
                                    else -> "Commercial Plot"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = PlatinumWhite
                            )
                            Text(
                                text = when {
                                    isHq -> "Central Command • Tap to manage & upgrade"
                                    existingBiz != null -> "Lv.${existingBiz.level} • Net ${formatCurrency(existingBiz.netProfitPerHour)}/hr"
                                    plot != null -> "${plot.district} • Ready for Development"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicGoldBright
                            )
                        }
                        IconButton(onClick = { selectedPlotId = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close plot panel", tint = PlatinumWhite)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    when {
                        isHq -> {
                            EmpirePrimaryButton(
                                text = "Open Headquarters",
                                icon = Icons.Rounded.Apartment,
                                goldStyle = true,
                                onClick = {
                                    selectedPlotId = null
                                    onOpenHq()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        existingBiz != null -> {
                            EmpirePrimaryButton(
                                text = "Manage Business",
                                icon = Icons.Rounded.Storefront,
                                onClick = {
                                    selectedPlotId = null
                                    onOpenBusinessDetail(existingBiz.id)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        plot != null -> {
                            Text("Quick Build in ${activeCity.name}:", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmpireCatalog.businessBlueprints.take(3).forEach { bp ->
                                    val cost = EmpireEconomyEngine.businessLaunchCost(bp, activeCity, plot)
                                    Surface(
                                        onClick = {
                                            onEstablishBusiness(bp, "${plot.district.split(" ").first()} ${bp.title}", plot.id)
                                            selectedPlotId = null
                                        },
                                        color = Color(0xFF14223D),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("city_plot_build_${bp.typeId}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(bp.title, style = MaterialTheme.typography.labelSmall, color = PlatinumWhite, maxLines = 1)
                                            Text(formatCurrency(cost, compact = true), style = MaterialTheme.typography.labelMedium, color = MetallicGoldBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
