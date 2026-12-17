package com.example.game

import com.example.core.models.AchievementDef
import com.example.core.models.BusinessBlueprint
import com.example.core.models.CityConfig
import com.example.core.models.CityPlot
import com.example.core.models.CompetitorCompany
import com.example.core.models.EconomicEvent
import com.example.core.models.Employee
import com.example.core.models.EmployeeRole
import com.example.core.models.HeadquartersTier
import com.example.core.models.IndustryType
import com.example.core.models.InvestmentInstrument
import com.example.core.models.LifestyleAsset
import com.example.core.models.LoanOffer
import com.example.core.models.PropertyAsset
import kotlin.random.Random

object EmpireCatalog {

    val cities: List<CityConfig> = listOf(
        CityConfig(
            id = "dubai",
            name = "Dubai",
            country = "UAE",
            specialty = "Luxury, Tourism & Real Estate",
            unlockCost = 0.0,
            requiredLevel = 1,
            costMultiplier = 1.0,
            demandMultipliers = mapOf(
                IndustryType.RETAIL to 1.15,
                IndustryType.FOOD_HOSPITALITY to 1.25,
                IndustryType.TECHNOLOGY to 1.10,
                IndustryType.REAL_ESTATE to 1.35,
                IndustryType.LUXURY to 1.40,
                IndustryType.AVIATION to 1.30
            ),
            latitudeDeg = 25.2048f,
            longitudeDeg = 55.2708f,
            competitionIntensity = 2
        ),
        CityConfig(
            id = "mumbai",
            name = "Mumbai",
            country = "India",
            specialty = "Retail, Finance & Services",
            unlockCost = 45_000.0,
            requiredLevel = 2,
            costMultiplier = 0.85,
            demandMultipliers = mapOf(
                IndustryType.RETAIL to 1.35,
                IndustryType.FOOD_HOSPITALITY to 1.20,
                IndustryType.TECHNOLOGY to 1.28,
                IndustryType.FINANCE to 1.30,
                IndustryType.LOGISTICS to 1.22
            ),
            latitudeDeg = 19.0760f,
            longitudeDeg = 72.8777f,
            competitionIntensity = 3
        ),
        CityConfig(
            id = "singapore",
            name = "Singapore",
            country = "Singapore",
            specialty = "Logistics, Finance & Trade",
            unlockCost = 140_000.0,
            requiredLevel = 3,
            costMultiplier = 1.20,
            demandMultipliers = mapOf(
                IndustryType.LOGISTICS to 1.45,
                IndustryType.FINANCE to 1.35,
                IndustryType.TECHNOLOGY to 1.30,
                IndustryType.ENERGY to 1.20
            ),
            latitudeDeg = 1.3521f,
            longitudeDeg = 103.8198f,
            competitionIntensity = 3
        ),
        CityConfig(
            id = "london",
            name = "London",
            country = "United Kingdom",
            specialty = "Finance, Hospitality & Real Estate",
            unlockCost = 320_000.0,
            requiredLevel = 4,
            costMultiplier = 1.30,
            demandMultipliers = mapOf(
                IndustryType.FINANCE to 1.42,
                IndustryType.REAL_ESTATE to 1.32,
                IndustryType.FOOD_HOSPITALITY to 1.22,
                IndustryType.LUXURY to 1.28
            ),
            latitudeDeg = 51.5072f,
            longitudeDeg = -0.1276f,
            competitionIntensity = 4
        ),
        CityConfig(
            id = "new_york",
            name = "New York",
            country = "United States",
            specialty = "Finance, Technology & Luxury",
            unlockCost = 650_000.0,
            requiredLevel = 5,
            costMultiplier = 1.45,
            demandMultipliers = mapOf(
                IndustryType.FINANCE to 1.50,
                IndustryType.TECHNOLOGY to 1.42,
                IndustryType.LUXURY to 1.38,
                IndustryType.AVIATION to 1.25
            ),
            latitudeDeg = 40.7128f,
            longitudeDeg = -74.0060f,
            competitionIntensity = 5
        ),
        CityConfig(
            id = "tokyo",
            name = "Tokyo",
            country = "Japan",
            specialty = "Technology, Manufacturing & Retail",
            unlockCost = 1_100_000.0,
            requiredLevel = 6,
            costMultiplier = 1.40,
            demandMultipliers = mapOf(
                IndustryType.TECHNOLOGY to 1.50,
                IndustryType.MANUFACTURING to 1.45,
                IndustryType.RETAIL to 1.32,
                IndustryType.ENERGY to 1.28
            ),
            latitudeDeg = 35.6762f,
            longitudeDeg = 139.6503f,
            competitionIntensity = 4
        )
    )

