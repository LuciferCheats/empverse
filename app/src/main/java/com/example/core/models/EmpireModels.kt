package com.example.core.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GraphicsQuality(val label: String, val trafficCount: Int, val cloudCount: Int, val resolutionScale: Float) {
    LOW("Low", 4, 2, 0.70f),
    MEDIUM("Medium", 8, 4, 0.85f),
    HIGH("High", 14, 6, 1.0f),
    ULTRA("Ultra", 20, 9, 1.0f)
}

enum class IndustryType(val displayName: String, val shortCode: String) {
    RETAIL("Retail & Shopping", "RETAIL"),
    FOOD_HOSPITALITY("Food & Hospitality", "FOOD"),
    TECHNOLOGY("Technology", "TECH"),
    LOGISTICS("Logistics & Transport", "LOGISTICS"),
    REAL_ESTATE("Real Estate", "REALTY"),
    MANUFACTURING("Manufacturing", "MFG"),
    FINANCE("Finance", "FINANCE"),
    AVIATION("Aviation", "AVIATION"),
    ENERGY("Energy", "ENERGY"),
    LUXURY("Luxury & Lifestyle", "LUXURY")
}

enum class EmployeeRole(
    val title: String,
    val baseSalaryPerHour: Double,
    val revenueBoostPct: Double,
    val costReductionPct: Double,
    val satisfactionBoost: Int,
    val unlockLevel: Int
) {
    SALES_EXECUTIVE("Sales Executive", 90.0, 0.12, 0.0, 4, 1),
    ACCOUNTANT("Accountant", 110.0, 0.04, 0.08, 2, 1),
    HR_MANAGER("HR Manager", 130.0, 0.06, 0.02, 10, 1),
    OPERATIONS_MANAGER("Operations Manager", 160.0, 0.15, 0.06, 5, 1),
    MARKETING_MANAGER("Marketing Manager", 185.0, 0.22, 0.0, 4, 1),
    BRANCH_MANAGER("Branch Manager", 230.0, 0.28, 0.05, 8, 1),
    GENERAL_MANAGER("General Manager", 340.0, 0.36, 0.08, 9, 3),
    CFO("Chief Financial Officer", 520.0, 0.18, 0.18, 6, 5),
    COO("Chief Operating Officer", 580.0, 0.44, 0.12, 8, 6),
    CEO_ADVISOR("Chief Executive Strategist", 760.0, 0.55, 0.15, 10, 8)
}

data class CityConfig(
    val id: String,
    val name: String,
    val country: String,
    val specialty: String,
    val unlockCost: Double,
    val requiredLevel: Int,
    val costMultiplier: Double,
    val demandMultipliers: Map<IndustryType, Double>,
    val latitudeDeg: Float,
    val longitudeDeg: Float,
    val competitionIntensity: Int
)

data class BusinessBlueprint(
    val typeId: String,
    val title: String,
    val industry: IndustryType,
    val description: String,
    val purchasePrice: Double,
    val setupCost: Double,
    val baseRevenuePerHour: Double,
    val baseExpensePerHour: Double,
    val maxInventory: Int,
    val requiredStaff: Int,
    val requiredLevel: Int,
    val riskFactor: String
)

data class OwnedBusiness(
    val id: String,
    val name: String,
    val industry: IndustryType,
    val typeId: String,
    val cityId: String,
    val plotId: String,
    val level: Int = 1,
    val priceMultiplier: Double = 1.0,
    val inventory: Int = 100,
    val maxInventory: Int = 120,
    val customerSatisfaction: Int = 82,
    val productivity: Double = 1.0,
    val purchasePrice: Double = 8000.0,
    val valuation: Double = 8000.0,
    val revenuePerHour: Double = 1450.0,
    val expensePerHour: Double = 520.0,
    val open24Hours: Boolean = false,
    val createdEpochMs: Long = System.currentTimeMillis()
) {
    val netProfitPerHour: Double
        get() = revenuePerHour - expensePerHour
}

data class Employee(
    val id: String,
    val name: String,
    val role: EmployeeRole,
    val businessId: String,
    val salaryPerHour: Double,
    val skill: Int,
    val productivity: Int,
    val experience: Int,
    val performance: Int,
    val satisfaction: Int,
    val attendance: Int = 97,
    val level: Int = 1
)

data class HeadquartersTier(
    val level: Int,
    val title: String,
    val subtitle: String,
    val upgradeCost: Double,
    val revenueBonusPct: Int,
    val reputationBonus: Int,
    val departmentsUnlocked: List<String>
)

