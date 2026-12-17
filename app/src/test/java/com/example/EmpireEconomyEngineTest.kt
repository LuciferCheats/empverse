package com.example

import com.example.core.graphics.DubaiCityRenderer
import com.example.core.models.EconomicEvent
import com.example.core.models.EmpireGameState
import com.example.core.models.Employee
import com.example.core.models.EmployeeRole
import com.example.core.models.IndustryType
import com.example.core.models.OwnedBusiness
import com.example.game.EmpireCatalog
import com.example.game.EmpireEconomyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EmpireEconomyEngineTest {

    private fun sampleStore(
        level: Int = 1,
        priceMultiplier: Double = 1.0,
        inventory: Int = 120,
        open24Hours: Boolean = false
    ): OwnedBusiness {
        return OwnedBusiness(
            id = "biz_1",
            name = "Marina Convenience",
            industry = IndustryType.RETAIL,
            typeId = "convenience_store",
            cityId = "dubai",
            plotId = "plot_marina_1",
            level = level,
            priceMultiplier = priceMultiplier,
            inventory = inventory,
            maxInventory = 150,
            purchasePrice = 8_000.0,
            open24Hours = open24Hours
        )
    }

    private fun staffMember(
        id: String = "emp_1",
        role: EmployeeRole = EmployeeRole.MARKETING_MANAGER,
        businessId: String = "biz_1",
        salary: Double = role.baseSalaryPerHour,
        skill: Int = 90,
        productivity: Int = 85,
        satisfaction: Int = 88
    ): Employee {
        return Employee(
            id = id,
            name = "Layla Al-Mansoor",
            role = role,
            businessId = businessId,
            salaryPerHour = salary,
            skill = skill,
            productivity = productivity,
            experience = 60,
            performance = (skill + productivity + satisfaction) / 3,
            satisfaction = satisfaction
        )
    }

    @Test
    fun `recalculateBusiness increases revenue with staff, HQ upgrade, and 24h mode`() {
        val blueprint = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        val dubai = EmpireCatalog.cities.first { it.id == "dubai" }
        val baseBiz = sampleStore()

        val baseResult = EmpireEconomyEngine.recalculateBusiness(
            biz = baseBiz,
            blueprint = blueprint,
            city = dubai,
            assignedStaff = emptyList(),
            hqLevel = 1,
            activeEvent = null
        )

        val staff = listOf(staffMember(businessId = "biz_1", salary = 185.0))

        val boostedResult = EmpireEconomyEngine.recalculateBusiness(
            biz = baseBiz.copy(level = 3, open24Hours = true),
            blueprint = blueprint,
            city = dubai,
            assignedStaff = staff,
            hqLevel = 3,
            activeEvent = null
        )

        assertTrue(boostedResult.revenuePerHour > baseResult.revenuePerHour * 2.0)
        assertTrue(boostedResult.valuation > baseResult.valuation)
        assertTrue(boostedResult.productivity > baseResult.productivity)
        assertTrue(boostedResult.expensePerHour > 185.0)
    }

    @Test
    fun `recalculateBusiness severely penalizes zero inventory and overpricing`() {
        val blueprint = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        val dubai = EmpireCatalog.cities.first { it.id == "dubai" }

        val healthy = EmpireEconomyEngine.recalculateBusiness(
            biz = sampleStore(inventory = 120, priceMultiplier = 1.0),
            blueprint = blueprint,
            city = dubai,
            assignedStaff = emptyList(),
            hqLevel = 1,
            activeEvent = null
        )

        val outOfStock = EmpireEconomyEngine.recalculateBusiness(
            biz = sampleStore(inventory = 0, priceMultiplier = 2.0),
            blueprint = blueprint,
            city = dubai,
            assignedStaff = emptyList(),
            hqLevel = 1,
            activeEvent = null
        )

        assertTrue(outOfStock.revenuePerHour < healthy.revenuePerHour * 0.35)
        assertTrue(outOfStock.customerSatisfaction < healthy.customerSatisfaction)
    }

    @Test
    fun `recalculateBusiness reflects economic event multipliers`() {
        val blueprint = EmpireCatalog.businessBlueprints.first { it.typeId == "artisan_cafe" }
        val dubai = EmpireCatalog.cities.first { it.id == "dubai" }
        val cafe = OwnedBusiness(
            id = "cafe_1",
            name = "Marina Roast",
            industry = IndustryType.FOOD_HOSPITALITY,
            typeId = "artisan_cafe",
            cityId = "dubai",
            plotId = "plot_downtown_1",
            purchasePrice = 14_000.0
        )

        val neutral = EmpireEconomyEngine.recalculateBusiness(cafe, blueprint, dubai, emptyList(), 1, null)
        val boom = EconomicEvent("evt_boom", "Boom", "Surge", 1.30, 0.90, 10, true)
        val boosted = EmpireEconomyEngine.recalculateBusiness(cafe, blueprint, dubai, emptyList(), 1, boom)

        assertEquals(neutral.revenuePerHour * 1.30, boosted.revenuePerHour, 0.01)
        assertEquals(neutral.expensePerHour * 0.90, boosted.expensePerHour, 0.01)
    }

    @Test
    fun `establishBusiness deducts launch cost, prevents plot collision, and grants first business reward`() {
        val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        val plot1 = EmpireCatalog.dubaiPlots.first { it.id == "plot_marina_1" }
        val plot2 = EmpireCatalog.dubaiPlots.first { it.id == "plot_downtown_1" }
        val initial = EmpireGameState(cash = 50_000.0, level = 1)

        val firstRes = EmpireEconomyEngine.establishBusiness(initial, storeBp, "Marina Mart", plot1.id, nowEpochMs = 1_000L)
        assertTrue(firstRes.succeeded)
        assertEquals(1, firstRes.state.businesses.size)
        assertEquals("plot_marina_1", firstRes.state.businesses.first().plotId)
        assertTrue(firstRes.state.unlockedAchievements.contains("ach_first_biz"))
        assertTrue(firstRes.state.xp > 0)
        assertEquals("EXPANSION", firstRes.transaction?.category)

        // Expected cash: 50_000 - launchCost(9_500) + ach_first_biz reward(5_000) = 45_500
        assertEquals(45_500.0, firstRes.state.cash, 0.01)

        // Second purchase targeting occupied plot1 automatically resolves a free plot instead of colliding
        val secondRes = EmpireEconomyEngine.establishBusiness(firstRes.state, storeBp, "Marina Two", plot1.id, nowEpochMs = 2_000L)
        assertTrue(secondRes.succeeded)
        assertEquals(2, secondRes.state.businesses.size)
        assertNotEquals("plot_marina_1", secondRes.state.businesses[1].plotId)

        // Level-gated business rejected cleanly
        val jetBp = EmpireCatalog.businessBlueprints.first { it.typeId == "private_aviation" }
        val lockedRes = EmpireEconomyEngine.establishBusiness(secondRes.state, jetBp, "Sky VIP", plot2.id, nowEpochMs = 3_000L)
        assertFalse(lockedRes.succeeded)
        assertEquals(secondRes.state.businesses.size, lockedRes.state.businesses.size)

        // Prime waterfront plot produces more revenue than base promenade plot at equal level
        val baseRev = firstRes.state.businesses.first().revenuePerHour
        val palmPlot = EmpireCatalog.dubaiPlots.first { it.id == "plot_palm_1" }
        val palmRes = EmpireEconomyEngine.establishBusiness(
            EmpireGameState(cash = 100_000.0, level = 1),
            storeBp,
            "Palm Mart",
            palmPlot.id,
            nowEpochMs = 4_000L
        )
        assertTrue(palmRes.state.businesses.first().revenuePerHour > baseRev)
    }

    @Test
    fun `upgrade, restock, pricing, 24h mode, and divestment update P&L and staff cleanly`() {
        val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        val launched = EmpireEconomyEngine.establishBusiness(
            EmpireGameState(cash = 80_000.0, level = 1),
            storeBp,
            "DIFC Mart",
            "plot_marina_1",
            nowEpochMs = 1_000L
        ).state
        val biz = launched.businesses.first()

        // Hire an accountant for this store (reduces operating & restock overhead)
        val accountant = staffMember(id = "cand_acc", role = EmployeeRole.ACCOUNTANT, businessId = "")
        val afterHire = EmpireEconomyEngine.hireCandidate(launched, accountant, biz.id, nowEpochMs = 2_000L).state
        val staffedBiz = afterHire.businesses.first()

        // Drain stock and verify restock cost reflects accountant cost reduction
        val lowStockState = afterHire.copy(
            businesses = afterHire.businesses.map { it.copy(inventory = 50) }
        )
        val restockCost = EmpireEconomyEngine.businessRestockCost(
            lowStockState.businesses.first(),
            storeBp,
            lowStockState.employees,
            emptyList()
        )
        assertTrue(restockCost < 100 * 12.0) // Accountant discount applied!
        val afterRestock = EmpireEconomyEngine.restockBusiness(lowStockState, staffedBiz.id, nowEpochMs = 3_000L)
        assertTrue(afterRestock.succeeded)
        assertEquals(staffedBiz.maxInventory, afterRestock.state.businesses.first().inventory)
        assertEquals("INVENTORY", afterRestock.transaction?.category)

        // Upgrade increases level, maxInventory, revenue, and valuation
        val upgradeRes = EmpireEconomyEngine.upgradeBusiness(afterRestock.state, staffedBiz.id, nowEpochMs = 4_000L)
        assertTrue(upgradeRes.succeeded)
        val upgradedBiz = upgradeRes.state.businesses.first()
        assertEquals(2, upgradedBiz.level)
        assertTrue(upgradedBiz.maxInventory > staffedBiz.maxInventory)
        assertTrue(upgradedBiz.revenuePerHour > staffedBiz.revenuePerHour)
        assertTrue(upgradedBiz.valuation > staffedBiz.valuation)

        // 24H mode scales revenue up
        val modeRes = EmpireEconomyEngine.toggleBusiness24Hours(upgradeRes.state, upgradedBiz.id)
        assertTrue(modeRes.succeeded)
        assertTrue(modeRes.state.businesses.first().open24Hours)
        assertTrue(modeRes.state.businesses.first().revenuePerHour > upgradedBiz.revenuePerHour)

        // Price elasticity adjustment updates multiplier & satisfaction
        val priceyRes = EmpireEconomyEngine.setBusinessPriceMultiplier(modeRes.state, upgradedBiz.id, 1.75)
        assertTrue(priceyRes.succeeded)
        assertEquals(1.75, priceyRes.state.businesses.first().priceMultiplier, 0.001)
        assertTrue(priceyRes.state.businesses.first().customerSatisfaction < modeRes.state.businesses.first().customerSatisfaction)

        // Selling business pays 90% valuation and returns assigned staff to HQ ("")
        val cashBeforeSell = priceyRes.state.cash
        val expectedProceeds = priceyRes.state.businesses.first().valuation * 0.90
        val sellRes = EmpireEconomyEngine.sellBusiness(priceyRes.state, upgradedBiz.id, nowEpochMs = 5_000L)
        assertTrue(sellRes.succeeded)
        assertTrue(sellRes.state.businesses.isEmpty())
        assertEquals("", sellRes.state.employees.first().businessId)
        assertEquals(cashBeforeSell + expectedProceeds, sellRes.state.cash, 0.01)
    }

    @Test
    fun `employee payroll, HQ synergy, training, and raises impact expenses and revenue without double counting`() {
        val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        val base = EmpireEconomyEngine.establishBusiness(
            EmpireGameState(cash = 100_000.0, level = 5),
            storeBp,
            "HQ Branch",
            "plot_marina_1",
            nowEpochMs = 1_000L
        ).state
        val bizId = base.businesses.first().id
        val cfoCand = staffMember(id = "cand_cfo", role = EmployeeRole.CFO, businessId = "", salary = 520.0, skill = 80, productivity = 75, satisfaction = 80)

        // Hire to Corporate HQ ("")
        val hiredHq = EmpireEconomyEngine.hireCandidate(base, cfoCand, "", nowEpochMs = 2_000L).state
        val cfo = hiredHq.employees.first()
        assertEquals("", cfo.businessId)
        // HQ synergy boosts business revenue even when assigned to HQ
        assertTrue(hiredHq.businesses.first().revenuePerHour > base.businesses.first().revenuePerHour)
        // Total expense includes HQ payroll accurately once (no double counting)
        assertEquals(
            hiredHq.businesses.first().expensePerHour + 520.0,
            hiredHq.totalExpensePerHour,
            0.01
        )

        // Reassign CFO directly to the branch
        val assigned = EmpireEconomyEngine.assignEmployee(hiredHq, cfo.id, bizId).state
        // Direct assignment gives stronger revenue boost than HQ share
        assertTrue(assigned.businesses.first().revenuePerHour > hiredHq.businesses.first().revenuePerHour)
        // Branch payroll moves inside business.expensePerHour and hqPayroll becomes 0 -> totalExpensePerHour stays balanced!
        assertEquals(0.0, assigned.hqPayrollPerHour, 0.01)
        assertEquals(assigned.businesses.first().expensePerHour, assigned.totalExpensePerHour, 0.01)

        // Training increases employee skill, level, and boosts business revenue
        val trained = EmpireEconomyEngine.trainEmployee(assigned, cfo.id, nowEpochMs = 3_000L)
        assertTrue(trained.succeeded)
        assertEquals(2, trained.state.employees.first().level)
        assertTrue(trained.state.employees.first().skill > cfo.skill)
        assertTrue(trained.state.businesses.first().revenuePerHour > assigned.businesses.first().revenuePerHour)
        assertEquals("TRAINING", trained.transaction?.category)

        // Raise increases salary AND satisfaction, boosting employee morale effectiveness
        val raised = EmpireEconomyEngine.giveEmployeeRaise(trained.state, cfo.id)
        assertTrue(raised.succeeded)
        val empAfterRaise = raised.state.employees.first()
        assertTrue(empAfterRaise.salaryPerHour > 520.0)
        assertTrue(empAfterRaise.satisfaction > 80)
        assertTrue(raised.state.businesses.first().revenuePerHour > trained.state.businesses.first().revenuePerHour)

        // Terminate removes employee and reduces expense immediately
        val terminated = EmpireEconomyEngine.terminateEmployee(raised.state, cfo.id)
        assertTrue(terminated.succeeded)
        assertTrue(terminated.state.employees.isEmpty())
        assertTrue(terminated.state.totalExpensePerHour < raised.state.totalExpensePerHour)
    }

    @Test
    fun `HQ upgrade, city expansion, and competitor acquisition drive global scaling`() {
        val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        var state = EmpireEconomyEngine.establishBusiness(
            EmpireGameState(
                cash = 500_000.0,
                level = 5,
                competitors = EmpireCatalog.initialCompetitors
            ),
            storeBp,
            "Dubai Core",
            "plot_marina_1",
            nowEpochMs = 1_000L
        ).state

        val revBeforeHq = state.businesses.first().revenuePerHour
        state = EmpireEconomyEngine.upgradeHeadquarters(state, nowEpochMs = 2_000L).state
        state = EmpireEconomyEngine.upgradeHeadquarters(state, nowEpochMs = 3_000L).state
        assertEquals(3, state.hqLevel)
        assertTrue(state.unlockedAchievements.contains("ach_hq_3"))
        assertTrue(state.businesses.first().revenuePerHour > revBeforeHq * 1.15)

        // Unlock Mumbai
        val mumbai = EmpireCatalog.cities.first { it.id == "mumbai" }
        val cityRes = EmpireEconomyEngine.unlockOrSelectCity(state, mumbai, nowEpochMs = 4_000L)
        assertTrue(cityRes.succeeded)
        state = cityRes.state
        assertEquals("mumbai", state.activeCityId)
        assertTrue(state.unlockedCities.contains("mumbai"))
        assertTrue(state.unlockedAchievements.contains("ach_global"))

        // Acquire Oasis Retail Group in Dubai (removes local rival competition penalty + adds division)
        val dubaiRevBeforeMna = state.businesses.first().revenuePerHour
        val mnaRes = EmpireEconomyEngine.acquireCompetitor(state, "comp_oasis_retail", nowEpochMs = 5_000L)
        assertTrue(mnaRes.succeeded)
        state = mnaRes.state
        assertTrue(state.competitors.first { it.id == "comp_oasis_retail" }.acquired)
        assertTrue(state.unlockedAchievements.contains("ach_acquisition"))
        assertEquals(2, state.businesses.size)
        // Dubai branch benefits from reduced local competition
        assertTrue(state.businesses.first().revenuePerHour > dubaiRevBeforeMna)
    }

    @Test
    fun `loans, dynamic investments, properties, luxury, gold, and dividend cooldown behave authentically`() {
        val state0 = EmpireGameState(cash = 100_000.0, gold = 50, reputation = 30)

        // Loan disbursement & interest drain
        val loanRes = EmpireEconomyEngine.takeLoan(state0, "loan_growth", nowEpochMs = 1_000L)
        assertTrue(loanRes.succeeded)
        assertEquals(200_000.0, loanRes.state.cash, 0.01)
        assertEquals(106_000.0, loanRes.state.loanBalance, 0.01)
        assertTrue(loanRes.state.hourlyLoanInterest > 0.0)

        // Partial repay reduces loanBalance and hourly interest
        val repayRes = EmpireEconomyEngine.repayLoan(loanRes.state, 56_000.0, nowEpochMs = 2_000L)
        assertTrue(repayRes.succeeded)
        assertEquals(50_000.0, repayRes.state.loanBalance, 0.01)

        // Investment exploit check: buying and immediately selling at same price grants ZERO free profit
        val buyInv = EmpireEconomyEngine.buyInvestment(repayRes.state, "inv_aether_ai", shares = 10, nowEpochMs = 3_000L)
        assertTrue(buyInv.succeeded)
        assertTrue(buyInv.state.totalInvestmentDividendPerHour > 0.0)
        val cashAfterBuy = buyInv.state.cash
        val instantSell = EmpireEconomyEngine.sellInvestment(buyInv.state, "inv_aether_ai", nowEpochMs = 3_100L)
        assertTrue(instantSell.succeeded)
        assertEquals(cashAfterBuy + 2_450.0, instantSell.state.cash, 0.01)

        // Market price appreciation generates genuine realized profit on sell
        val buyAgain = EmpireEconomyEngine.buyInvestment(instantSell.state, "inv_aether_ai", shares = 10, nowEpochMs = 4_000L).state
        val surgedMarket = buyAgain.copy(investmentPrices = mapOf("inv_aether_ai" to 300.0))
        val sellAtGain = EmpireEconomyEngine.sellInvestment(surgedMarket, "inv_aether_ai", nowEpochMs = 5_000L)
        assertTrue(sellAtGain.state.cash > buyAgain.cash + 2_999.0)

        // Property & Luxury purchases
        val propRes = EmpireEconomyEngine.purchaseProperty(sellAtGain.state, "prop_marina_apt", nowEpochMs = 6_000L)
        assertTrue(propRes.succeeded)
        assertTrue(propRes.state.totalPropertyRentPerHour > 0.0)

        val luxRes = EmpireEconomyEngine.purchaseLuxury(propRes.state, "lux_watch", nowEpochMs = 7_000L)
        assertTrue(luxRes.succeeded)
        assertTrue(luxRes.state.reputation > propRes.state.reputation)

        // Gold conversion (starting netWorth = 100k + loan proceeds - debt, etc.; let's assert net change cleanly)
        val goldBefore = luxRes.state.gold
        val cashBefore = luxRes.state.cash
        val goldRes = EmpireEconomyEngine.convertGoldToCash(luxRes.state, goldCost = 25, cashBonus = 15_000.0, nowEpochMs = 8_000L)
        assertTrue(goldRes.succeeded)
        val bonusGold = goldRes.unlockedAchievements.sumOf { it.rewardGold }
        val bonusCash = goldRes.unlockedAchievements.sumOf { it.rewardCash }
        assertEquals(goldBefore - 25 + bonusGold, goldRes.state.gold)
        assertEquals(cashBefore + 15_000.0 + bonusCash, goldRes.state.cash, 0.01)

        // Dividend payout & 30s cooldown enforcement
        val div1 = EmpireEconomyEngine.collectInstantDividend(goldRes.state, nowEpochMs = 100_000L)
        assertTrue(div1.succeeded)
        val divBlocked = EmpireEconomyEngine.collectInstantDividend(div1.state, nowEpochMs = 110_000L)
        assertFalse(divBlocked.succeeded)
        val div2 = EmpireEconomyEngine.collectInstantDividend(div1.state, nowEpochMs = 135_000L)
        assertTrue(div2.succeeded)
    }

    @Test
    fun `advanceSimulationTick consumes inventory, grows staff XP, moves markets, and triggers events`() {
        val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
        var state = EmpireEconomyEngine.establishBusiness(
            EmpireGameState(cash = 50_000.0, level = 2),
            storeBp,
            "Marina Tick Test",
            "plot_marina_1",
            nowEpochMs = 1_000L
        ).state
        val emp = staffMember(id = "emp_tick", role = EmployeeRole.SALES_EXECUTIVE, businessId = state.businesses.first().id)
        state = EmpireEconomyEngine.hireCandidate(state, emp, state.businesses.first().id, nowEpochMs = 2_000L).state

        val startCash = state.cash
        val startInv = state.businesses.first().inventory
        val startExp = state.employees.first().experience

        // Tick 10: cash earned + inventory consumed + sparkline recorded
        val tick10 = EmpireEconomyEngine.advanceSimulationTick(state, tickNumber = 10, nowEpochMs = 10_000L, random = Random(42))
        assertTrue(tick10.state.cash > startCash)
        assertTrue(tick10.state.businesses.first().inventory < startInv)
        assertTrue(tick10.state.cashHistory.size > state.cashHistory.size)

        // Tick 12: dynamic investment prices generated
        val tick12 = EmpireEconomyEngine.advanceSimulationTick(tick10.state, tickNumber = 12, nowEpochMs = 12_000L, random = Random(42))
        assertEquals(EmpireCatalog.investments.size, tick12.state.investmentPrices.size)

        // Tick 30: employee gains operational experience
        val tick30 = EmpireEconomyEngine.advanceSimulationTick(tick12.state, tickNumber = 30, nowEpochMs = 30_000L, random = Random(42))
        assertEquals(startExp + 1, tick30.state.employees.first().experience)

        // Tick 45: triggers an economic event immediately and applies it
        val tick45 = EmpireEconomyEngine.advanceSimulationTick(tick30.state, tickNumber = 45, nowEpochMs = 45_000L, random = Random(42))
        assertNotNull(tick45.state.activeEvent)
        assertNotNull(tick45.noticeTitle)
    }

    @Test
    fun `calculateOfflineEarnings enforces 8 hour cap and guards short or negative intervals`() {
        val biz = sampleStore().copy(revenuePerHour = 2_000.0, expensePerHour = 500.0)
        val lastActive = 1_000_000_000L
        val state = EmpireGameState(
            businesses = listOf(biz),
            lastActiveTimestampMs = lastActive
        )

        // Negative clock tamper -> null
        assertNull(EmpireEconomyEngine.calculateOfflineEarnings(state, lastActive - 600_000L))
        // Under 2 minutes -> null
        assertNull(EmpireEconomyEngine.calculateOfflineEarnings(state, lastActive + 90_000L))

        // 3 hours elapsed -> exact 3 hours
        val threeHours = EmpireEconomyEngine.calculateOfflineEarnings(state, lastActive + 180 * 60_000L)
        assertNotNull(threeHours)
        assertEquals(180L, threeHours!!.elapsedMinutes)
        assertEquals(false, threeHours.cappedAtEightHours)
        assertEquals(4_500.0, threeHours.netProfit, 0.01)

        // 24 hours elapsed -> capped at 8 hours (480 min)
        val twentyFourHours = EmpireEconomyEngine.calculateOfflineEarnings(state, lastActive + 1_440 * 60_000L)
        assertNotNull(twentyFourHours)
        assertEquals(480L, twentyFourHours!!.elapsedMinutes)
        assertEquals(true, twentyFourHours.cappedAtEightHours)
        assertEquals(12_000.0, twentyFourHours.netProfit, 0.01)
    }

    @Test
    fun `applyXpAndLevel handles multi-level promotion accurately`() {
        // Level 1 needs 250 XP, Level 2 needs 500 XP => 800 XP from L1 = L3 with 50 XP remaining
        val (newLevel, newXp) = EmpireEconomyEngine.applyXpAndLevel(1, 0, 800)
        assertEquals(3, newLevel)
        assertEquals(50, newXp)
    }

    @Test
    fun `evaluateAchievements unlocks milestones without duplicating existing ones`() {
        val state = EmpireGameState(
            cash = 150_000.0,
            hqLevel = 3,
            unlockedCities = listOf("dubai", "mumbai"),
            unlockedAchievements = listOf("ach_first_biz"),
            businesses = listOf(sampleStore()),
            employees = listOf(
                Employee(
                    id = "e1",
                    name = "Tariq Khoury",
                    role = EmployeeRole.ACCOUNTANT,
                    businessId = "biz_1",
                    salaryPerHour = 110.0,
                    skill = 80,
                    productivity = 80,
                    experience = 40,
                    performance = 80,
                    satisfaction = 88
                )
            )
        )

        val newlyUnlocked = EmpireEconomyEngine.evaluateAchievements(state)
        assertTrue(!newlyUnlocked.contains("ach_first_biz"))
        assertTrue(newlyUnlocked.contains("ach_first_emp"))
        assertTrue(newlyUnlocked.contains("ach_100k"))
        assertTrue(newlyUnlocked.contains("ach_global"))
        assertTrue(newlyUnlocked.contains("ach_hq_3"))
    }

    @Test
    fun `DubaiCityRenderer shortestAngleDelta wraps across 360 degree boundary cleanly`() {
        assertEquals(20f, DubaiCityRenderer.shortestAngleDelta(350f, 10f), 0.001f)
        assertEquals(-20f, DubaiCityRenderer.shortestAngleDelta(10f, 350f), 0.001f)
        assertEquals(0f, DubaiCityRenderer.shortestAngleDelta(180f, -180f), 0.001f)
        assertEquals(-90f, DubaiCityRenderer.shortestAngleDelta(45f, 315f), 0.001f)
    }

    @Test
    fun `DubaiCityRenderer focusOnPlot and resetCameraOverview update camera dolly targets`() {
        val renderer = DubaiCityRenderer()
        renderer.hqLevel = 4

        val plot = EmpireCatalog.dubaiPlots.first { it.id == "plot_marina_1" }
        renderer.focusOnPlot(plot.id)
        assertEquals(plot.worldX * 0.72f, renderer.targetX, 0.001f)
        assertEquals(plot.worldZ * 0.72f, renderer.targetZ, 0.001f)
        assertEquals(12.6f, renderer.cameraDistance, 0.001f)

        renderer.focusOnPlot("HQ")
        assertEquals(0f, renderer.targetX, 0.001f)
        assertEquals(0.8f, renderer.targetZ, 0.001f)
        assertEquals(11.8f, renderer.cameraDistance, 0.001f)

        renderer.cameraYawDeg = 140f
        renderer.resetCameraOverview()
        assertEquals(0f, renderer.targetX, 0.001f)
        assertEquals(0f, renderer.targetZ, 0.001f)
        assertEquals(38f, renderer.cameraYawDeg, 0.001f)
        assertEquals(18.5f, renderer.cameraDistance, 0.001f)
    }

    @Test
    fun `economy engine rejects non-finite and negative monetary inputs safely`() {
        val state = EmpireEconomyEngine.establishBusiness(
            EmpireGameState(cash = 100_000.0, gold = 50, loanBalance = 20_000.0),
            EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" },
            "Guard Test",
            "plot_marina_1",
            nowEpochMs = 1_000L
        ).state
        val biz = state.businesses.first()

        // NaN & Infinity price multipliers must fail safely without corrupting state
        val nanPrice = EmpireEconomyEngine.setBusinessPriceMultiplier(state, biz.id, Double.NaN)
        assertFalse(nanPrice.succeeded)
        assertEquals(1.0, nanPrice.state.businesses.first().priceMultiplier, 0.001)

        val infPrice = EmpireEconomyEngine.setBusinessPriceMultiplier(state, biz.id, Double.POSITIVE_INFINITY)
        assertFalse(infPrice.succeeded)

        // NaN / negative loan repayment must fail cleanly
        assertFalse(EmpireEconomyEngine.repayLoan(state, Double.NaN).succeeded)
        assertFalse(EmpireEconomyEngine.repayLoan(state, -500.0).succeeded)

        // NaN / non-positive gold conversion cash bonus must fail cleanly
        assertFalse(EmpireEconomyEngine.convertGoldToCash(state, 25, Double.NaN).succeeded)
        assertFalse(EmpireEconomyEngine.convertGoldToCash(state, 25, -100.0).succeeded)

        // Offline earnings with NaN business rate returns null safely
        val nanBizState = state.copy(
            businesses = listOf(biz.copy(revenuePerHour = Double.NaN)),
            lastActiveTimestampMs = 1_000L
        )
        assertNull(EmpireEconomyEngine.calculateOfflineEarnings(nanBizState, 1_000L + 600_000L))
    }
}