    val dubaiPlots: List<CityPlot> = listOf(
        CityPlot("plot_marina_1", "Marina Promenade A1", "Dubai Marina", -5.2f, -2.5f, 1.0),
        CityPlot("plot_downtown_1", "Downtown Boulevard", "Downtown Dubai", -2.2f, -4.5f, 1.15),
        CityPlot("plot_difc_1", "DIFC Gate Plaza", "DIFC Financial", 2.8f, -4.2f, 1.25),
        CityPlot("plot_jumeirah_1", "Jumeirah Bay Strip", "Jumeirah Waterfront", -5.5f, 2.2f, 1.10),
        CityPlot("plot_creek_1", "Creek Harbor Hub", "Dubai Creek", 4.8f, 1.8f, 1.05),
        CityPlot("plot_silicon_1", "Silicon Oasis Park", "Tech Corridor", 1.8f, 4.5f, 1.12),
        CityPlot("plot_airport_1", "Al Maktoum Cargo Gate", "Aviation Zone", 6.2f, -3.0f, 1.30),
        CityPlot("plot_palm_1", "Palm Crescent Pier", "Palm Island", -2.0f, 4.8f, 1.35)
    )

    val businessBlueprints: List<BusinessBlueprint> = listOf(
        // MVP 3 Initial Playable Businesses (Level 1)
        BusinessBlueprint(
            typeId = "convenience_store",
            title = "Convenience Store",
            industry = IndustryType.RETAIL,
            description = "24/7 urban mini-mart serving daily essentials with steady cash flow.",
            purchasePrice = 8_000.0,
            setupCost = 1_500.0,
            baseRevenuePerHour = 1_650.0,
            baseExpensePerHour = 620.0,
            maxInventory = 150,
            requiredStaff = 1,
            requiredLevel = 1,
            riskFactor = "Low"
        ),
        BusinessBlueprint(
            typeId = "artisan_cafe",
            title = "Cafe",
            industry = IndustryType.FOOD_HOSPITALITY,
            description = "Boutique specialty coffee house & lounge popular with executives.",
            purchasePrice = 14_000.0,
            setupCost = 2_500.0,
            baseRevenuePerHour = 2_750.0,
            baseExpensePerHour = 1_020.0,
            maxInventory = 180,
            requiredStaff = 2,
            requiredLevel = 1,
            riskFactor = "Low-Med"
        ),
        BusinessBlueprint(
            typeId = "tech_startup",
            title = "Technology Startup",
            industry = IndustryType.TECHNOLOGY,
            description = "Agile SaaS & enterprise cloud studio with high margin scalability.",
            purchasePrice = 22_000.0,
            setupCost = 4_000.0,
            baseRevenuePerHour = 4_600.0,
            baseExpensePerHour = 1_750.0,
            maxInventory = 200,
            requiredStaff = 2,
            requiredLevel = 1,
            riskFactor = "Medium"
        ),
        // Expandable Multi-Industry Portfolio
        BusinessBlueprint(
            typeId = "luxury_boutique",
            title = "Luxury Fashion Flagship",
            industry = IndustryType.LUXURY,
            description = "High-margin designer boutique catering to VIP clientele.",
            purchasePrice = 65_000.0,
            setupCost = 12_000.0,
            baseRevenuePerHour = 11_800.0,
            baseExpensePerHour = 4_200.0,
            maxInventory = 240,
            requiredStaff = 3,
            requiredLevel = 2,
            riskFactor = "Medium"
        ),
        BusinessBlueprint(
            typeId = "express_logistics",
            title = "Express Logistics Hub",
            industry = IndustryType.LOGISTICS,
            description = "Automated fulfillment and regional fleet dispatch center.",
            purchasePrice = 95_000.0,
            setupCost = 18_000.0,
            baseRevenuePerHour = 16_900.0,
            baseExpensePerHour = 6_400.0,
            maxInventory = 400,
            requiredStaff = 4,
            requiredLevel = 2,
            riskFactor = "Medium"
        ),
        BusinessBlueprint(
            typeId = "commercial_tower",
            title = "Commercial Office Tower",
            industry = IndustryType.REAL_ESTATE,
            description = "Prime Grade-A corporate leasing asset in the financial core.",
            purchasePrice = 180_000.0,
            setupCost = 25_000.0,
            baseRevenuePerHour = 29_500.0,
            baseExpensePerHour = 8_900.0,
            maxInventory = 300,
            requiredStaff = 3,
            requiredLevel = 3,
            riskFactor = "Low"
        ),
        BusinessBlueprint(
            typeId = "smart_factory",
            title = "Automated Manufacturing Plant",
            industry = IndustryType.MANUFACTURING,
            description = "Precision consumer electronics and industrial assembly line.",
            purchasePrice = 280_000.0,
            setupCost = 45_000.0,
            baseRevenuePerHour = 46_000.0,
            baseExpensePerHour = 16_500.0,
            maxInventory = 600,
            requiredStaff = 5,
            requiredLevel = 4,
            riskFactor = "Med-High"
        ),
        BusinessBlueprint(
            typeId = "asset_management",
            title = "Asset Management Firm",
            industry = IndustryType.FINANCE,
            description = "Institutional wealth advisory and capital markets desk.",
            purchasePrice = 420_000.0,
            setupCost = 60_000.0,
            baseRevenuePerHour = 72_000.0,
            baseExpensePerHour = 23_000.0,
            maxInventory = 350,
            requiredStaff = 4,
            requiredLevel = 4,
            riskFactor = "High"
        ),
        BusinessBlueprint(
            typeId = "solar_grid",
            title = "Clean Energy Array",
            industry = IndustryType.ENERGY,
            description = "Utility-scale solar generation and municipal power storage.",
            purchasePrice = 620_000.0,
            setupCost = 85_000.0,
            baseRevenuePerHour = 104_000.0,
            baseExpensePerHour = 31_000.0,
            maxInventory = 500,
            requiredStaff = 5,
            requiredLevel = 5,
            riskFactor = "Low-Med"
        ),
        BusinessBlueprint(
            typeId = "private_aviation",
            title = "Private Charter Aviation",
            industry = IndustryType.AVIATION,
            description = "Executive jet fleet operating transcontinental VIP corridors.",
            purchasePrice = 950_000.0,
            setupCost = 140_000.0,
            baseRevenuePerHour = 162_000.0,
            baseExpensePerHour = 54_000.0,
            maxInventory = 250,
            requiredStaff = 6,
            requiredLevel = 6,
            riskFactor = "High"
        )
    )

