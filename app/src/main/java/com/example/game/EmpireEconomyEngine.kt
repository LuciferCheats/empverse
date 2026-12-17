package com.example.game

import com.example.core.models.AchievementDef
import com.example.core.models.BusinessBlueprint
import com.example.core.models.CityConfig
import com.example.core.models.CityPlot
import com.example.core.models.EconomicEvent
import com.example.core.models.EmpireGameState
import com.example.core.models.Employee
import com.example.core.models.EmployeeRole
import com.example.core.models.InvestmentHolding
import com.example.core.models.InvestmentInstrument
import com.example.core.models.OfflineEarningsSummary
import com.example.core.models.OwnedBusiness
import com.example.core.models.TransactionEntry
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

data class SimulationResult(
    val state: EmpireGameState,
    val succeeded: Boolean,
    val transaction: TransactionEntry? = null,
    val noticeTitle: String? = null,
    val noticeMessage: String? = null,
    val noticePositive: Boolean = true,
    val unlockedAchievements: List<AchievementDef> = emptyList(),
    val leveledUpTo: Int? = null
)

/**
 * Pure deterministic economic simulation engine for EMPIREVERSE.
 * All purchases, upgrades, staffing, payroll, operating expenses, inventory consumption,
 * market pricing, loans, investments, and progression transitions flow through here so live
 * gameplay and automated JVM/Robolectric tests share the exact single source of truth.
 */
object EmpireEconomyEngine {

    const val MAX_OFFLINE_MINUTES = 480L // 8-hour offline cap
    const val MAX_BUSINESS_LEVEL = 20
    const val MAX_EMPLOYEE_LEVEL = 10
    const val DIVIDEND_COOLDOWN_MS = 30_000L

    private val cSuiteRoles = setOf(
        EmployeeRole.GENERAL_MANAGER,
        EmployeeRole.CFO,
        EmployeeRole.COO,
        EmployeeRole.CEO_ADVISOR
    )

    // --- Single Source of Truth Cost & Valuation Helpers ---

    fun businessLaunchCost(
        blueprint: BusinessBlueprint,
        city: CityConfig,
        plot: CityPlot?
    ): Double {
        val plotPremium = plot?.pricePremium ?: 1.0
        return (blueprint.purchasePrice + blueprint.setupCost) * city.costMultiplier * plotPremium
    }

    fun businessUpgradeCost(biz: OwnedBusiness): Double {
        return biz.purchasePrice * (0.45 * biz.level)
    }

    fun businessRestockCost(
        biz: OwnedBusiness,
        blueprint: BusinessBlueprint? = EmpireCatalog.businessBlueprints.firstOrNull { it.typeId == biz.typeId },
        assignedStaff: List<Employee> = emptyList(),
        hqStaff: List<Employee> = emptyList()
    ): Double {
        val unitsNeeded = (biz.maxInventory - biz.inventory).coerceAtLeast(0)
        if (unitsNeeded == 0) return 0.0
        val tierFactor = 1.0 + (((blueprint?.requiredLevel ?: 1) - 1).coerceAtLeast(0) * 0.25)
        val costReduction = computeStaffCostReduction(assignedStaff, hqStaff)
        return unitsNeeded * 12.0 * tierFactor * costReduction
    }

    fun businessSaleProceeds(biz: OwnedBusiness): Double = biz.valuation * 0.90

    fun signingBonusFor(candidate: Employee): Double = candidate.salaryPerHour * 4.0

    fun trainingCostFor(employee: Employee): Double = 1_500.0 * employee.level

    fun investmentCurrentPrice(state: EmpireGameState, instrument: InvestmentInstrument): Double {
        return state.investmentPrices[instrument.id] ?: instrument.unitPrice
    }