data class CityPlot(
    val id: String,
    val label: String,
    val district: String,
    val worldX: Float,
    val worldZ: Float,
    val pricePremium: Double
)

data class CompetitorCompany(
    val id: String,
    val name: String,
    val industry: IndustryType,
    val cityId: String,
    val capital: Double,
    val marketSharePct: Double,
    val reputation: Int,
    val strategy: String,
    val buyoutPrice: Double,
    val annualProfit: Double,
    val acquired: Boolean = false
)

data class EconomicEvent(
    val id: String,
    val title: String,
    val description: String,
    val demandMultiplier: Double,
    val expenseMultiplier: Double,
    val remainingTicks: Int,
    val positive: Boolean
)

data class PropertyAsset(
    val id: String,
    val title: String,
    val cityId: String,
    val category: String,
    val purchasePrice: Double,
    val rentPerHour: Double,
    val appreciationPct: Double
)

data class LifestyleAsset(
    val id: String,
    val title: String,
    val category: String,
    val price: Double,
    val reputationGain: Int,
    val prestigeScore: Int
)

data class LoanOffer(
    val id: String,
    val bankName: String,
    val principal: Double,
    val interestRatePct: Double,
    val minReputation: Int
)

data class InvestmentInstrument(
    val id: String,
    val ticker: String,
    val name: String,
    val sector: String,
    val unitPrice: Double,
    val expectedYieldPct: Double,
    val volatility: String
)

data class InvestmentHolding(
    val instrumentId: String,
    val shares: Int,
    val avgBuyPrice: Double
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCash: Double,
    val rewardGold: Int
)

data class TransactionEntry(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val income: Boolean,
    val cityId: String,
    val timestampMs: Long
)

data class NotificationEntry(
    val id: String,
    val title: String,
    val message: String,
    val timestampMs: Long,
    val positive: Boolean = true
)

data class OfflineEarningsSummary(
    val elapsedMinutes: Long,
    val grossRevenue: Double,
    val operatingExpenses: Double,
    val netProfit: Double,
    val cappedAtEightHours: Boolean,
    val eventHeadline: String
)

data class GameSettings(
    val masterVolume: Float = 0.90f,
    val musicVolume: Float = 0.48f,
    val cityAmbienceVolume: Float = 0.45f,
    val businessAmbienceVolume: Float = 0.45f,
    val sfxVolume: Float = 0.78f,
    val cinematicVolume: Float = 0.85f,
    val isMuted: Boolean = false,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetSixtyFps: Boolean = true,
    val cameraSensitivity: Float = 1.0f,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val language: String = "English",
    val onboardingCompleted: Boolean = false,
    val tutorialCompleted: Boolean = false
)

