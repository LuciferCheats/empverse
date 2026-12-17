package com.example.features.finance

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.graphics.GlobalEarth3DView
import com.example.core.models.CityConfig
import com.example.core.models.CompetitorCompany
import com.example.core.models.EmpireGameState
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
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald

@Composable
fun FinanceAndWorldScreen(
    gameState: EmpireGameState,
    initialSubTab: Int = 0,
    navNonce: Int = 0,
    onBuyInvestment: (String) -> Unit,
    onSellInvestment: (String) -> Unit,
    onTakeLoan: (String) -> Unit,
    onRepayLoan: (Double) -> Unit,
    onPurchaseProperty: (String) -> Unit,
    onPurchaseLuxury: (String) -> Unit,
    onConvertGold: () -> Unit,
    onAcquireCompetitor: (String) -> Unit,
    onSelectOrUnlockCity: (CityConfig) -> Unit
) {
    var subTab by remember(initialSubTab, navNonce) { mutableIntStateOf(initialSubTab) }
    val tabs = listOf("Overview", "Invest & Loans", "Properties & Luxury", "Rivals & M&A", "Global Map")

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(
                selectedTabIndex = subTab,
                containerColor = Color(0xEB0A1120),
                contentColor = CyanHighlight,
                edgePadding = 12.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[subTab]),
                        height = 2.5.dp,
                        color = CyanHighlight
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (subTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            AnimatedContent(
                targetState = subTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "financeSubTab"
            ) { activeSubTab ->
                when (activeSubTab) {
                    0 -> FinancialOverviewTab(gameState, onConvertGold)
                    1 -> InvestmentsAndLoansTab(gameState, onBuyInvestment, onSellInvestment, onTakeLoan, onRepayLoan)
                    2 -> PropertiesAndLuxuryTab(gameState, onPurchaseProperty, onPurchaseLuxury)
                    3 -> CompetitorsAndAcquisitionsTab(gameState, onAcquireCompetitor)
                    else -> GlobalMapTab(gameState, onSelectOrUnlockCity)
                }
            }
        }
    }
}