    fun dividendCooldownRemainingMs(state: EmpireGameState, nowEpochMs: Long): Long {
        if (state.lastDividendEpochMs <= 0L) return 0L
        val elapsed = (nowEpochMs - state.lastDividendEpochMs).coerceAtLeast(0L)
        return (DIVIDEND_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
    }

    private fun computeStaffCostReduction(
        assignedStaff: List<Employee>,
        hqStaff: List<Employee>
    ): Double {
        val branchRed = assignedStaff.sumOf { emp ->
            emp.role.costReductionPct * (0.80 + emp.skill / 500.0)
        }
        val hqRed = hqStaff.sumOf { emp ->
            val share = if (emp.role in cSuiteRoles) 0.50 else 0.35
            emp.role.costReductionPct * share * (0.80 + emp.skill / 500.0)
        }
        return (1.0 - branchRed - hqRed).coerceIn(0.60, 1.0)
    }

    // --- Core Revenue / Expense / Valuation Simulation ---

    fun recalculateBusiness(
        biz: OwnedBusiness,
        blueprint: BusinessBlueprint?,
        city: CityConfig?,
        assignedStaff: List<Employee>,
        hqLevel: Int,
        activeEvent: EconomicEvent?,
        hqStaff: List<Employee> = emptyList(),
        plot: CityPlot? = null,
        unacquiredCityRivals: Int = 0
    ): OwnedBusiness {
        val acquiredComp = if (biz.typeId == "acquired_division") {
            EmpireCatalog.initialCompetitors.firstOrNull { "${it.name} Division" == biz.name }
        } else null

        val baseRev = when {
            blueprint != null -> blueprint.baseRevenuePerHour
            acquiredComp != null -> (acquiredComp.annualProfit / 60.0) / 0.58
            else -> biz.purchasePrice * 0.045
        }
        val baseExp = when {
            blueprint != null -> blueprint.baseExpensePerHour
            acquiredComp != null -> ((acquiredComp.annualProfit / 60.0) / 0.58) * 0.42
            else -> biz.purchasePrice * 0.018
        }

        val levelScale = 1.0 + (biz.level - 1) * 0.34
        val cityDemand = city?.demandMultipliers?.get(biz.industry) ?: 1.0
        val cityCost = city?.costMultiplier ?: 1.0

        // Prime plots (with pricePremium > 1.0) yield real foot-traffic demand uplift
        val plotTrafficBonus = if (plot != null) 1.0 + ((plot.pricePremium - 1.0) * 0.65).coerceAtLeast(0.0) else 1.0

        // Unacquired local rivals & intense markets create competitive demand pressure
        val cityIntensity = (city?.competitionIntensity ?: 1) - 1
        val competitionFactor = (1.0 - cityIntensity.coerceAtLeast(0) * 0.015 - unacquiredCityRivals.coerceAtLeast(0) * 0.04)
            .coerceIn(0.76, 1.0)

        // Price elasticity: sweet spot around 1.0..1.15; overpricing hurts volume & satisfaction
        val demandFactor = when {
            biz.priceMultiplier <= 1.0 -> 1.0 + (1.0 - biz.priceMultiplier) * 0.45
            else -> (1.0 - (biz.priceMultiplier - 1.0) * 0.85).coerceAtLeast(0.32)
        }
        val effectiveMarginFactor = (biz.priceMultiplier * demandFactor).coerceIn(0.45, 1.48)

        // Staffing coverage: understaffed higher-tier businesses have an operational bottleneck
        val requiredStaff = blueprint?.requiredStaff ?: 1
        val staffingCoverage = if (requiredStaff <= 1 || assignedStaff.size >= requiredStaff) {
            1.0
        } else {
            (0.82 + 0.18 * (assignedStaff.size.toDouble() / requiredStaff)).coerceIn(0.82, 1.0)
        }

        // Branch employees contribute full role boost weighted by skill, productivity, satisfaction & level
        val branchBoost = assignedStaff.sumOf { emp ->
            val moraleFactor = (0.70 + emp.satisfaction / 250.0).coerceIn(0.75, 1.15)
            val skillFactor = 0.60 + emp.skill / 220.0 + emp.productivity / 400.0 + (emp.level - 1) * 0.04
            emp.role.revenueBoostPct * skillFactor * moraleFactor
        }

        // Corporate HQ employees contribute empire-wide synergy across all businesses
        val hqStaffBoost = hqStaff.sumOf { emp ->
            val share = if (emp.role in cSuiteRoles) 0.50 else 0.35
            val moraleFactor = (0.75 + emp.satisfaction / 300.0).coerceIn(0.80, 1.12)
            emp.role.revenueBoostPct * share * (0.65 + emp.skill / 240.0 + (emp.level - 1) * 0.03) * moraleFactor
        }
        val staffRevBoost = 1.0 + branchBoost + hqStaffBoost

        val staffCostReduction = computeStaffCostReduction(assignedStaff, hqStaff)

        val hqBonusPct = EmpireCatalog.headquartersTiers.firstOrNull { it.level == hqLevel }?.revenueBonusPct ?: 0
        val hqFactor = 1.0 + (hqBonusPct / 100.0)

        val hoursFactor = if (biz.open24Hours) 1.36 else 1.0
        val hoursExpenseFactor = if (biz.open24Hours) 1.28 else 1.0

        val stockPenalty = if (biz.inventory <= 0) 0.15 else if (biz.inventory < biz.maxInventory * 0.15) 0.65 else 1.0

        val eventDemand = activeEvent?.demandMultiplier ?: 1.0
        val eventExpense = activeEvent?.expenseMultiplier ?: 1.0

        val staffMoraleBonus = assignedStaff.sumOf { emp ->
            val moraleDelta = ((emp.satisfaction - 75) / 10).coerceIn(-2, 3)
            emp.role.satisfactionBoost + moraleDelta
        } + hqStaff.sumOf { (it.role.satisfactionBoost / 3) }
        val understaffedSatPenalty = if (requiredStaff > 1 && assignedStaff.isEmpty()) -4 else 0

        val satisfaction = (80 - ((biz.priceMultiplier - 1.0) * 32).roundToInt() +
            staffMoraleBonus +
            understaffedSatPenalty +
            (if (biz.inventory > 0) 4 else -25)).coerceIn(18, 100)

        val avgStaffProd = if (assignedStaff.isNotEmpty()) {
            assignedStaff.map { it.productivity / 100.0 }.average()
        } else 0.0
        val productivity = (1.0 + assignedStaff.size * 0.12 + avgStaffProd * 0.18 + hqStaff.size * 0.04 + (biz.level - 1) * 0.08)
            .coerceIn(0.5, 4.5)

        val computedRevenue = (baseRev * levelScale * cityDemand * plotTrafficBonus * competitionFactor *
            effectiveMarginFactor * staffingCoverage * staffRevBoost * hqFactor * hoursFactor *
            stockPenalty * eventDemand)

        val operatingOverhead = (baseExp * (1.0 + (biz.level - 1) * 0.24) * cityCost *
            staffCostReduction * hoursExpenseFactor * eventExpense)
        val assignedPayroll = assignedStaff.sumOf { it.salaryPerHour }
        val computedExpense = operatingOverhead + assignedPayroll

        val computedValuation = biz.purchasePrice * 1.25.pow((biz.level - 1).toDouble()) *
            (0.85 + satisfaction / 400.0)

        return biz.copy(
            customerSatisfaction = satisfaction,
            productivity = productivity,
            revenuePerHour = computedRevenue,
            expensePerHour = computedExpense,
            valuation = computedValuation
        )
    }

    fun recalculateAllBusinesses(state: EmpireGameState): EmpireGameState {
        val activeEvent = state.activeEvent
        val hqStaff = state.employees.filter { it.businessId.isBlank() }
        val updated = state.businesses.map { biz ->
            val bp = EmpireCatalog.businessBlueprints.firstOrNull { it.typeId == biz.typeId }
            val city = EmpireCatalog.cities.firstOrNull { it.id == biz.cityId }
            val staff = state.employees.filter { it.businessId == biz.id }
            val plot = EmpireCatalog.dubaiPlots.firstOrNull { it.id == biz.plotId }
            val unacquiredRivals = state.competitors.count { it.cityId == biz.cityId && !it.acquired }
            recalculateBusiness(
                biz = biz,
                blueprint = bp,
                city = city,
                assignedStaff = staff,
                hqLevel = state.hqLevel,
                activeEvent = activeEvent,
                hqStaff = hqStaff,
                plot = plot,
                unacquiredCityRivals = unacquiredRivals
            )
        }
        return state.copy(businesses = updated)
    }

    // --- Business Lifecycle Actions ---

    fun establishBusiness(
        state: EmpireGameState,
        blueprint: BusinessBlueprint,
        customName: String,
        plotId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val city = EmpireCatalog.cities.firstOrNull { it.id == state.activeCityId } ?: EmpireCatalog.cities.first()
        if (state.level < blueprint.requiredLevel) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Level ${blueprint.requiredLevel} Required",
                noticeMessage = "Grow your empire level to unlock ${blueprint.title}.",
                noticePositive = false
            )
        }