    val headquartersTiers: List<HeadquartersTier> = listOf(
        HeadquartersTier(
            level = 1,
            title = "Small Rented Office",
            subtitle = "Marina Co-Work Suite 4B",
            upgradeCost = 0.0,
            revenueBonusPct = 0,
            reputationBonus = 0,
            departmentsUnlocked = listOf("Founder Desk", "Reception Nook")
        ),
        HeadquartersTier(
            level = 2,
            title = "Modern Business Office",
            subtitle = "Executive Loft — Business Bay",
            upgradeCost = 35_000.0,
            revenueBonusPct = 8,
            reputationBonus = 6,
            departmentsUnlocked = listOf("Reception", "Executive Office", "Employee Workspace", "HR Desk")
        ),
        HeadquartersTier(
            level = 3,
            title = "Corporate Office Floor",
            subtitle = "28th Floor — DIFC Financial Tower",
            upgradeCost = 120_000.0,
            revenueBonusPct = 18,
            reputationBonus = 12,
            departmentsUnlocked = listOf("Boardroom", "Finance Dept", "HR Dept", "Operations Dept")
        ),
        HeadquartersTier(
            level = 4,
            title = "Premium Headquarters",
            subtitle = "Apex Glass Pavilion",
            upgradeCost = 380_000.0,
            revenueBonusPct = 30,
            reputationBonus = 20,
            departmentsUnlocked = listOf("CEO Cabin", "Global War Room", "Investor Lounge", "Conference Wing")
        ),
        HeadquartersTier(
            level = 5,
            title = "Corporate Skyscraper",
            subtitle = "88-Story Branded Landmark Spire",
            upgradeCost = 1_200_000.0,
            revenueBonusPct = 48,
            reputationBonus = 32,
            departmentsUnlocked = listOf("Sky Deck Helipad", "Executive Penthouse", "M&A War Room")
        ),
        HeadquartersTier(
            level = 6,
            title = "International Empire HQ",
            subtitle = "Sovereign Megatall World Command",
            upgradeCost = 4_500_000.0,
            revenueBonusPct = 75,
            reputationBonus = 50,
            departmentsUnlocked = listOf("All Global Divisions", "Sovereign Summit Hall", "Orbital Telemetry")
        )
    )