data class EmpireGameState(
    val ceoName: String = "Founder",
    val companyName: String = "Apex Global",
    val level: Int = 1,
    val xp: Int = 0,
    val reputation: Int = 15,
    val cash: Double = 25000.0,
    val gold: Int = 50,
    val hqLevel: Int = 1,
    val activeCityId: String = "dubai",
    val loanBalance: Double = 0.0,
    val timeOfDay: Float = 0.78f, // 0..1 (dusk/golden hour -> night skyline)
    val unlockedCities: List<String> = listOf("dubai"),
    val unlockedAchievements: List<String> = emptyList(),
    val ownedLuxuryIds: List<String> = emptyList(),
    val ownedPropertyIds: List<String> = emptyList(),
    val businesses: List<OwnedBusiness> = emptyList(),
    val employees: List<Employee> = emptyList(),
    val candidates: List<Employee> = emptyList(),
    val competitors: List<CompetitorCompany> = emptyList(),
    val investments: List<InvestmentHolding> = emptyList(),
    val transactions: List<TransactionEntry> = emptyList(),
    val notifications: List<NotificationEntry> = emptyList(),
    val activeEvent: EconomicEvent? = null,
    val cashHistory: List<Double> = listOf(25000.0, 25000.0, 25000.0, 25000.0),
    val investmentPrices: Map<String, Double> = emptyMap(),
    val lastDividendEpochMs: Long = 0L,
    val lastActiveTimestampMs: Long = System.currentTimeMillis(),
    val pendingOfflineSummary: OfflineEarningsSummary? = null,
    val tutorialStep: Int = 0
) {
    val totalPropertyRentPerHour: Double
        get() = ownedPropertyIds.sumOf { id ->
            com.example.game.EmpireCatalog.properties.firstOrNull { it.id == id }?.rentPerHour ?: 0.0
        }

    val totalInvestmentDividendPerHour: Double
        get() = investments.sumOf { holding ->
            val inst = com.example.game.EmpireCatalog.investments.firstOrNull { it.id == holding.instrumentId }
            if (inst != null && holding.shares > 0) {
                val unitPrice = investmentPrices[inst.id] ?: inst.unitPrice
                holding.shares * unitPrice * (inst.expectedYieldPct / 100.0) / 24.0
            } else 0.0
        }

    val totalRevenuePerHour: Double
        get() = businesses.sumOf { it.revenuePerHour } +
            totalPropertyRentPerHour +
            totalInvestmentDividendPerHour

    val hqPayrollPerHour: Double
        get() = employees.filter { it.businessId.isBlank() }.sumOf { it.salaryPerHour }

    val hourlyLoanInterest: Double
        get() = loanBalance * 0.015

    val totalExpensePerHour: Double
        get() = businesses.sumOf { it.expensePerHour } +
            hqPayrollPerHour +
            hourlyLoanInterest

    val netProfitPerHour: Double
        get() = totalRevenuePerHour - totalExpensePerHour

    val businessValuationTotal: Double
        get() = businesses.sumOf { it.valuation }

    val propertyValueTotal: Double
        get() = ownedPropertyIds.sumOf { id ->
            com.example.game.EmpireCatalog.properties.firstOrNull { it.id == id }?.purchasePrice ?: 0.0
        }

    val luxuryValueTotal: Double
        get() = ownedLuxuryIds.sumOf { id ->
            com.example.game.EmpireCatalog.lifestyleAssets.firstOrNull { it.id == id }?.price ?: 0.0
        }

    val investmentValueTotal: Double
        get() = investments.sumOf { h ->
            val fallback = com.example.game.EmpireCatalog.investments.firstOrNull { it.id == h.instrumentId }?.unitPrice ?: h.avgBuyPrice
            val price = investmentPrices[h.instrumentId] ?: fallback
            h.shares * price
        }

    val totalAssets: Double
        get() = cash + businessValuationTotal + propertyValueTotal + luxuryValueTotal + investmentValueTotal

    val netWorth: Double
        get() = (totalAssets - loanBalance).coerceAtLeast(0.0)

    val empireRank: String
        get() = when {
            netWorth >= 1_000_000_000.0 -> "Global Sovereign"
            netWorth >= 100_000_000.0 -> "Titan Magnate"
            netWorth >= 10_000_000.0 -> "Multinational Mogul"
            netWorth >= 1_000_000.0 -> "Empire Millionaire"
            netWorth >= 250_000.0 -> "Executive Director"
            netWorth >= 75_000.0 -> "Venture Founder"
            else -> "Startup Entrepreneur"
        }

    val xpForNextLevel: Int
        get() = level * 250
}

// --- Firestore DTOs (Strict parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class CloudProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ceoName: String = "Founder",
    val companyName: String = "Apex Global",
    val email: String = "",
    val level: Long = 1L,
    val xp: Long = 0L,
    val reputation: Long = 15L,
    val cash: Double = 25000.0,
    val gold: Long = 50L,
    val netWorth: Double = 25000.0,
    val hqLevel: Long = 1L,
    val activeCityId: String = "dubai",
    val loanBalance: Double = 0.0,
    val unlockedCities: List<String> = listOf("dubai"),
    val unlockedAchievements: List<String> = emptyList(),
    val ownedLuxuryIds: List<String> = emptyList(),
    val ownedPropertyIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBusinessDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val industry: String = IndustryType.RETAIL.name,
    val typeId: String = "",
    val cityId: String = "dubai",
    val plotId: String = "",
    val level: Long = 1L,
    val priceMultiplier: Double = 1.0,
    val inventory: Long = 100L,
    val maxInventory: Long = 120L,
    val customerSatisfaction: Long = 80L,
    val productivity: Double = 1.0,
    val purchasePrice: Double = 0.0,
    val valuation: Double = 0.0,
    val revenuePerHour: Double = 0.0,
    val expensePerHour: Double = 0.0,
    val open24Hours: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudEmployeeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val role: String = EmployeeRole.SALES_EXECUTIVE.name,
    val businessId: String = "",
    val salaryPerHour: Double = 90.0,
    val skill: Long = 70L,
    val productivity: Long = 70L,
    val experience: Long = 30L,
    val performance: Long = 75L,
    val satisfaction: Long = 85L,
    val level: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val income: Boolean = true,
    val cityId: String = "dubai",
    @ServerTimestamp val createdAt: Timestamp? = null
)
