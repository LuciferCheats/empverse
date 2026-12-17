package com.example.features.business

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.models.BusinessBlueprint
import com.example.core.models.EmpireGameState
import com.example.core.models.IndustryType
import com.example.core.models.OwnedBusiness
import com.example.game.EmpireCatalog
import com.example.game.EmpireEconomyEngine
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
import kotlin.math.roundToInt

private fun industryIcon(industry: IndustryType): ImageVector = when (industry) {
    IndustryType.RETAIL -> Icons.Rounded.Storefront
    IndustryType.FOOD_HOSPITALITY -> Icons.Rounded.LocalCafe
    IndustryType.TECHNOLOGY -> Icons.Rounded.Computer
    IndustryType.LOGISTICS -> Icons.Rounded.LocalShipping
    IndustryType.REAL_ESTATE -> Icons.Rounded.Apartment
    IndustryType.MANUFACTURING -> Icons.Rounded.PrecisionManufacturing
    IndustryType.FINANCE -> Icons.Rounded.AccountBalance
    IndustryType.AVIATION -> Icons.Rounded.Flight
    IndustryType.ENERGY -> Icons.Rounded.Bolt
    IndustryType.LUXURY -> Icons.Rounded.Diamond
}

@Composable
fun BusinessesScreen(
    gameState: EmpireGameState,
    selectedBusinessId: String?,
    onSelectBusiness: (String?) -> Unit,
    onEstablishBusiness: (BusinessBlueprint, String, String) -> Unit,
    onUpgradeBusiness: (String) -> Unit,
    onRestockBusiness: (String) -> Unit,
    onSetPriceMultiplier: (String, Double) -> Unit,
    onToggle24Hours: (String) -> Unit,
    onSellBusiness: (String) -> Unit
) {
    val activeBiz = gameState.businesses.firstOrNull { it.id == selectedBusinessId }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
        AnimatedContent(
            targetState = activeBiz,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "businessDetailTransition"
        ) { biz ->
            if (biz != null) {
                BusinessManagementDetailView(
                    business = biz,
                    gameState = gameState,
                    onBack = { onSelectBusiness(null) },
                    onUpgrade = { onUpgradeBusiness(biz.id) },
                    onRestock = { onRestockBusiness(biz.id) },
                    onPriceChange = { onSetPriceMultiplier(biz.id, it) },
                    onToggle24h = { onToggle24Hours(biz.id) },
                    onSell = {
                        onSellBusiness(biz.id)
                        onSelectBusiness(null)
                    }
                )
            } else {
                BusinessPortfolioAndCatalog(
                    gameState = gameState,
                    onSelectBusiness = onSelectBusiness,
                    onEstablishBusiness = onEstablishBusiness
                )
            }
        }
    }
}