    val initialCompetitors: List<CompetitorCompany> = listOf(
        CompetitorCompany(
            id = "comp_oasis_retail",
            name = "Oasis Retail Group",
            industry = IndustryType.RETAIL,
            cityId = "dubai",
            capital = 110_000.0,
            marketSharePct = 24.5,
            reputation = 64,
            strategy = "Aggressive Discounting",
            buyoutPrice = 68_000.0,
            annualProfit = 145_000.0
        ),
        CompetitorCompany(
            id = "comp_crescent_roast",
            name = "Crescent Hospitality",
            industry = IndustryType.FOOD_HOSPITALITY,
            cityId = "dubai",
            capital = 195_000.0,
            marketSharePct = 19.0,
            reputation = 72,
            strategy = "Premium Experience",
            buyoutPrice = 125_000.0,
            annualProfit = 260_000.0
        ),
        CompetitorCompany(
            id = "comp_nexus_cloud",
            name = "Nexus Horizon Tech",
            industry = IndustryType.TECHNOLOGY,
            cityId = "singapore",
            capital = 480_000.0,
            marketSharePct = 28.0,
            reputation = 79,
            strategy = "R&D Disruption",
            buyoutPrice = 340_000.0,
            annualProfit = 680_000.0
        ),
        CompetitorCompany(
            id = "comp_meridian_cap",
            name = "Meridian Capital",
            industry = IndustryType.FINANCE,
            cityId = "london",
            capital = 1_450_000.0,
            marketSharePct = 31.0,
            reputation = 86,
            strategy = "Hostile Takeover",
            buyoutPrice = 980_000.0,
            annualProfit = 1_850_000.0
        )
    )

    val properties: List<PropertyAsset> = listOf(
        PropertyAsset("prop_marina_apt", "Marina Waterfront Suite", "dubai", "Residential", 48_000.0, 920.0, 6.5),
        PropertyAsset("prop_difc_retail", "DIFC Ground Retail Arcade", "dubai", "Commercial", 135_000.0, 2_850.0, 8.0),
        PropertyAsset("prop_bkc_plaza", "BKC FinTech Plaza", "mumbai", "Office Tower", 290_000.0, 6_400.0, 9.5),
        PropertyAsset("prop_bay_loft", "Marina Bay Sky Loft", "singapore", "Luxury Apartment", 520_000.0, 11_200.0, 11.0),
        PropertyAsset("prop_mayfair", "Mayfair Heritage Townhouse", "london", "Commercial", 980_000.0, 21_500.0, 10.5)
    )

    val lifestyleAssets: List<LifestyleAsset> = listOf(
        LifestyleAsset("lux_watch", "Tourbillon Executive Chronometer", "Premium Watch", 18_000.0, 4, 150),
        LifestyleAsset("lux_supercar", "Aurelia V12 Hypercar", "Supercar", 185_000.0, 8, 650),
        LifestyleAsset("lux_penthouse", "Skyline Royal Penthouse", "Mansion", 620_000.0, 14, 1800),
        LifestyleAsset("lux_yacht", "140ft Sovereign Motor Yacht", "Yacht", 1_950_000.0, 20, 4200),
        LifestyleAsset("lux_jet", "Gulfstream Transcontinental Jet", "Private Jet", 4_800_000.0, 28, 9500)
    )

