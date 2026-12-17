package com.example.data.local

import com.example.core.models.CompetitorCompany
import com.example.core.models.EmpireGameState
import com.example.core.models.Employee
import com.example.core.models.EmployeeRole
import com.example.core.models.IndustryType
import com.example.core.models.InvestmentHolding
import com.example.core.models.NotificationEntry
import com.example.core.models.OwnedBusiness
import com.example.core.models.TransactionEntry
import com.example.game.EmpireCatalog
import org.json.JSONArray
import org.json.JSONObject

object LocalEmpireSerializer {

    fun toJson(state: EmpireGameState): String {
        val root = JSONObject()
        root.put("ceoName", state.ceoName)
        root.put("companyName", state.companyName)
        root.put("level", state.level)
        root.put("xp", state.xp)
        root.put("reputation", state.reputation)
        root.put("cash", state.cash)
        root.put("gold", state.gold)
        root.put("hqLevel", state.hqLevel)
        root.put("activeCityId", state.activeCityId)
        root.put("loanBalance", state.loanBalance)
        root.put("timeOfDay", state.timeOfDay.toDouble())
        root.put("lastActiveTimestampMs", state.lastActiveTimestampMs)
        root.put("lastDividendEpochMs", state.lastDividendEpochMs)
        root.put("tutorialStep", state.tutorialStep)

        val invPricesObj = JSONObject()
        state.investmentPrices.forEach { (k, v) -> invPricesObj.put(k, v) }
        root.put("investmentPrices", invPricesObj)

        root.put("unlockedCities", JSONArray(state.unlockedCities))
        root.put("unlockedAchievements", JSONArray(state.unlockedAchievements))
        root.put("ownedLuxuryIds", JSONArray(state.ownedLuxuryIds))
        root.put("ownedPropertyIds", JSONArray(state.ownedPropertyIds))
        root.put("cashHistory", JSONArray(state.cashHistory))

        val bizArray = JSONArray()
        state.businesses.forEach { b ->
            bizArray.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("industry", b.industry.name)
                put("typeId", b.typeId)
                put("cityId", b.cityId)
                put("plotId", b.plotId)
                put("level", b.level)
                put("priceMultiplier", b.priceMultiplier)
                put("inventory", b.inventory)
                put("maxInventory", b.maxInventory)
                put("customerSatisfaction", b.customerSatisfaction)
                put("productivity", b.productivity)
                put("purchasePrice", b.purchasePrice)
                put("valuation", b.valuation)
                put("revenuePerHour", b.revenuePerHour)
                put("expensePerHour", b.expensePerHour)
                put("open24Hours", b.open24Hours)
                put("createdEpochMs", b.createdEpochMs)
            })
        }
        root.put("businesses", bizArray)

        val empArray = JSONArray()
        state.employees.forEach { e ->
            empArray.put(JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("role", e.role.name)
                put("businessId", e.businessId)
                put("salaryPerHour", e.salaryPerHour)
                put("skill", e.skill)
                put("productivity", e.productivity)
                put("experience", e.experience)
                put("performance", e.performance)
                put("satisfaction", e.satisfaction)
                put("attendance", e.attendance)
                put("level", e.level)
            })
        }
        root.put("employees", empArray)

        val invArray = JSONArray()
        state.investments.forEach { h ->
            invArray.put(JSONObject().apply {
                put("instrumentId", h.instrumentId)
                put("shares", h.shares)
                put("avgBuyPrice", h.avgBuyPrice)
            })
        }
        root.put("investments", invArray)

        val acqArray = JSONArray(state.competitors.filter { it.acquired }.map { it.id })
        root.put("acquiredCompetitors", acqArray)

        val txArray = JSONArray()
        state.transactions.take(40).forEach { tx ->
            txArray.put(JSONObject().apply {
                put("id", tx.id)
                put("title", tx.title)
                put("category", tx.category)
                put("amount", tx.amount)
                put("income", tx.income)
                put("cityId", tx.cityId)
                put("timestampMs", tx.timestampMs)
            })
        }
        root.put("transactions", txArray)

        val notifArray = JSONArray()
        state.notifications.take(25).forEach { n ->
            notifArray.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("message", n.message)
                put("timestampMs", n.timestampMs)
                put("positive", n.positive)
            })
        }
        root.put("notifications", notifArray)

        return root.toString()
    }

    fun fromJson(json: String): EmpireGameState? {
        return try {
            val root = JSONObject(json)
            val unlockedCities = root.optJSONArray("unlockedCities")?.toStringList()?.ifEmpty { listOf("dubai") }
                ?: listOf("dubai")
            val unlockedAchievements = root.optJSONArray("unlockedAchievements")?.toStringList() ?: emptyList()
            val ownedLuxuryIds = root.optJSONArray("ownedLuxuryIds")?.toStringList() ?: emptyList()
            val ownedPropertyIds = root.optJSONArray("ownedPropertyIds")?.toStringList() ?: emptyList()

            val cashHistory = mutableListOf<Double>()
            root.optJSONArray("cashHistory")?.let { arr ->
                for (i in 0 until arr.length()) {
                    cashHistory.add(arr.optFiniteDouble(i, 25000.0).coerceAtLeast(0.0))
                }
            }

            val businesses = mutableListOf<OwnedBusiness>()
            root.optJSONArray("businesses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val ind = IndustryType.entries.firstOrNull { it.name == o.optString("industry") }
                        ?: IndustryType.RETAIL
                    val maxInv = o.optInt("maxInventory", 150).coerceAtLeast(1)
                    businesses.add(
                        OwnedBusiness(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            industry = ind,
                            typeId = o.optString("typeId"),
                            cityId = o.optString("cityId", "dubai").ifBlank { "dubai" },
                            plotId = o.optString("plotId"),
                            level = o.optInt("level", 1).coerceIn(1, 20),
                            priceMultiplier = o.optFiniteDouble("priceMultiplier", 1.0).coerceIn(0.65, 1.85),
                            inventory = o.optInt("inventory", 100).coerceIn(0, maxInv),
                            maxInventory = maxInv,
                            customerSatisfaction = o.optInt("customerSatisfaction", 80).coerceIn(0, 100),
                            productivity = o.optFiniteDouble("productivity", 1.0).coerceIn(0.5, 5.0),
                            purchasePrice = o.optFiniteDouble("purchasePrice", 8000.0).coerceAtLeast(1.0),
                            valuation = o.optFiniteDouble("valuation", 8000.0).coerceAtLeast(1.0),
                            revenuePerHour = o.optFiniteDouble("revenuePerHour", 1500.0).coerceAtLeast(0.0),
                            expensePerHour = o.optFiniteDouble("expensePerHour", 600.0).coerceAtLeast(0.0),
                            open24Hours = o.optBoolean("open24Hours", false),
                            createdEpochMs = o.optLong("createdEpochMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val employees = mutableListOf<Employee>()
            root.optJSONArray("employees")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val role = EmployeeRole.entries.firstOrNull { it.name == o.optString("role") }
                        ?: EmployeeRole.SALES_EXECUTIVE
                    employees.add(
                        Employee(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            role = role,
                            businessId = o.optString("businessId"),
                            salaryPerHour = o.optFiniteDouble("salaryPerHour", role.baseSalaryPerHour).coerceAtLeast(1.0),
                            skill = o.optInt("skill", 70).coerceIn(1, 100),
                            productivity = o.optInt("productivity", 70).coerceIn(1, 100),
                            experience = o.optInt("experience", 30).coerceIn(0, 100),
                            performance = o.optInt("performance", 75).coerceIn(1, 100),
                            satisfaction = o.optInt("satisfaction", 85).coerceIn(1, 100),
                            attendance = o.optInt("attendance", 97).coerceIn(1, 100),
                            level = o.optInt("level", 1).coerceIn(1, 10)
                        )
                    )
                }
            }

            val investments = mutableListOf<InvestmentHolding>()
            root.optJSONArray("investments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    investments.add(
                        InvestmentHolding(
                            instrumentId = o.optString("instrumentId"),
                            shares = o.optInt("shares", 0).coerceAtLeast(0),
                            avgBuyPrice = o.optFiniteDouble("avgBuyPrice", 100.0).coerceAtLeast(0.01)
                        )
                    )
                }
            }

            val acquiredIds = root.optJSONArray("acquiredCompetitors")?.toStringList()?.toSet() ?: emptySet()
            val competitors: List<CompetitorCompany> = EmpireCatalog.initialCompetitors.map {
                it.copy(acquired = acquiredIds.contains(it.id))
            }

            val transactions = mutableListOf<TransactionEntry>()
            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    transactions.add(
                        TransactionEntry(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            category = o.optString("category"),
                            amount = o.optFiniteDouble("amount", 0.0).coerceAtLeast(0.0),
                            income = o.optBoolean("income", true),
                            cityId = o.optString("cityId", "dubai").ifBlank { "dubai" },
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val notifications = mutableListOf<NotificationEntry>()
            root.optJSONArray("notifications")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    notifications.add(
                        NotificationEntry(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            message = o.optString("message"),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                            positive = o.optBoolean("positive", true)
                        )
                    )
                }
            }

            val investmentPrices = mutableMapOf<String, Double>()
            root.optJSONObject("investmentPrices")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val v = obj.optFiniteDouble(key, -1.0)
                    if (v > 0.0) investmentPrices[key] = v
                }
            }

            val level = root.optInt("level", 1).coerceAtLeast(1)
            val rawCity = root.optString("activeCityId", "dubai")
            val safeCity = if (EmpireCatalog.cities.any { it.id == rawCity }) rawCity else "dubai"
            EmpireGameState(
                ceoName = root.optString("ceoName", "Founder").ifBlank { "Founder" },
                companyName = root.optString("companyName", "Apex Global").ifBlank { "Apex Global" },
                level = level,
                xp = root.optInt("xp", 0).coerceAtLeast(0),
                reputation = root.optInt("reputation", 15).coerceIn(0, 100),
                cash = root.optFiniteDouble("cash", 25000.0).coerceAtLeast(0.0),
                gold = root.optInt("gold", 50).coerceAtLeast(0),
                hqLevel = root.optInt("hqLevel", 1).coerceIn(1, 6),
                activeCityId = safeCity,
                loanBalance = root.optFiniteDouble("loanBalance", 0.0).coerceAtLeast(0.0),
                timeOfDay = root.optFiniteDouble("timeOfDay", 0.78).toFloat().coerceIn(0f, 1f),
                unlockedCities = unlockedCities,
                unlockedAchievements = unlockedAchievements,
                ownedLuxuryIds = ownedLuxuryIds,
                ownedPropertyIds = ownedPropertyIds,
                businesses = businesses,
                employees = employees,
                candidates = EmpireCatalog.generateCandidates(level),
                competitors = competitors,
                investments = investments,
                transactions = transactions,
                notifications = notifications,
                cashHistory = if (cashHistory.size >= 2) cashHistory else listOf(25000.0, 25000.0),
                investmentPrices = investmentPrices,
                lastDividendEpochMs = root.optLong("lastDividendEpochMs", 0L).coerceAtLeast(0L),
                lastActiveTimestampMs = root.optLong("lastActiveTimestampMs", System.currentTimeMillis()),
                tutorialStep = root.optInt("tutorialStep", 0).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optFiniteDouble(key: String, fallback: Double): Double {
        val raw = optDouble(key, fallback)
        return if (raw.isFinite()) raw else fallback
    }

    private fun JSONArray.optFiniteDouble(index: Int, fallback: Double): Double {
        val raw = optDouble(index, fallback)
        return if (raw.isFinite()) raw else fallback
    }

    private fun JSONArray.toStringList(): List<String> {
        val list = mutableListOf<String>()
        for (i in 0 until length()) {
            list.add(optString(i))
        }
        return list
    }
}