        // Prevent duplicate plot occupation within the same city; select first free plot if caller didn't specify a free one
        val resolvedPlot = EmpireCatalog.dubaiPlots.firstOrNull {
            it.id == plotId && state.businesses.none { b -> b.cityId == city.id && b.plotId == it.id }
        } ?: EmpireCatalog.dubaiPlots.firstOrNull { p ->
            state.businesses.none { b -> b.cityId == city.id && b.plotId == p.id }
        }

        val effectivePlotId = resolvedPlot?.id ?: "${plotId}_${state.businesses.size + 1}"
        val totalCost = businessLaunchCost(blueprint, city, resolvedPlot)

        if (state.cash < totalCost) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "You need ${formatMoney(totalCost)} to launch ${blueprint.title}.",
                noticePositive = false
            )
        }

        val cleanName = customName.trim().ifBlank { "${city.name} ${blueprint.title}" }.take(60)
        val newBiz = OwnedBusiness(
            id = "biz_${nowEpochMs}_${Random.nextInt(100, 999)}",
            name = cleanName,
            industry = blueprint.industry,
            typeId = blueprint.typeId,
            cityId = city.id,
            plotId = effectivePlotId,
            level = 1,
            priceMultiplier = 1.0,
            inventory = blueprint.maxInventory,
            maxInventory = blueprint.maxInventory,
            purchasePrice = totalCost,
            valuation = totalCost,
            revenuePerHour = blueprint.baseRevenuePerHour,
            expensePerHour = blueprint.baseExpensePerHour,
            createdEpochMs = nowEpochMs
        )
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Launched $cleanName",
            category = "EXPANSION",
            amount = totalCost,
            income = false,
            cityId = city.id,
            timestampMs = nowEpochMs
        )
        val baseNext = state.copy(
            cash = state.cash - totalCost,
            reputation = (state.reputation + 4).coerceAtMost(100),
            businesses = state.businesses + newBiz,
            transactions = (listOf(tx) + state.transactions).take(40),
            tutorialStep = (state.tutorialStep + 1).coerceAtLeast(1)
        )
        val recalculated = recalculateAllBusinesses(baseNext)
        return finalizeProgression(
            state = recalculated,
            xpGain = 120,
            transaction = tx,
            noticeTitle = "Business Opened",
            noticeMessage = "$cleanName is now generating live revenue in ${city.name}!"
        )
    }

    fun upgradeBusiness(
        state: EmpireGameState,
        businessId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val biz = state.businesses.firstOrNull { it.id == businessId }
            ?: return SimulationResult(state, succeeded = false)
        if (biz.level >= MAX_BUSINESS_LEVEL) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Max Level Reached",
                noticeMessage = "${biz.name} is already operating at Level $MAX_BUSINESS_LEVEL.",
                noticePositive = false
            )
        }
        val upgradeCost = businessUpgradeCost(biz)
        if (state.cash < upgradeCost) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Funds",
                noticeMessage = "Upgrade requires ${formatMoney(upgradeCost)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Upgraded ${biz.name} to Lv.${biz.level + 1}",
            category = "UPGRADE",
            amount = upgradeCost,
            income = false,
            cityId = biz.cityId,
            timestampMs = nowEpochMs
        )
        val updated = state.businesses.map {
            if (it.id == businessId) {
                val nextMax = (it.maxInventory * 1.2).roundToInt()
                it.copy(
                    level = it.level + 1,
                    maxInventory = nextMax,
                    inventory = nextMax
                )
            } else it
        }
        val baseNext = recalculateAllBusinesses(
            state.copy(
                cash = state.cash - upgradeCost,
                reputation = (state.reputation + 2).coerceAtMost(100),
                businesses = updated,
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return finalizeProgression(
            state = baseNext,
            xpGain = 85,
            transaction = tx,
            noticeTitle = "Business Upgraded",
            noticeMessage = "${biz.name} reached Level ${biz.level + 1}!"
        )
    }

    fun restockBusiness(
        state: EmpireGameState,
        businessId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val biz = state.businesses.firstOrNull { it.id == businessId }
            ?: return SimulationResult(state, succeeded = false)
        val unitsNeeded = (biz.maxInventory - biz.inventory).coerceAtLeast(0)
        if (unitsNeeded == 0) return SimulationResult(state, succeeded = false)

        val blueprint = EmpireCatalog.businessBlueprints.firstOrNull { it.typeId == biz.typeId }
        val branchStaff = state.employees.filter { it.businessId == biz.id }
        val hqStaff = state.employees.filter { it.businessId.isBlank() }
        val cost = businessRestockCost(biz, blueprint, branchStaff, hqStaff)

        if (state.cash < cost) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Funds",
                noticeMessage = "Restocking requires ${formatMoney(cost)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Restocked ${biz.name} ($unitsNeeded units)",
            category = "INVENTORY",
            amount = cost,
            income = false,
            cityId = biz.cityId,
            timestampMs = nowEpochMs
        )
        val updated = state.businesses.map {
            if (it.id == businessId) it.copy(inventory = it.maxInventory) else it
        }
        val next = recalculateAllBusinesses(
            state.copy(
                cash = state.cash - cost,
                businesses = updated,
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return SimulationResult(
            state = next,
            succeeded = true,
            transaction = tx,
            noticeTitle = "Inventory Replenished",
            noticeMessage = "${biz.name} restocked to ${biz.maxInventory} units."
        )
    }

    fun setBusinessPriceMultiplier(
        state: EmpireGameState,
        businessId: String,
        multiplier: Double
    ): SimulationResult {
        if (!multiplier.isFinite() || state.businesses.none { it.id == businessId }) {
            return SimulationResult(state, succeeded = false)
        }
        val clamped = multiplier.coerceIn(0.65, 1.85)
        val updated = state.businesses.map {
            if (it.id == businessId) it.copy(priceMultiplier = clamped) else it
        }
        return SimulationResult(
            state = recalculateAllBusinesses(state.copy(businesses = updated)),
            succeeded = true
        )
    }

    fun toggleBusiness24Hours(
        state: EmpireGameState,
        businessId: String
    ): SimulationResult {
        if (state.businesses.none { it.id == businessId }) return SimulationResult(state, succeeded = false)
        val updated = state.businesses.map {
            if (it.id == businessId) it.copy(open24Hours = !it.open24Hours) else it
        }
        return SimulationResult(
            state = recalculateAllBusinesses(state.copy(businesses = updated)),
            succeeded = true
        )
    }

    fun sellBusiness(
        state: EmpireGameState,
        businessId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val biz = state.businesses.firstOrNull { it.id == businessId }
            ?: return SimulationResult(state, succeeded = false)
        val saleProceeds = businessSaleProceeds(biz)
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Divested ${biz.name}",
            category = "DIVESTMENT",
            amount = saleProceeds,
            income = true,
            cityId = biz.cityId,
            timestampMs = nowEpochMs
        )
        val updatedStaff = state.employees.map {
            if (it.businessId == businessId) it.copy(businessId = "") else it
        }
        val next = recalculateAllBusinesses(
            state.copy(
                cash = state.cash + saleProceeds,
                businesses = state.businesses.filterNot { it.id == businessId },
                employees = updatedStaff,
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return finalizeProgression(
            state = next,
            xpGain = 0,
            transaction = tx,
            noticeTitle = "Business Sold",
            noticeMessage = "Collected ${formatMoney(saleProceeds)} from ${biz.name}."
        )
    }

    // --- Employee & HQ Mechanics ---

    fun hireCandidate(
        state: EmpireGameState,
        candidate: Employee,
        assignBusinessId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val signingBonus = signingBonusFor(candidate)
        if (state.cash < signingBonus) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "Signing bonus requires ${formatMoney(signingBonus)}.",
                noticePositive = false
            )
        }
        val targetBizId = if (assignBusinessId.isNotBlank() && state.businesses.any { it.id == assignBusinessId }) {
            assignBusinessId
        } else ""

        val hired = candidate.copy(
            id = "emp_${nowEpochMs}_${Random.nextInt(100, 999)}",
            businessId = targetBizId
        )
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Hired ${hired.name} (${hired.role.title})",
            category = "HR",
            amount = signingBonus,
            income = false,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        var next = state.copy(
            cash = state.cash - signingBonus,
            employees = state.employees + hired,
            candidates = state.candidates.filterNot { it.id == candidate.id },
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        if (next.candidates.size < 3) {
            next = next.copy(candidates = next.candidates + EmpireCatalog.generateCandidates(next.level, 3))
        }
        next = recalculateAllBusinesses(next)
        return finalizeProgression(
            state = next,
            xpGain = 65,
            transaction = tx,
            noticeTitle = "Talent Recruited",
            noticeMessage = "${hired.name} joined as ${hired.role.title}."
        )
    }

    fun assignEmployee(
        state: EmpireGameState,
        employeeId: String,
        businessId: String
    ): SimulationResult {
        if (state.employees.none { it.id == employeeId }) return SimulationResult(state, succeeded = false)
        val validTarget = if (businessId.isBlank() || state.businesses.any { it.id == businessId }) businessId else ""
        val updated = state.employees.map {
            if (it.id == employeeId) it.copy(businessId = validTarget) else it
        }
        return SimulationResult(
            state = recalculateAllBusinesses(state.copy(employees = updated)),
            succeeded = true
        )
    }

    fun trainEmployee(
        state: EmpireGameState,
        employeeId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val emp = state.employees.firstOrNull { it.id == employeeId }
            ?: return SimulationResult(state, succeeded = false)
        if (emp.level >= MAX_EMPLOYEE_LEVEL) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Master Specialist",
                noticeMessage = "${emp.name} is already at maximum Level $MAX_EMPLOYEE_LEVEL.",
                noticePositive = false
            )
        }
        val cost = trainingCostFor(emp)
        if (state.cash < cost) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "Executive training requires ${formatMoney(cost)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Trained ${emp.name} to Lv.${emp.level + 1}",
            category = "TRAINING",
            amount = cost,
            income = false,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val updated = state.employees.map {
            if (it.id == employeeId) {
                val newSkill = (it.skill + 7).coerceAtMost(100)
                val newProd = (it.productivity + 6).coerceAtMost(100)
                val newExp = (it.experience + 10).coerceAtMost(100)
                val newPerf = ((newSkill + newProd + it.satisfaction) / 3).coerceIn(1, 100)
                it.copy(
                    skill = newSkill,
                    productivity = newProd,
                    experience = newExp,
                    performance = newPerf,
                    level = (it.level + 1).coerceAtMost(MAX_EMPLOYEE_LEVEL)
                )
            } else it
        }
        val next = recalculateAllBusinesses(
            state.copy(
                cash = state.cash - cost,
                employees = updated,
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return finalizeProgression(
            state = next,
            xpGain = 45,
            transaction = tx,
            noticeTitle = "Executive Training Complete",
            noticeMessage = "${emp.name}'s skill & productivity increased."
        )
    }

    fun giveEmployeeRaise(
        state: EmpireGameState,
        employeeId: String
    ): SimulationResult {
        val emp = state.employees.firstOrNull { it.id == employeeId }
            ?: return SimulationResult(state, succeeded = false)
        val updated = state.employees.map {
            if (it.id == employeeId) {
                val newSalary = (it.salaryPerHour * 1.12).roundToInt().toDouble().coerceAtLeast(it.salaryPerHour + 1.0)
                val newSat = (it.satisfaction + 12).coerceAtMost(100)
                val newPerf = ((it.skill + it.productivity + newSat) / 3).coerceIn(1, 100)
                it.copy(
                    salaryPerHour = newSalary,
                    satisfaction = newSat,
                    performance = newPerf
                )
            } else it
        }
        return SimulationResult(
            state = recalculateAllBusinesses(state.copy(employees = updated)),
            succeeded = true,
            noticeTitle = "Compensation Adjusted",
            noticeMessage = "${emp.name} received a 12% raise and morale boost!"
        )
    }

    fun terminateEmployee(
        state: EmpireGameState,
        employeeId: String
    ): SimulationResult {
        if (state.employees.none { it.id == employeeId }) return SimulationResult(state, succeeded = false)
        return SimulationResult(
            state = recalculateAllBusinesses(
                state.copy(employees = state.employees.filterNot { it.id == employeeId })
            ),
            succeeded = true
        )
    }

    fun upgradeHeadquarters(
        state: EmpireGameState,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val nextTier = EmpireCatalog.headquartersTiers.firstOrNull { it.level == state.hqLevel + 1 }
            ?: return SimulationResult(state, succeeded = false)
        if (state.cash < nextTier.upgradeCost) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "HQ Tier ${nextTier.level} costs ${formatMoney(nextTier.upgradeCost)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "HQ Upgraded: ${nextTier.title}",
            category = "HEADQUARTERS",
            amount = nextTier.upgradeCost,
            income = false,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = recalculateAllBusinesses(
            state.copy(
                cash = state.cash - nextTier.upgradeCost,
                hqLevel = nextTier.level,
                reputation = (state.reputation + nextTier.reputationBonus).coerceAtMost(100),
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return finalizeProgression(
            state = next,
            xpGain = 200,
            transaction = tx,
            noticeTitle = "Headquarters Transformed",
            noticeMessage = "Welcome to ${nextTier.title} (+${nextTier.revenueBonusPct}% Global Revenue)!"
        )
    }

    // --- Global Cities & Competitors (M&A) ---

    fun unlockOrSelectCity(
        state: EmpireGameState,
        city: CityConfig,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        if (state.unlockedCities.contains(city.id)) {
            return SimulationResult(
                state = state.copy(activeCityId = city.id),
                succeeded = true
            )
        }
        if (state.level < city.requiredLevel) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Level ${city.requiredLevel} Required",
                noticeMessage = "${city.name} opens at CEO Level ${city.requiredLevel}.",
                noticePositive = false
            )
        }
        if (state.cash < city.unlockCost) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Expansion Funding Needed",
                noticeMessage = "Entering ${city.name} requires ${formatMoney(city.unlockCost)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Expanded into ${city.name}",
            category = "GLOBAL",
            amount = city.unlockCost,
            income = false,
            cityId = city.id,
            timestampMs = nowEpochMs
        )
        val next = recalculateAllBusinesses(
            state.copy(
                cash = state.cash - city.unlockCost,
                activeCityId = city.id,
                unlockedCities = state.unlockedCities + city.id,
                reputation = (state.reputation + 8).coerceAtMost(100),
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return finalizeProgression(
            state = next,
            xpGain = 240,
            transaction = tx,
            noticeTitle = "International Expansion",
            noticeMessage = "${state.companyName} is now operating in ${city.name}!"
        )
    }

    fun acquireCompetitor(
        state: EmpireGameState,
        competitorId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val comp = state.competitors.firstOrNull { it.id == competitorId && !it.acquired }
            ?: return SimulationResult(state, succeeded = false)
        if (state.cash < comp.buyoutPrice) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Buyout Capital Needed",
                noticeMessage = "Acquisition requires ${formatMoney(comp.buyoutPrice)}.",
                noticePositive = false
            )
        }
        val freePlotId = EmpireCatalog.dubaiPlots.firstOrNull { p ->
            state.businesses.none { it.cityId == comp.cityId && it.plotId == p.id }
        }?.id ?: "plot_acq_${state.businesses.size + 1}"

        val baseRev = (comp.annualProfit / 60.0) / 0.58
        val acquiredBiz = OwnedBusiness(
            id = "biz_acq_${nowEpochMs}_${Random.nextInt(100, 999)}",
            name = "${comp.name} Division",
            industry = comp.industry,
            typeId = "acquired_division",
            cityId = comp.cityId,
            plotId = freePlotId,
            level = 2,
            inventory = 220,
            maxInventory = 240,
            purchasePrice = comp.buyoutPrice,
            valuation = comp.buyoutPrice * 1.15,
            revenuePerHour = baseRev,
            expensePerHour = baseRev * 0.42,
            createdEpochMs = nowEpochMs
        )
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Acquired ${comp.name}",
            category = "M&A",
            amount = comp.buyoutPrice,
            income = false,
            cityId = comp.cityId,
            timestampMs = nowEpochMs
        )
        val updatedCities = if (state.unlockedCities.contains(comp.cityId)) {
            state.unlockedCities
        } else {
            state.unlockedCities + comp.cityId
        }
        val next = recalculateAllBusinesses(
            state.copy(
                cash = state.cash - comp.buyoutPrice,
                reputation = (state.reputation + 10).coerceAtMost(100),
                unlockedCities = updatedCities,
                competitors = state.competitors.map { if (it.id == competitorId) it.copy(acquired = true) else it },
                businesses = state.businesses + acquiredBiz,
                transactions = (listOf(tx) + state.transactions).take(40)
            )
        )
        return finalizeProgression(
            state = next,
            xpGain = 320,
            transaction = tx,
            noticeTitle = "Acquisition Closed",
            noticeMessage = "You acquired ${comp.name} and absorbed its market share!"
        )
    }

    // --- Finance, Loans, Investments, Properties, Luxury, Treasury ---

    fun takeLoan(
        state: EmpireGameState,
        offerId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val offer = EmpireCatalog.loanOffers.firstOrNull { it.id == offerId }
            ?: return SimulationResult(state, succeeded = false)
        if (state.reputation < offer.minReputation) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Reputation Too Low",
                noticeMessage = "${offer.bankName} requires ${offer.minReputation} reputation.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Credit Facility: ${offer.bankName}",
            category = "FINANCE",
            amount = offer.principal,
            income = true,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash + offer.principal,
            loanBalance = state.loanBalance + offer.principal * (1.0 + offer.interestRatePct / 100.0),
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(
            state = next,
            xpGain = 0,
            transaction = tx,
            noticeTitle = "Loan Disbursed",
            noticeMessage = "Received ${formatMoney(offer.principal)} from ${offer.bankName}."
        )
    }

    fun repayLoan(
        state: EmpireGameState,
        amount: Double,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        if (!amount.isFinite() || amount <= 0.0) return SimulationResult(state, succeeded = false)
        val pay = amount.coerceAtMost(state.loanBalance).coerceAtMost(state.cash)
        if (!pay.isFinite() || pay <= 0.0) return SimulationResult(state, succeeded = false)
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Loan Repayment",
            category = "FINANCE",
            amount = pay,
            income = false,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash - pay,
            loanBalance = (state.loanBalance - pay).coerceAtLeast(0.0),
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(
            state = next,
            xpGain = 15,
            transaction = tx,
            noticeTitle = "Debt Repaid",
            noticeMessage = "Paid down ${formatMoney(pay)} toward corporate credit balance."
        )
    }

    fun buyInvestment(
        state: EmpireGameState,
        instrumentId: String,
        shares: Int = 5,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        if (shares <= 0) return SimulationResult(state, succeeded = false)
        val inst = EmpireCatalog.investments.firstOrNull { it.id == instrumentId }
            ?: return SimulationResult(state, succeeded = false)
        val marketPrice = investmentCurrentPrice(state, inst)
        val total = marketPrice * shares
        if (state.cash < total) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "Purchasing $shares ${inst.ticker} requires ${formatMoney(total)}.",
                noticePositive = false
            )
        }
        val existing = state.investments.firstOrNull { it.instrumentId == instrumentId }
        val updated = if (existing == null) {
            state.investments + InvestmentHolding(instrumentId, shares, marketPrice)
        } else {
            val totalShares = existing.shares + shares
            val weightedAvg = ((existing.shares * existing.avgBuyPrice) + (shares * marketPrice)) / totalShares
            state.investments.map {
                if (it.instrumentId == instrumentId) {
                    it.copy(shares = totalShares, avgBuyPrice = weightedAvg)
                } else it
            }
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Invested in ${inst.ticker} ($shares sh)",
            category = "INVESTMENT",
            amount = total,
            income = false,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash - total,
            investments = updated,
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(state = next, xpGain = 15, transaction = tx)
    }

    fun sellInvestment(
        state: EmpireGameState,
        instrumentId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val holding = state.investments.firstOrNull { it.instrumentId == instrumentId }
            ?: return SimulationResult(state, succeeded = false)
        val inst = EmpireCatalog.investments.firstOrNull { it.id == instrumentId }
            ?: return SimulationResult(state, succeeded = false)
        val marketPrice = investmentCurrentPrice(state, inst)
        val proceeds = holding.shares * marketPrice
        val costBasis = holding.shares * holding.avgBuyPrice
        val profit = proceeds - costBasis
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Liquidated ${inst.ticker} (${holding.shares} sh)",
            category = "INVESTMENT",
            amount = proceeds,
            income = true,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash + proceeds,
            investments = state.investments.filterNot { it.instrumentId == instrumentId },
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        val xp = if (profit > 0.0) 35 else 10
        val pnlLabel = if (profit >= 0) "+${formatMoney(profit)} profit" else "-${formatMoney(abs(profit))} loss"
        return finalizeProgression(
            state = next,
            xpGain = xp,
            transaction = tx,
            noticeTitle = "${inst.ticker} Position Closed",
            noticeMessage = "Proceeds ${formatMoney(proceeds)} ($pnlLabel)."
        )
    }

    fun purchaseProperty(
        state: EmpireGameState,
        propertyId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        if (state.ownedPropertyIds.contains(propertyId)) return SimulationResult(state, succeeded = false)
        val prop = EmpireCatalog.properties.firstOrNull { it.id == propertyId }
            ?: return SimulationResult(state, succeeded = false)
        if (state.cash < prop.purchasePrice) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "${prop.title} costs ${formatMoney(prop.purchasePrice)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Acquired Property: ${prop.title}",
            category = "REAL_ESTATE",
            amount = prop.purchasePrice,
            income = false,
            cityId = prop.cityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash - prop.purchasePrice,
            ownedPropertyIds = state.ownedPropertyIds + prop.id,
            reputation = (state.reputation + 5).coerceAtMost(100),
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(
            state = next,
            xpGain = 140,
            transaction = tx,
            noticeTitle = "Property Acquired",
            noticeMessage = "${prop.title} now generates passive rental income."
        )
    }

    fun purchaseLuxury(
        state: EmpireGameState,
        luxuryId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        if (state.ownedLuxuryIds.contains(luxuryId)) return SimulationResult(state, succeeded = false)
        val item = EmpireCatalog.lifestyleAssets.firstOrNull { it.id == luxuryId }
            ?: return SimulationResult(state, succeeded = false)
        if (state.cash < item.price) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Capital",
                noticeMessage = "${item.title} costs ${formatMoney(item.price)}.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Lifestyle: ${item.title}",
            category = "LIFESTYLE",
            amount = item.price,
            income = false,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash - item.price,
            ownedLuxuryIds = state.ownedLuxuryIds + item.id,
            reputation = (state.reputation + item.reputationGain).coerceAtMost(100),
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(
            state = next,
            xpGain = 110,
            transaction = tx,
            noticeTitle = "Luxury Asset Unlocked",
            noticeMessage = "${item.title} added to your executive collection."
        )
    }

    fun convertGoldToCash(
        state: EmpireGameState,
        goldCost: Int = 25,
        cashBonus: Double = 15_000.0,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        if (!cashBonus.isFinite() || cashBonus <= 0.0) return SimulationResult(state, succeeded = false)
        if (state.gold < goldCost || goldCost <= 0) {
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Insufficient Gold",
                noticeMessage = "Treasury exchange requires $goldCost Gold.",
                noticePositive = false
            )
        }
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Treasury Exchange (${goldCost}G)",
            category = "TREASURY",
            amount = cashBonus,
            income = true,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            gold = state.gold - goldCost,
            cash = state.cash + cashBonus,
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(
            state = next,
            xpGain = 0,
            transaction = tx,
            noticeTitle = "Capital Injection",
            noticeMessage = "Exchanged $goldCost Gold for ${formatMoney(cashBonus)}."
        )
    }

    fun collectOfflineEarnings(
        state: EmpireGameState,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val summary = state.pendingOfflineSummary ?: return SimulationResult(state, succeeded = false)
        val net = summary.netProfit.coerceAtLeast(0.0)
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Offline Empire Profit (${summary.elapsedMinutes}m)",
            category = "OFFLINE",
            amount = net,
            income = true,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash + net,
            pendingOfflineSummary = null,
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(state = next, xpGain = 60, transaction = tx)
    }

    fun collectInstantDividend(
        state: EmpireGameState,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SimulationResult {
        val remaining = dividendCooldownRemainingMs(state, nowEpochMs)
        if (remaining > 0L) {
            val sec = ((remaining + 999L) / 1000L)
            return SimulationResult(
                state = state,
                succeeded = false,
                noticeTitle = "Dividend Cooling Down",
                noticeMessage = "Next executive dividend available in ${sec}s.",
                noticePositive = false
            )
        }
        val dividend = (state.totalRevenuePerHour * 0.12).coerceAtLeast(250.0)
        val tx = TransactionEntry(
            id = "tx_${nowEpochMs}_${Random.nextInt(100, 999)}",
            title = "Executive Dividend Distribution",
            category = "DIVIDEND",
            amount = dividend,
            income = true,
            cityId = state.activeCityId,
            timestampMs = nowEpochMs
        )
        val next = state.copy(
            cash = state.cash + dividend,
            lastDividendEpochMs = nowEpochMs,
            transactions = (listOf(tx) + state.transactions).take(40)
        )
        return finalizeProgression(
            state = next,
            xpGain = 25,
            transaction = tx,
            noticeTitle = "Dividend Collected",
            noticeMessage = "Distributed ${formatMoney(dividend)} to corporate treasury."
        )
    }

    // --- Real-Time Simulation Loop Tick ---

    fun updateInvestmentPrices(
        state: EmpireGameState,
        random: Random = Random.Default
    ): Map<String, Double> {
        val eventBias = when {
            state.activeEvent == null -> 0.002
            state.activeEvent.positive -> 0.014
            else -> -0.016
        }
        return EmpireCatalog.investments.associate { inst ->
            val current = investmentCurrentPrice(state, inst)
            val swingRange = when (inst.volatility.lowercase(Locale.US)) {
                "low" -> 0.015
                "medium" -> 0.032
                else -> 0.05
            }
            val pctMove = (random.nextDouble(-swingRange, swingRange) + eventBias)
            val minPrice = inst.unitPrice * 0.60
            val maxPrice = inst.unitPrice * 1.95
            val nextPrice = ((current * (1.0 + pctMove)) * 100.0).roundToInt() / 100.0
            inst.id to nextPrice.coerceIn(minPrice, maxPrice)
        }
    }

    fun advanceSimulationTick(
        state: EmpireGameState,
        tickNumber: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default
    ): SimulationResult {
        val netPerSec = state.netProfitPerHour / 3600.0
        val nextCash = (state.cash + netPerSec).coerceAtLeast(0.0)
        val nextTime = (state.timeOfDay + 0.0012f) % 1.0f

        var eventNoticeTitle: String? = null
        var eventNoticeMsg: String? = null
        var eventNoticePositive = true

        // Consume inventory proportionally every 10 ticks
        val updatedBusinesses = if (tickNumber % 10 == 0 && state.businesses.isNotEmpty()) {
            state.businesses.map { b ->
                val rate = (1 + (b.level - 1) / 3) *
                    (if (b.open24Hours) 1.5 else 1.0) *
                    (if (b.priceMultiplier < 0.90) 1.25 else 1.0)
                val unitsConsumed = rate.roundToInt().coerceAtLeast(1)
                val nextInv = (b.inventory - unitsConsumed).coerceAtLeast(0)
                if (b.inventory > 0 && nextInv == 0 && eventNoticeTitle == null) {
                    eventNoticeTitle = "Stock Depleted"
                    eventNoticeMsg = "${b.name} ran out of inventory — restock to restore full revenue!"
                    eventNoticePositive = false
                }
                b.copy(inventory = nextInv)
            }
        } else state.businesses

        // Active staff slowly gain experience & update performance every 30 ticks
        val updatedEmployees = if (tickNumber % 30 == 0 && state.employees.isNotEmpty()) {
            state.employees.map { emp ->
                if (emp.businessId.isNotBlank() || state.businesses.isNotEmpty()) {
                    val newExp = (emp.experience + 1).coerceAtMost(100)
                    val newPerf = ((emp.skill + emp.productivity + emp.satisfaction) / 3).coerceIn(1, 100)
                    emp.copy(experience = newExp, performance = newPerf)
                } else emp
            }
        } else state.employees

        // Economic event lifecycle + immediate recalculation when event starts or ends
        var nextEvent = state.activeEvent
        var eventChanged = false
        if (nextEvent != null) {
            val rem = nextEvent.remainingTicks - 1
            if (rem <= 0) {
                nextEvent = null
                eventChanged = true
            } else {
                nextEvent = nextEvent.copy(remainingTicks = rem)
            }
        } else if (tickNumber % 45 == 0 && state.businesses.isNotEmpty()) {
            nextEvent = EmpireCatalog.economicEvents.random(random)
            eventChanged = true
            eventNoticeTitle = nextEvent.title
            eventNoticeMsg = nextEvent.description
            eventNoticePositive = nextEvent.positive
        }

        // Dynamic investment market movement every 12 ticks
        val nextInvPrices = if (tickNumber % 12 == 0) {
            updateInvestmentPrices(state.copy(activeEvent = nextEvent), random)
        } else state.investmentPrices

        var nextState = state.copy(
            cash = nextCash,
            timeOfDay = nextTime,
            businesses = updatedBusinesses,
            employees = updatedEmployees,
            activeEvent = nextEvent,
            investmentPrices = nextInvPrices,
            lastActiveTimestampMs = nowEpochMs
        )

        if (eventChanged || tickNumber % 10 == 0 || tickNumber % 30 == 0) {
            nextState = recalculateAllBusinesses(nextState)
        }

        if (tickNumber % 10 == 0) {
            nextState = nextState.copy(
                cashHistory = (nextState.cashHistory + nextState.netWorth).takeLast(18)
            )
        }

        // Check net worth & conglomerate achievements smoothly without duplicate XP
        val progResult = finalizeProgression(
            state = nextState,
            xpGain = 0,
            transaction = null,
            noticeTitle = eventNoticeTitle,
            noticeMessage = eventNoticeMsg,
            noticePositive = eventNoticePositive
        )
        return progResult.copy(succeeded = true)
    }

    // --- Offline Earnings, XP & Achievements ---

    fun calculateOfflineEarnings(
        state: EmpireGameState,
        nowEpochMs: Long
    ): OfflineEarningsSummary? {
        if (state.businesses.isEmpty() && state.ownedPropertyIds.isEmpty() && state.investments.isEmpty()) return null
        val elapsedMs = nowEpochMs - state.lastActiveTimestampMs
        // Guard against negative clock manipulation and tiny background switches (< 2 min)
        if (elapsedMs < 120_000L) return null

        val rawMinutes = elapsedMs / 60_000L
        val capped = rawMinutes > MAX_OFFLINE_MINUTES
        val effectiveMinutes = rawMinutes.coerceIn(2L, MAX_OFFLINE_MINUTES)
        val hours = effectiveMinutes / 60.0

        val gross = state.totalRevenuePerHour * hours
        val expenses = state.totalExpensePerHour * hours
        val net = gross - expenses
        if (!gross.isFinite() || !expenses.isFinite() || !net.isFinite()) return null

        return OfflineEarningsSummary(
            elapsedMinutes = effectiveMinutes,
            grossRevenue = gross,
            operatingExpenses = expenses,
            netProfit = net,
            cappedAtEightHours = capped,
            eventHeadline = state.activeEvent?.title ?: "Steady Global Operations"
        )
    }

    fun applyXpAndLevel(currentLevel: Int, currentXp: Int, gainedXp: Int): Pair<Int, Int> {
        var lvl = currentLevel.coerceAtLeast(1)
        var xp = (currentXp + gainedXp).coerceAtLeast(0)
        while (xp >= lvl * 250 && lvl < 1000) {
            xp -= lvl * 250
            lvl++
        }
        return lvl to xp
    }

    fun evaluateAchievements(state: EmpireGameState): List<String> {
        val newlyUnlocked = mutableListOf<String>()
        val existing = state.unlockedAchievements.toSet()

        fun check(id: String, condition: Boolean) {
            if (condition && !existing.contains(id)) newlyUnlocked.add(id)
        }

        check("ach_first_biz", state.businesses.isNotEmpty())
        check("ach_first_emp", state.employees.isNotEmpty())
        check("ach_100k", state.netWorth >= 100_000.0)
        check("ach_millionaire", state.netWorth >= 1_000_000.0)
        check("ach_global", state.unlockedCities.size >= 2)
        check("ach_acquisition", state.competitors.any { it.acquired })
        check("ach_hq_3", state.hqLevel >= 3)
        check("ach_conglomerate", state.businesses.size >= 5)

        return newlyUnlocked
    }

    private fun finalizeProgression(
        state: EmpireGameState,
        xpGain: Int,
        transaction: TransactionEntry?,
        noticeTitle: String? = null,
        noticeMessage: String? = null,
        noticePositive: Boolean = true
    ): SimulationResult {
        var updated = state
        var leveledUpTo: Int? = null
        if (xpGain > 0) {
            val (newLvl, newXp) = applyXpAndLevel(state.level, state.xp, xpGain)
            if (newLvl > state.level) leveledUpTo = newLvl
            updated = updated.copy(level = newLvl, xp = newXp)
        }

        val unlockedIds = evaluateAchievements(updated)
        val unlockedDefs = mutableListOf<AchievementDef>()
        if (unlockedIds.isNotEmpty()) {
            var cashReward = 0.0
            var goldReward = 0
            unlockedIds.forEach { achId ->
                EmpireCatalog.achievements.firstOrNull { it.id == achId }?.let { def ->
                    cashReward += def.rewardCash
                    goldReward += def.rewardGold
                    unlockedDefs += def
                }
            }
            updated = updated.copy(
                cash = updated.cash + cashReward,
                gold = updated.gold + goldReward,
                unlockedAchievements = updated.unlockedAchievements + unlockedIds
            )
        }

        return SimulationResult(
            state = updated,
            succeeded = true,
            transaction = transaction,
            noticeTitle = noticeTitle,
            noticeMessage = noticeMessage,
            noticePositive = noticePositive,
            unlockedAchievements = unlockedDefs,
            leveledUpTo = leveledUpTo
        )
    }

    private fun formatMoney(amount: Double): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-$" else "$"
        return when {
            absVal >= 1_000_000_000 -> String.format(Locale.US, "%s%.2fB", prefix, absVal / 1_000_000_000)
            absVal >= 1_000_000 -> String.format(Locale.US, "%s%.2fM", prefix, absVal / 1_000_000)
            absVal >= 1_000 -> String.format(Locale.US, "%s%.1fK", prefix, absVal / 1_000)
            else -> String.format(Locale.US, "%s%,.0f", prefix, absVal)
        }
    }
}
