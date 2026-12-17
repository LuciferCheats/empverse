package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.audio.SoundEngine
import com.example.core.models.EmpireGameState
import com.example.core.models.EmployeeRole
import com.example.core.models.IndustryType
import com.example.core.models.InvestmentHolding
import com.example.core.models.OwnedBusiness
import com.example.data.firebase.CloudEmpireRepository
import com.example.data.local.EmpireDatabase
import com.example.data.local.LocalEmpireSaveEntity
import com.example.data.local.LocalEmpireSerializer
import com.example.data.local.SettingsDataStore
import com.example.game.EmpireCatalog
import com.example.game.EmpireEconomyEngine
import com.example.game.EmpireViewModel
import com.example.ui.components.CinematicEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app identity and brand strings match specification`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("EmpireVerse", context.getString(R.string.app_name))
        assertEquals("AMBITION", context.getString(R.string.developer_name))
        assertEquals("Mr. Sujal Thakkar", context.getString(R.string.founder_name))
        assertTrue(context.getString(R.string.founder_title).contains("AMBITION"))
        assertTrue(context.getString(R.string.about_copyright).contains("AMBITION"))
    }

    @Test
    fun `catalog starts in Dubai with three level-1 starter businesses`() {
        assertEquals("dubai", EmpireCatalog.cities.first().id)
        val levelOneStarters = EmpireCatalog.businessBlueprints.filter { it.requiredLevel == 1 }
        assertEquals(3, levelOneStarters.size)
        assertTrue(levelOneStarters.any { it.typeId == "convenience_store" })
        assertTrue(levelOneStarters.any { it.typeId == "artisan_cafe" })
        assertTrue(levelOneStarters.any { it.typeId == "tech_startup" })
    }

    @Test
    fun `local serializer and Room database persist full economy state cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EmpireDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val base = EmpireGameState(
                ceoName = "Aria Vance",
                companyName = "Apex Global",
                level = 4,
                xp = 120,
                cash = 188_500.0,
                gold = 140,
                hqLevel = 2,
                unlockedCities = listOf("dubai", "mumbai"),
                investmentPrices = mapOf("inv_aether_ai" to 272.5),
                lastDividendEpochMs = 1_699_990_000L,
                investments = listOf(InvestmentHolding("inv_aether_ai", shares = 10, avgBuyPrice = 245.0)),
                businesses = listOf(
                    OwnedBusiness(
                        id = "biz_dubai_1",
                        name = "Marina Express",
                        industry = IndustryType.RETAIL,
                        typeId = "convenience_store",
                        cityId = "dubai",
                        plotId = "plot_marina_1",
                        level = 2,
                        revenuePerHour = 2_400.0,
                        expensePerHour = 750.0,
                        valuation = 12_000.0
                    )
                )
            )

            // Run genuine simulation operations before persisting
            val cand = EmpireCatalog.generateCandidates(4).first().copy(role = EmployeeRole.ACCOUNTANT)
            val afterHire = EmpireEconomyEngine.hireCandidate(base, cand, "biz_dubai_1", nowEpochMs = 1_700_000_000L).state
            val afterUpgrade = EmpireEconomyEngine.upgradeBusiness(afterHire, "biz_dubai_1", nowEpochMs = 1_700_001_000L).state

            val json = LocalEmpireSerializer.toJson(afterUpgrade)
            db.empireSaveDao().upsertSave(
                LocalEmpireSaveEntity(
                    saveKey = "guest",
                    payloadJson = json,
                    updatedAtMs = 1_700_001_000L
                )
            )

            val loaded = db.empireSaveDao().getSave("guest")
            assertNotNull(loaded)
            val restored = LocalEmpireSerializer.fromJson(loaded!!.payloadJson)
            assertNotNull(restored)
            assertEquals("Aria Vance", restored!!.ceoName)
            assertEquals(3, restored.businesses.first().level)
            assertEquals(1, restored.employees.size)
            assertEquals(272.5, restored.investmentPrices["inv_aether_ai"] ?: 0.0, 0.01)
            assertEquals(1_699_990_000L, restored.lastDividendEpochMs)
            assertEquals(10, restored.investments.first().shares)
            assertTrue(restored.unlockedCities.contains("mumbai"))
            assertTrue(restored.transactions.isNotEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `viewModel enqueues business opening, achievement, and HQ transformation cinematics cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EmpireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val soundEngine = SoundEngine(context)
        val settingsStore = SettingsDataStore(context)
        val vm = EmpireViewModel(
            saveDao = db.empireSaveDao(),
            settingsStore = settingsStore,
            soundEngine = soundEngine,
            cloudRepo = null,
            currentUserId = null
        )

        try {
            // Wait briefly for initial load
            repeat(15) {
                if (vm.isLoaded.value) return@repeat
                delay(20L)
            }

            // Establishing first business queues AchievementUnlocked + BusinessOpening cinematics
            val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
            vm.establishBusiness(storeBp, "Marina Flagship", "plot_marina_1")

            val queueAfterOpen = vm.cinematicQueue.value
            assertTrue(queueAfterOpen.any { it is CinematicEvent.BusinessOpening })
            assertTrue(queueAfterOpen.any { it is CinematicEvent.AchievementUnlocked })

            val openingEvent = queueAfterOpen.filterIsInstance<CinematicEvent.BusinessOpening>().first()
            assertEquals("Marina Flagship", openingEvent.businessName)

            // Dismiss advances queue head cleanly
            val initialSize = queueAfterOpen.size
            vm.dismissCinematic()
            assertEquals(initialSize - 1, vm.cinematicQueue.value.size)

            // Clear empties all remaining scenes
            vm.clearCinematics()
            assertTrue(vm.cinematicQueue.value.isEmpty())
        } finally {
            soundEngine.release()
            db.close()
        }
    }

    @Test
    fun `settingsDataStore persists independent audio volume channels accurately`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsDataStore(context)

        store.updateSettings {
            it.copy(
                masterVolume = 0.65f,
                musicVolume = 0.30f,
                cityAmbienceVolume = 0.72f,
                businessAmbienceVolume = 0.54f,
                sfxVolume = 0.91f,
                cinematicVolume = 0.88f,
                isMuted = true
            )
        }

        val loaded = store.settingsFlow.first()
        assertEquals(0.65f, loaded.masterVolume, 0.001f)
        assertEquals(0.30f, loaded.musicVolume, 0.001f)
        assertEquals(0.72f, loaded.cityAmbienceVolume, 0.001f)
        assertEquals(0.54f, loaded.businessAmbienceVolume, 0.001f)
        assertEquals(0.91f, loaded.sfxVolume, 0.001f)
        assertEquals(0.88f, loaded.cinematicVolume, 0.001f)
        assertTrue(loaded.isMuted)
    }
}