@Composable
private fun BusinessPortfolioAndCatalog(
    gameState: EmpireGameState,
    onSelectBusiness: (String?) -> Unit,
    onEstablishBusiness: (BusinessBlueprint, String, String) -> Unit
) {
    var selectedIndustry by remember { mutableStateOf<IndustryType?>(null) }
    var blueprintToBuild by remember { mutableStateOf<BusinessBlueprint?>(null) }

    val activeCity = EmpireCatalog.cities.firstOrNull { it.id == gameState.activeCityId }
        ?: EmpireCatalog.cities.first()

    val filteredBlueprints = EmpireCatalog.businessBlueprints.filter {
        selectedIndustry == null || it.industry == selectedIndustry
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (gameState.businesses.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Owned Portfolio (${gameState.businesses.size})",
                    subtitle = "Tap any enterprise to tune pricing, stock & upgrades",
                    icon = Icons.Rounded.Storefront,
                    accent = ProfitEmerald
                )
            }
            items(gameState.businesses, key = { it.id }) { biz ->
                val staffCount = gameState.employees.count { it.businessId == biz.id }
                val stockRatio = (biz.inventory.toFloat() / biz.maxInventory.coerceAtLeast(1)).coerceIn(0f, 1f)
                val accent = if (biz.netProfitPerHour >= 0) ProfitEmerald else EmpireTheme.colors.loss
                GlassPanel(
                    accentColor = accent.copy(alpha = 0.5f),
                    onClick = { onSelectBusiness(biz.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(industryIcon(biz.industry), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(biz.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                                Text(
                                    "${biz.industry.displayName} • Lv.${biz.level} • Staff $staffCount",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanHighlight
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${formatCurrency(biz.netProfitPerHour)}/hr",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Text("Sat ${biz.customerSatisfaction}%", style = MaterialTheme.typography.labelSmall, color = MetallicGoldBright)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { stockRatio },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = if (stockRatio > 0.2f) CyanHighlight else EmpireTheme.colors.warning,
                        trackColor = Color(0xFF1A2844)
                    )
                    Spacer(Modifier.height(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Inventory: ${biz.inventory}/${biz.maxInventory}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmpireTheme.colors.mutedText
                        )
                        Text(
                            text = if (biz.open24Hours) "24H OPS ACTIVE" else "Standard Hours",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (biz.open24Hours) CyanHighlight else EmpireTheme.colors.mutedText
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Establish Venture (${activeCity.name})",
                subtitle = "Select an industry vertical to expand your conglomerate",
                icon = Icons.Rounded.AddBusiness,
                accent = MetallicGoldBright
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedIndustry == null,
                    onClick = { selectedIndustry = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanHighlight.copy(alpha = 0.22f),
                        selectedLabelColor = CyanHighlight
                    )
                )
                IndustryType.entries.forEach { ind ->
                    FilterChip(
                        selected = selectedIndustry == ind,
                        onClick = { selectedIndustry = ind },
                        label = { Text(ind.shortCode) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanHighlight.copy(alpha = 0.22f),
                            selectedLabelColor = CyanHighlight
                        )
                    )
                }
            }
        }

        val firstAvailablePlot = EmpireCatalog.dubaiPlots.firstOrNull { p ->
            gameState.businesses.none { it.plotId == p.id && it.cityId == activeCity.id }
        }

        items(filteredBlueprints, key = { it.typeId }) { bp ->
            val totalCost = EmpireEconomyEngine.businessLaunchCost(bp, activeCity, firstAvailablePlot)
            val estCityRevenue = bp.baseRevenuePerHour * (activeCity.demandMultipliers[bp.industry] ?: 1.0)
            val levelUnlocked = gameState.level >= bp.requiredLevel
            val canAfford = gameState.cash >= totalCost && levelUnlocked
            val isStarter = bp.requiredLevel == 1
            val bpAccent = if (isStarter) MetallicGoldBright else CyanHighlight
            GlassPanel(
                accentColor = if (isStarter) MetallicGoldBright.copy(alpha = 0.55f) else EmpireTheme.colors.glassBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bpAccent.copy(alpha = 0.15f))
                                .border(1.dp, bpAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(industryIcon(bp.industry), contentDescription = null, tint = bpAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(bp.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                            Text(
                                "${bp.industry.displayName} • Risk: ${bp.riskFactor} • Staff ${bp.requiredStaff}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight
                            )
                        }
                    }
                    Surface(
                        color = if (isStarter) Color(0x33E6B84B) else Color(0x2200E5FF),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, bpAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (isStarter) "STARTER" else if (levelUnlocked) "Lv.${bp.requiredLevel}+" else "Unlocks Lv.${bp.requiredLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = bpAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(bp.description, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("CAPITAL", formatCurrency(totalCost, compact = true), MetallicGoldBright, modifier = Modifier.weight(1f))
                    MetricPill("EST REV/HR", formatCurrency(estCityRevenue, compact = true), ProfitEmerald, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                EmpirePrimaryButton(
                    text = if (levelUnlocked) "Launch Business" else "Requires CEO Level ${bp.requiredLevel}",
                    icon = Icons.Rounded.AddBusiness,
                    goldStyle = isStarter,
                    enabled = canAfford,
                    onClick = { blueprintToBuild = bp },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_${bp.typeId}")
                )
            }
        }
    }

    if (blueprintToBuild != null) {
        val bp = blueprintToBuild!!
        var customName by remember(bp) { mutableStateOf("${activeCity.name} ${bp.title}") }
        val availablePlot = EmpireCatalog.dubaiPlots.firstOrNull { p ->
            gameState.businesses.none { it.plotId == p.id && it.cityId == activeCity.id }
        }
        val trafficPct = availablePlot?.let { ((it.pricePremium - 1.0) * 65).roundToInt() } ?: 0
        val launchTotal = EmpireEconomyEngine.businessLaunchCost(bp, activeCity, availablePlot)

        AlertDialog(
            onDismissRequest = { blueprintToBuild = null },
            containerColor = DeepNavy,
            title = { Text("Launch ${bp.title}", color = PlatinumWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (availablePlot != null) {
                            "Plot: ${availablePlot.label} (${availablePlot.district})" +
                                if (trafficPct > 0) " • +$trafficPct% Foot Traffic" else ""
                        } else {
                            "Expansion Zone: ${activeCity.name} Metro"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyanHighlight
                    )
                    Text(
                        text = "Total Launch Cost: ${formatCurrency(launchTotal)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MetallicGoldBright
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it.take(60) },
                        label = { Text("Business Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanHighlight,
                            focusedTextColor = PlatinumWhite,
                            unfocusedTextColor = PlatinumWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEstablishBusiness(bp, customName, availablePlot?.id ?: "plot_metro_${gameState.businesses.size + 1}")
                        blueprintToBuild = null
                    },
                    modifier = Modifier.testTag("confirm_launch_business")
                ) {
                    Text("Confirm & Open", color = MetallicGoldBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { blueprintToBuild = null }) {
                    Text("Cancel", color = EmpireTheme.colors.mutedText)
                }
            }
        )
    }
}

@Composable
private fun BusinessManagementDetailView(
    business: OwnedBusiness,
    gameState: EmpireGameState,
    onBack: () -> Unit,
    onUpgrade: () -> Unit,
    onRestock: () -> Unit,
    onPriceChange: (Double) -> Unit,
    onToggle24h: () -> Unit,
    onSell: () -> Unit
) {
    BackHandler { onBack() }
    var confirmSell by remember { mutableStateOf(false) }
    val staff = gameState.employees.filter { it.businessId == business.id }
    val hqStaff = gameState.employees.filter { it.businessId.isBlank() }
    val blueprint = EmpireCatalog.businessBlueprints.firstOrNull { it.typeId == business.typeId }
    val requiredStaff = blueprint?.requiredStaff ?: 1
    val upgradeCost = EmpireEconomyEngine.businessUpgradeCost(business)
    val restockCost = EmpireEconomyEngine.businessRestockCost(business, blueprint, staff, hqStaff)
    val pricingFeedback = when {
        business.priceMultiplier < 0.90 -> "Volume Discount • High Demand"
        business.priceMultiplier <= 1.15 -> "Balanced Executive Margin"
        business.priceMultiplier <= 1.45 -> "Premium Pricing • Higher Yield"
        else -> "Overpriced • Demand Risk"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("business_detail_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PlatinumWhite)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MetallicGold.copy(alpha = 0.16f))
                    .border(1.dp, MetallicGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(industryIcon(business.industry), contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(business.name, style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
                Text("${business.industry.displayName} • Level ${business.level}", style = MaterialTheme.typography.bodyMedium, color = MetallicGoldBright)
            }
        }

        GlassPanel(accentColor = CyanHighlight.copy(alpha = 0.55f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("REV / HR", formatCurrency(business.revenuePerHour, compact = true), ProfitEmerald, modifier = Modifier.weight(1f))
                MetricPill("EXP / HR", formatCurrency(business.expensePerHour, compact = true), EmpireTheme.colors.loss, modifier = Modifier.weight(1f))
                MetricPill("NET / HR", formatCurrency(business.netProfitPerHour, compact = true), CyanHighlight, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("VALUATION", formatCurrency(business.valuation, compact = true), MetallicGoldBright, modifier = Modifier.weight(1f))
                MetricPill("SATISFACTION", "${business.customerSatisfaction}%", ProfitEmerald, modifier = Modifier.weight(1f))
                MetricPill("STAFF", "${staff.size}/$requiredStaff", CyanHighlight, modifier = Modifier.weight(0.75f))
            }
        }

        GlassPanel(accentColor = MetallicGold.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pricing Strategy (${(business.priceMultiplier * 100).roundToInt()}%)", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                Text(pricingFeedback, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
            }
            Spacer(Modifier.height(4.dp))
            Slider(
                value = business.priceMultiplier.toFloat(),
                onValueChange = { onPriceChange(it.toDouble()) },
                valueRange = 0.65f..1.85f,
                colors = SliderDefaults.colors(thumbColor = MetallicGoldBright, activeTrackColor = CyanHighlight)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("24-Hour Extended Operations", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                    Text("+36% Revenue / +28% Operating Overhead", style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.mutedText)
                }
                Switch(
                    checked = business.open24Hours,
                    onCheckedChange = { onToggle24h() },
                    colors = SwitchDefaults.colors(checkedThumbColor = MidnightBlack, checkedTrackColor = CyanHighlight)
                )
            }
        }

        GlassPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Inventory Supply", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                    Text("${business.inventory} / ${business.maxInventory} units", style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
                }
                OutlinedButton(
                    onClick = onRestock,
                    enabled = restockCost > 0 && gameState.cash >= restockCost,
                    border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("restock_business_button")
                ) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (restockCost <= 0) "Full" else "Restock ${formatCurrency(restockCost, compact = true)}", color = PlatinumWhite)
                }
            }
            Spacer(Modifier.height(12.dp))
            EmpirePrimaryButton(
                text = "Upgrade to Level ${business.level + 1} • ${formatCurrency(upgradeCost, compact = true)}",
                icon = Icons.Rounded.Upgrade,
                goldStyle = true,
                enabled = business.level < 20 && gameState.cash >= upgradeCost,
                onClick = onUpgrade,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upgrade_business_button")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { confirmSell = true },
                border = BorderStroke(1.dp, EmpireTheme.colors.loss.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmpireTheme.colors.loss),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sell_business_button")
            ) {
                Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sell Business (${formatCurrency(business.valuation * 0.90, compact = true)})")
            }
        }
    }

    if (confirmSell) {
        AlertDialog(
            onDismissRequest = { confirmSell = false },
            containerColor = DeepNavy,
            title = { Text("Divest ${business.name}?", color = PlatinumWhite) },
            text = {
                Text(
                    "You will receive ${formatCurrency(business.valuation * 0.90)} and assigned staff will return to Corporate HQ.",
                    color = EmpireTheme.colors.silverText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmSell = false
                    onSell()
                }) {
                    Text("Confirm Sale", color = EmpireTheme.colors.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSell = false }) {
                    Text("Keep Business", color = CyanHighlight)
                }
            }
        )
    }
}