@Composable
private fun FinancialOverviewTab(
    gameState: EmpireGameState,
    onConvertGold: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassPanel(accentColor = MetallicGoldBright.copy(alpha = 0.55f)) {
                Text("CORPORATE BALANCE SHEET", style = MaterialTheme.typography.labelSmall, color = MetallicGoldBright)
                Spacer(Modifier.height(6.dp))
                Text(formatCurrency(gameState.netWorth), style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                Spacer(Modifier.height(10.dp))
                RevenueSparklineChart(points = gameState.cashHistory, modifier = Modifier.fillMaxWidth().height(70.dp))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("TOTAL ASSETS", formatCurrency(gameState.totalAssets, compact = true), ProfitEmerald, modifier = Modifier.weight(1f))
                    MetricPill("LIABILITIES", formatCurrency(gameState.loanBalance, compact = true), EmpireTheme.colors.loss, modifier = Modifier.weight(1f))
                    MetricPill("BIZ VALUE", formatCurrency(gameState.businessValuationTotal, compact = true), CyanHighlight, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            GlassPanel(accentColor = MetallicGold.copy(alpha = 0.45f)) {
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
                                .background(MetallicGold.copy(alpha = 0.16f))
                                .border(1.dp, MetallicGold.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Treasury Gold Vault", style = MaterialTheme.typography.titleMedium, color = MetallicGoldBright)
                            Text("${gameState.gold} Gold • Instant liquidity exchange", style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                        }
                    }
                    OutlinedButton(
                        onClick = onConvertGold,
                        enabled = gameState.gold >= 25,
                        border = BorderStroke(1.dp, MetallicGoldBright.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("convert_gold_button")
                    ) {
                        Text("25G → $15K", color = MetallicGoldBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Financial Ledger",
                subtitle = "Real-time capital inflows & operating outlays",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                accent = CyanHighlight
            )
        }
        if (gameState.transactions.isEmpty()) {
            item {
                AnimatedEmptyState(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Ledger Ready",
                    subtitle = "Launch a business or invest capital to record your first executive financial entries.",
                    accent = CyanHighlight
                )
            }
        } else {
            items(gameState.transactions.take(20), key = { it.id }) { tx ->
                val txAccent = if (tx.income) ProfitEmerald else EmpireTheme.colors.loss
                GlassPanel(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(txAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.income) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = txAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(tx.title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                Text("${tx.category} • ${tx.cityId.uppercase()}", style = MaterialTheme.typography.labelSmall, color = EmpireTheme.colors.mutedText)
                            }
                        }
                        Text(
                            text = (if (tx.income) "+" else "-") + formatCurrency(tx.amount, compact = true),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = txAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvestmentsAndLoansTab(
    gameState: EmpireGameState,
    onBuyInvestment: (String) -> Unit,
    onSellInvestment: (String) -> Unit,
    onTakeLoan: (String) -> Unit,
    onRepayLoan: (Double) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Capital Markets & ETFs",
                subtitle = "Diversify cash reserves into institutional funds",
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                accent = ProfitEmerald
            )
        }
        items(EmpireCatalog.investments, key = { it.id }) { inst ->
            val holding = gameState.investments.firstOrNull { it.instrumentId == inst.id }
            val livePrice = EmpireEconomyEngine.investmentCurrentPrice(gameState, inst)
            val packCost = livePrice * 5
            val unrealizedPnl = if (holding != null && holding.shares > 0) {
                (livePrice - holding.avgBuyPrice) * holding.shares
            } else 0.0
            val pnlColor = if (unrealizedPnl >= 0.0) ProfitEmerald else EmpireTheme.colors.loss
            GlassPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = CyanHighlight.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = inst.ticker,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanHighlight,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(inst.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${inst.sector} • Yield +${inst.expectedYieldPct}% • Risk ${inst.volatility}", style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, tint = ProfitEmerald)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("LIVE PRICE", formatCurrency(livePrice), MetallicGoldBright, modifier = Modifier.weight(1f))
                    MetricPill("OWNED", "${holding?.shares ?: 0} sh", CyanHighlight, modifier = Modifier.weight(0.9f))
                    if (holding != null && holding.shares > 0) {
                        val prefix = if (unrealizedPnl >= 0.0) "+" else ""
                        MetricPill("P&L", "$prefix${formatCurrency(unrealizedPnl, compact = true)}", pnlColor, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmpirePrimaryButton(
                        text = "Buy 5 (${formatCurrency(packCost, compact = true)})",
                        enabled = gameState.cash >= packCost,
                        onClick = { onBuyInvestment(inst.id) },
                        modifier = Modifier.weight(1f)
                    )
                    if (holding != null && holding.shares > 0) {
                        OutlinedButton(
                            onClick = { onSellInvestment(inst.id) },
                            border = BorderStroke(1.dp, pnlColor.copy(alpha = 0.55f)),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Sell All", color = pnlColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader(
                title = "Corporate Credit & Loans",
                subtitle = "Leverage institutional credit lines for rapid scale",
                icon = Icons.Rounded.AccountBalance,
                accent = MetallicGold
            )
            if (gameState.loanBalance > 0) {
                Spacer(Modifier.height(10.dp))
                GlassPanel(accentColor = EmpireTheme.colors.loss.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OUTSTANDING DEBT", style = MaterialTheme.typography.labelSmall, color = EmpireTheme.colors.loss)
                            Text(formatCurrency(gameState.loanBalance), style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
                            Text(
                                text = "Interest Drain: ${formatCurrency(gameState.hourlyLoanInterest)}/hr",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmpireTheme.colors.mutedText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onRepayLoan((gameState.loanBalance * 0.25).coerceAtLeast(1000.0).coerceAtMost(gameState.cash)) },
                                enabled = gameState.cash > 0,
                                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("repay_loan_25_button")
                            ) {
                                Text("25%", color = CyanHighlight, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onRepayLoan(gameState.loanBalance.coerceAtMost(gameState.cash)) },
                                enabled = gameState.cash > 0,
                                border = BorderStroke(1.dp, ProfitEmerald.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("repay_loan_all_button")
                            ) {
                                Text("Repay", color = ProfitEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        items(EmpireCatalog.loanOffers, key = { it.id }) { offer ->
            GlassPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(offer.bankName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                        Text("${offer.interestRatePct}% Interest • Min Rep ${offer.minReputation}", style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
                    }
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MetallicGoldBright)
                }
                Spacer(Modifier.height(10.dp))
                EmpirePrimaryButton(
                    text = "Borrow ${formatCurrency(offer.principal, compact = true)}",
                    enabled = gameState.reputation >= offer.minReputation,
                    onClick = { onTakeLoan(offer.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("borrow_${offer.id}")
                )
            }
        }
    }
}

@Composable
private fun PropertiesAndLuxuryTab(
    gameState: EmpireGameState,
    onPurchaseProperty: (String) -> Unit,
    onPurchaseLuxury: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Prime Real Estate",
                subtitle = "Collect passive hourly rental yield across world hubs",
                icon = Icons.Rounded.Apartment,
                accent = CyanHighlight
            )
        }
        items(EmpireCatalog.properties, key = { it.id }) { prop ->
            val owned = gameState.ownedPropertyIds.contains(prop.id)
            GlassPanel(accentColor = if (owned) ProfitEmerald.copy(alpha = 0.55f) else EmpireTheme.colors.glassBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prop.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                        Text("${prop.cityId.uppercase()} • ${prop.category} • +${formatCurrency(prop.rentPerHour)}/hr rent", style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
                    }
                    Icon(Icons.Rounded.Apartment, contentDescription = null, tint = if (owned) ProfitEmerald else MetallicGoldBright)
                }
                Spacer(Modifier.height(10.dp))
                EmpirePrimaryButton(
                    text = if (owned) "Owned • Generating Rent" else "Acquire • ${formatCurrency(prop.purchasePrice, compact = true)}",
                    enabled = !owned && gameState.cash >= prop.purchasePrice,
                    onClick = { onPurchaseProperty(prop.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader(
                title = "Executive Lifestyle",
                subtitle = "Optional prestige milestones & reputation boosts",
                icon = Icons.Rounded.Diamond,
                accent = MetallicGoldBright
            )
        }
        items(EmpireCatalog.lifestyleAssets, key = { it.id }) { item ->
            val owned = gameState.ownedLuxuryIds.contains(item.id)
            GlassPanel(accentColor = MetallicGoldBright.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                        Text("${item.category} • +${item.reputationGain} Reputation", style = MaterialTheme.typography.bodyMedium, color = MetallicGoldBright)
                    }
                    Icon(Icons.Rounded.Diamond, contentDescription = null, tint = CyanHighlight)
                }
                Spacer(Modifier.height(10.dp))
                EmpirePrimaryButton(
                    text = if (owned) "In Collection" else "Acquire • ${formatCurrency(item.price, compact = true)}",
                    goldStyle = !owned,
                    enabled = !owned && gameState.cash >= item.price,
                    onClick = { onPurchaseLuxury(item.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CompetitorsAndAcquisitionsTab(
    gameState: EmpireGameState,
    onAcquireCompetitor: (String) -> Unit
) {
    var compToReview by remember { mutableStateOf<CompetitorCompany?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Global Rivals & M&A",
                subtitle = "Review rival financials and execute strategic buyouts",
                icon = Icons.Rounded.Handshake,
                accent = MetallicGoldBright
            )
        }
        items(gameState.competitors, key = { it.id }) { comp ->
            GlassPanel(accentColor = if (comp.acquired) ProfitEmerald else MetallicGold.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(comp.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PlatinumWhite)
                        Text("${comp.industry.displayName} • ${comp.cityId.uppercase()} • ${comp.strategy}", style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
                    }
                    Text("${comp.marketSharePct}% Share", style = MaterialTheme.typography.labelMedium, color = MetallicGoldBright)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (comp.marketSharePct / 50.0).toFloat().coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = if (comp.acquired) ProfitEmerald else MetallicGoldBright,
                    trackColor = Color(0xFF1A2844)
                )
                Spacer(Modifier.height(10.dp))
                EmpirePrimaryButton(
                    text = if (comp.acquired) "Acquired Subsidiary" else "Negotiate Buyout (${formatCurrency(comp.buyoutPrice, compact = true)})",
                    goldStyle = !comp.acquired,
                    icon = Icons.Rounded.Handshake,
                    enabled = !comp.acquired,
                    onClick = { compToReview = comp },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (compToReview != null) {
        val c = compToReview!!
        AlertDialog(
            onDismissRequest = { compToReview = null },
            containerColor = DeepNavy,
            title = { Text("Acquisition Term Sheet: ${c.name}", color = PlatinumWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("MARKET SHARE", "${c.marketSharePct}%", CyanHighlight, modifier = Modifier.weight(1f))
                        MetricPill("CAPITAL", formatCurrency(c.capital, compact = true), PlatinumWhite, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("ANNUAL PROFIT", formatCurrency(c.annualProfit, compact = true), ProfitEmerald, modifier = Modifier.weight(1f))
                        MetricPill("BUYOUT", formatCurrency(c.buyoutPrice, compact = true), MetallicGoldBright, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAcquireCompetitor(c.id)
                        compToReview = null
                    },
                    enabled = gameState.cash >= c.buyoutPrice
                ) {
                    Text("Execute Takeover", color = MetallicGoldBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { compToReview = null }) {
                    Text("Cancel", color = EmpireTheme.colors.mutedText)
                }
            }
        )
    }
}

@Composable
fun GlobalMapTab(
    gameState: EmpireGameState,
    onSelectOrUnlockCity: (CityConfig) -> Unit
) {
    var focusedCity by remember(gameState.activeCityId) {
        mutableStateOf(EmpireCatalog.cities.firstOrNull { it.id == gameState.activeCityId } ?: EmpireCatalog.cities.first())
    }
    val unlockedSet = remember(gameState.unlockedCities) { gameState.unlockedCities.toSet() }
    val isUnlocked = unlockedSet.contains(focusedCity.id)
    val isActive = gameState.activeCityId == focusedCity.id

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
        ) {
            GlobalEarth3DView(
                unlockedCityIds = unlockedSet,
                activeCityId = gameState.activeCityId,
                focusedCity = focusedCity,
                autoRotate = false,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color(0xBB0A1120),
                shape = CircleShape,
                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.45f)),
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Drag Globe • ${gameState.unlockedCities.size}/6 Global Markets", style = MaterialTheme.typography.labelSmall, color = PlatinumWhite)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GlassPanel(accentColor = MetallicGoldBright) {
                    Text("${focusedCity.name}, ${focusedCity.country}", style = MaterialTheme.typography.titleLarge, color = PlatinumWhite)
                    Text("Specialty: ${focusedCity.specialty}", style = MaterialTheme.typography.bodyMedium, color = CyanHighlight)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Cost Index: ${focusedCity.costMultiplier}x • Unlock Level ${focusedCity.requiredLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MetallicGoldBright
                    )
                    Spacer(Modifier.height(10.dp))
                    EmpirePrimaryButton(
                        text = when {
                            isActive -> "Active Operations Hub"
                            isUnlocked -> "Travel to ${focusedCity.name}"
                            else -> "Expand to ${focusedCity.name} • ${formatCurrency(focusedCity.unlockCost, compact = true)}"
                        },
                        icon = Icons.Rounded.Flight,
                        goldStyle = !isUnlocked,
                        enabled = !isActive && (isUnlocked || (gameState.level >= focusedCity.requiredLevel && gameState.cash >= focusedCity.unlockCost)),
                        onClick = { onSelectOrUnlockCity(focusedCity) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_city_action")
                    )
                }
            }
            items(EmpireCatalog.cities, key = { it.id }) { city ->
                val cityUnlocked = unlockedSet.contains(city.id)
                GlassPanel(
                    onClick = { focusedCity = city },
                    accentColor = if (focusedCity.id == city.id) CyanHighlight else EmpireTheme.colors.glassBorder,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${city.name} (${city.country})", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                            Text(city.specialty, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.mutedText)
                        }
                        Text(
                            text = if (cityUnlocked) "UNLOCKED" else formatCurrency(city.unlockCost, compact = true),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cityUnlocked) ProfitEmerald else MetallicGoldBright
                        )
                    }
                }
            }
        }
    }
}