    val loanOffers: List<LoanOffer> = listOf(
        LoanOffer("loan_seed", "Emirates Venture Credit", 25_000.0, 4.5, 10),
        LoanOffer("loan_growth", "Gulf Commercial Bank", 100_000.0, 6.0, 25),
        LoanOffer("loan_syndicate", "Global Sovereign Syndicate", 500_000.0, 7.5, 50)
    )

    val investments: List<InvestmentInstrument> = listOf(
        InvestmentInstrument("inv_dxb_reit", "DXBR", "Dubai Prime REIT", "Real Estate", 120.0, 8.4, "Low"),
        InvestmentInstrument("inv_aether_ai", "AETH", "Aether Compute ETF", "Technology", 245.0, 14.2, "Medium"),
        InvestmentInstrument("inv_helios_en", "HLOS", "Helios Solar Bonds", "Energy", 95.0, 6.8, "Low"),
        InvestmentInstrument("inv_omni_fx", "OMNI", "Global Trade Index", "Logistics", 180.0, 11.0, "Medium")
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("ach_first_biz", "First Business", "Establish your very first operating enterprise.", 5_000.0, 15),
        AchievementDef("ach_first_emp", "First Employee", "Recruit your first specialist into the company.", 3_500.0, 10),
        AchievementDef("ach_100k", "First $100K", "Cross $100,000 in total empire net worth.", 12_000.0, 25),
        AchievementDef("ach_millionaire", "Millionaire", "Reach $1,000,000 net worth.", 50_000.0, 75),
        AchievementDef("ach_global", "First International Branch", "Unlock a second global city market.", 25_000.0, 40),
        AchievementDef("ach_acquisition", "First Acquisition", "Acquire a rival company.", 40_000.0, 60),
        AchievementDef("ach_hq_3", "Corporate Powerhouse", "Upgrade Headquarters to Level 3 or higher.", 20_000.0, 35),
        AchievementDef("ach_conglomerate", "Global Conglomerate", "Operate 5 or more active businesses.", 75_000.0, 100)
    )

    val economicEvents: List<EconomicEvent> = listOf(
        EconomicEvent("evt_boom", "Global Market Boom", "Consumer spending surges across retail & tech (+25% demand).", 1.25, 1.0, 18, true),
        EconomicEvent("evt_tourism", "Dubai Expo Surge", "International tourism boosts hospitality & luxury (+30% demand).", 1.30, 1.02, 16, true),
        EconomicEvent("evt_supply", "Supply Chain Crunch", "Wholesale logistics costs tighten operating margins (+18% expenses).", 0.96, 1.18, 14, false),
        EconomicEvent("evt_recession", "Brief Market Cooling", "Investors pause discretionary purchases (-15% demand).", 0.85, 1.05, 12, false),
        EconomicEvent("evt_efficiency", "Digital Trade Accord", "Lower regulatory fees reduce overhead (-12% expenses).", 1.08, 0.88, 16, true)
    )

    private val firstNames = listOf(
        "Layla", "Tariq", "Aria", "Zayd", "Elena", "Marcus", "Nadia", "Rohan", "Kenji", "Sophia", "Omar", "Chloe"
    )
    private val lastNames = listOf(
        "Al-Mansoor", "Khoury", "Vance", "Patel", "Chen", "Sterling", "Haddad", "Tanaka", "Moreau", "Al-Fayed"
    )

    fun generateCandidates(playerLevel: Int, count: Int = 6): List<Employee> {
        val availableRoles = EmployeeRole.entries.filter { it.unlockLevel <= (playerLevel + 1) }
        return List(count) { idx ->
            val role = availableRoles[idx % availableRoles.size]
            val skill = Random.nextInt(64, 96)
            val prod = Random.nextInt(65, 95)
            val exp = Random.nextInt(15, 85)
            val salaryVariance = Random.nextDouble(0.92, 1.12)
            Employee(
                id = "cand_${System.nanoTime()}_$idx",
                name = "${firstNames.random()} ${lastNames.random()}",
                role = role,
                businessId = "",
                salaryPerHour = (role.baseSalaryPerHour * salaryVariance).toInt().toDouble(),
                skill = skill,
                productivity = prod,
                experience = exp,
                performance = ((skill + prod) / 2),
                satisfaction = 88,
                attendance = Random.nextInt(94, 100),
                level = 1
            )
        }
    }
}
