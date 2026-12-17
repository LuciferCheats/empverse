package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundEffect
import com.example.core.audio.SoundEngine
import com.example.core.models.BusinessBlueprint
import com.example.core.models.CityConfig
import com.example.core.models.EmpireGameState
import com.example.core.models.Employee
import com.example.core.models.GameSettings
import com.example.core.models.GraphicsQuality
import com.example.core.models.NotificationEntry
import com.example.core.models.TransactionEntry
import com.example.data.firebase.CloudEmpireRepository
import com.example.data.local.EmpireSaveDao
import com.example.data.local.LocalEmpireSaveEntity
import com.example.data.local.LocalEmpireSerializer
import com.example.data.local.SettingsDataStore
import com.example.ui.components.CinematicEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class UiBannerNotice(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val positive: Boolean = true
)

class EmpireViewModel(
    private val saveDao: EmpireSaveDao,
    private val settingsStore: SettingsDataStore,
    private val soundEngine: SoundEngine,
    private val cloudRepo: CloudEmpireRepository?,
    private val currentUserId: String? // null when playing in local Guest Mode
) : ViewModel() {

    private val saveKey = currentUserId ?: "guest_local_empire"

    private val _gameState = MutableStateFlow(
        EmpireGameState(
            candidates = EmpireCatalog.generateCandidates(1),
            competitors = EmpireCatalog.initialCompetitors
        )
    )
    val gameState: StateFlow<EmpireGameState> = _gameState.asStateFlow()

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _bannerNotice = MutableStateFlow<UiBannerNotice?>(null)
    val bannerNotice: StateFlow<UiBannerNotice?> = _bannerNotice.asStateFlow()

    private val _cinematicQueue = MutableStateFlow<List<CinematicEvent>>(emptyList())
    val cinematicQueue: StateFlow<List<CinematicEvent>> = _cinematicQueue.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow(
        if (currentUserId != null) "Connected to Cloud Save" else "Local Guest Save Active"
    )
    val cloudSyncStatus: StateFlow<String> = _cloudSyncStatus.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _isHostActive = MutableStateFlow(true)
    private var settingsPersistJob: Job? = null
    private var tickCounter = 0

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { s ->
                _settings.value = s
                soundEngine.updateSettings(s)
            }
        }
        loadInitialEmpire()
        startGameLoop()
    }

    private fun loadInitialEmpire() {
        viewModelScope.launch {
            val localEntity = saveDao.getSave(saveKey) ?: saveDao.getSave("guest_local_empire")
            val parsedLocal = localEntity?.let { LocalEmpireSerializer.fromJson(it.payloadJson) }
            if (parsedLocal != null) {
                val withRecalc = EmpireEconomyEngine.recalculateAllBusinesses(parsedLocal)
                val now = System.currentTimeMillis()
                val offlineSummary = EmpireEconomyEngine.calculateOfflineEarnings(withRecalc, now)
                _gameState.value = withRecalc.copy(
                    pendingOfflineSummary = offlineSummary,
                    lastActiveTimestampMs = now
                )
            }
            _isLoaded.value = true

            // If authenticated with Google, link/sync cloud profile safely
            if (!currentUserId.isNullOrBlank()) {
                syncToCloud()
            }
        }
    }

    fun setHostActive(active: Boolean) {
        val wasActive = _isHostActive.value
        _isHostActive.value = active
        if (!active && wasActive) {
            val now = System.currentTimeMillis()
            _gameState.value = _gameState.value.copy(lastActiveTimestampMs = now)
            persistLocalAsync()
        } else if (active && !wasActive && _isLoaded.value) {
            val now = System.currentTimeMillis()
            val cur = _gameState.value
            val summary = cur.pendingOfflineSummary ?: EmpireEconomyEngine.calculateOfflineEarnings(cur, now)
            _gameState.value = cur.copy(
                pendingOfflineSummary = summary,
                lastActiveTimestampMs = now
            )
        }
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (!_isLoaded.value || !_isHostActive.value) continue
                tickCounter++
                val now = System.currentTimeMillis()
                val tickResult = EmpireEconomyEngine.advanceSimulationTick(
                    state = _gameState.value,
                    tickNumber = tickCounter,
                    nowEpochMs = now
                )
                _gameState.value = tickResult.state

                if (tickResult.noticeTitle != null && tickResult.noticeMessage != null) {
                    postNotice(tickResult.noticeTitle, tickResult.noticeMessage, tickResult.noticePositive)
                }
                if (tickResult.unlockedAchievements.isNotEmpty()) {
                    soundEngine.playSfx(SoundEffect.ACHIEVEMENT)
                    tickResult.unlockedAchievements.forEach { def ->
                        postNotice(
                            "Achievement: ${def.title}",
                            "+${com.example.ui.components.formatCurrency(def.rewardCash)} & +${def.rewardGold} Gold",
                            true
                        )
                        enqueueCinematic(
                            CinematicEvent.AchievementUnlocked(
                                id = "ach_${def.id}_${System.nanoTime()}",
                                title = def.title,
                                description = def.description,
                                rewardCash = def.rewardCash,
                                rewardGold = def.rewardGold
                            )
                        )
                    }
                }

                if (tickCounter % 8 == 0) {
                    persistLocal()
                }
                if (tickCounter % 30 == 0 && !currentUserId.isNullOrBlank()) {
                    syncToCloud()
                }
            }
        }
    }

    fun dismissBanner() {
        _bannerNotice.value = null
    }

    fun dismissCinematic() {
        val current = _cinematicQueue.value
        if (current.isNotEmpty()) {
            _cinematicQueue.value = current.drop(1)
        }
    }

    fun clearCinematics() {
        _cinematicQueue.value = emptyList()
    }

    private fun enqueueCinematic(event: CinematicEvent) {
        _cinematicQueue.value = (_cinematicQueue.value + event).take(6)
    }

    private fun postNotice(title: String, message: String, positive: Boolean = true) {
        _bannerNotice.value = UiBannerNotice(title = title, message = message, positive = positive)
        val entry = NotificationEntry(
            id = "n_${System.nanoTime()}",
            title = title,
            message = message,
            timestampMs = System.currentTimeMillis(),
            positive = positive
        )
        _gameState.value = _gameState.value.copy(
            notifications = (listOf(entry) + _gameState.value.notifications).take(25)
        )
    }

    private fun applySimulationResult(
        result: SimulationResult,
        successSfx: SoundEffect? = SoundEffect.SELECT,
        syncToCloudIfSignedIn: Boolean = true
    ) {
        _gameState.value = result.state
        if (!result.succeeded) {
            soundEngine.playSfx(SoundEffect.INSUFFICIENT_FUNDS)
            if (result.noticeTitle != null && result.noticeMessage != null) {
                postNotice(result.noticeTitle, result.noticeMessage, result.noticePositive)
            }
            return
        }

        if (result.leveledUpTo != null) {
            soundEngine.playSfx(SoundEffect.LEVEL_UP)
            postNotice("CEO Level Up!", "You reached Executive Level ${result.leveledUpTo}!", true)
        }
        if (result.unlockedAchievements.isNotEmpty()) {
            soundEngine.playSfx(SoundEffect.ACHIEVEMENT)
            result.unlockedAchievements.forEach { def ->
                postNotice(
                    "Achievement: ${def.title}",
                    "+${com.example.ui.components.formatCurrency(def.rewardCash)} & +${def.rewardGold} Gold",
                    true
                )
                enqueueCinematic(
                    CinematicEvent.AchievementUnlocked(
                        id = "ach_${def.id}_${System.nanoTime()}",
                        title = def.title,
                        description = def.description,
                        rewardCash = def.rewardCash,
                        rewardGold = def.rewardGold
                    )
                )
            }
        } else if (successSfx != null && result.leveledUpTo == null) {
            soundEngine.playSfx(successSfx)
        }

        if (result.noticeTitle != null && result.noticeMessage != null && result.unlockedAchievements.isEmpty()) {
            postNotice(result.noticeTitle, result.noticeMessage, result.noticePositive)
        }

        if (syncToCloudIfSignedIn) {
            persistNow(result.transaction)
        } else {
            persistLocalAsync()
        }
    }

    fun updateCompanyIdentity(ceoName: String, companyName: String) {
        val cleanCeo = ceoName.trim().take(40).ifBlank { "Founder" }
        val cleanComp = companyName.trim().take(50).ifBlank { "Apex Global" }
        _gameState.value = _gameState.value.copy(ceoName = cleanCeo, companyName = cleanComp)
        soundEngine.playSfx(SoundEffect.SELECT)
        persistNow()
    }

    fun establishBusiness(blueprint: BusinessBlueprint, customName: String, plotId: String) {
        val beforeIds = _gameState.value.businesses.map { it.id }.toSet()
        val result = EmpireEconomyEngine.establishBusiness(_gameState.value, blueprint, customName, plotId)
        applySimulationResult(result, SoundEffect.PURCHASE_SUCCESS)
        if (result.succeeded) {
            val opened = result.state.businesses.firstOrNull { !beforeIds.contains(it.id) }
            if (opened != null) {
                val city = EmpireCatalog.cities.firstOrNull { it.id == opened.cityId }
                val plot = EmpireCatalog.dubaiPlots.firstOrNull { it.id == opened.plotId }
                enqueueCinematic(
                    CinematicEvent.BusinessOpening(
                        id = "open_${opened.id}",
                        businessName = opened.name,
                        industry = opened.industry,
                        cityName = city?.name ?: "Dubai",
                        plotName = plot?.district ?: "Commercial Plot",
                        capitalInvested = opened.purchasePrice,
                        revenuePerHour = opened.revenuePerHour
                    )
                )
            }
        }
    }

    fun upgradeBusiness(businessId: String) {
        val result = EmpireEconomyEngine.upgradeBusiness(_gameState.value, businessId)
        applySimulationResult(result, SoundEffect.LEVEL_UP)
    }

    fun restockBusiness(businessId: String) {
        val result = EmpireEconomyEngine.restockBusiness(_gameState.value, businessId)
        applySimulationResult(result, SoundEffect.SELECT)
    }

    fun setBusinessPriceMultiplier(businessId: String, multiplier: Double) {
        val result = EmpireEconomyEngine.setBusinessPriceMultiplier(_gameState.value, businessId, multiplier)
        applySimulationResult(result, successSfx = null, syncToCloudIfSignedIn = false)
    }

    fun toggleBusiness24Hours(businessId: String) {
        val result = EmpireEconomyEngine.toggleBusiness24Hours(_gameState.value, businessId)
        applySimulationResult(result, SoundEffect.SELECT)
    }

    fun sellBusiness(businessId: String) {
        val result = EmpireEconomyEngine.sellBusiness(_gameState.value, businessId)
        applySimulationResult(result, SoundEffect.REVENUE_COLLECT)
    }

    fun refreshCandidates() {
        val s = _gameState.value
        _gameState.value = s.copy(candidates = EmpireCatalog.generateCandidates(s.level))
        soundEngine.playSfx(SoundEffect.TAP)
    }

    fun hireCandidate(candidate: Employee, assignBusinessId: String) {
        val result = EmpireEconomyEngine.hireCandidate(_gameState.value, candidate, assignBusinessId)
        applySimulationResult(result, SoundEffect.PURCHASE_SUCCESS)
    }

    fun assignEmployee(employeeId: String, businessId: String) {
        val result = EmpireEconomyEngine.assignEmployee(_gameState.value, employeeId, businessId)
        applySimulationResult(result, SoundEffect.SELECT)
    }

    fun trainEmployee(employeeId: String) {
        val result = EmpireEconomyEngine.trainEmployee(_gameState.value, employeeId)
        applySimulationResult(result, SoundEffect.LEVEL_UP)
    }

    fun giveEmployeeRaise(employeeId: String) {
        val result = EmpireEconomyEngine.giveEmployeeRaise(_gameState.value, employeeId)
        applySimulationResult(result, SoundEffect.SELECT)
    }

    fun terminateEmployee(employeeId: String) {
        val result = EmpireEconomyEngine.terminateEmployee(_gameState.value, employeeId)
        applySimulationResult(result, SoundEffect.TAP)
    }

    fun upgradeHeadquarters() {
        val prevTier = EmpireCatalog.headquartersTiers.firstOrNull { it.level == _gameState.value.hqLevel }
            ?: EmpireCatalog.headquartersTiers.first()
        val result = EmpireEconomyEngine.upgradeHeadquarters(_gameState.value)
        applySimulationResult(result, SoundEffect.LEVEL_UP)
        if (result.succeeded && result.state.hqLevel > prevTier.level) {
            val newTier = EmpireCatalog.headquartersTiers.firstOrNull { it.level == result.state.hqLevel }
            if (newTier != null) {
                enqueueCinematic(
                    CinematicEvent.HqTransformation(
                        id = "hq_${newTier.level}_${System.nanoTime()}",
                        oldTierTitle = prevTier.title,
                        newTierLevel = newTier.level,
                        newTierTitle = newTier.title,
                        newSubtitle = newTier.subtitle,
                        revenueBonusPct = newTier.revenueBonusPct,
                        unlockedWings = newTier.departmentsUnlocked
                    )
                )
            }
        }
    }

    fun unlockOrSelectCity(city: CityConfig) {
        val wasUnlocked = _gameState.value.unlockedCities.contains(city.id)
        val result = EmpireEconomyEngine.unlockOrSelectCity(_gameState.value, city)
        applySimulationResult(
            result = result,
            successSfx = if (wasUnlocked) SoundEffect.SELECT else SoundEffect.ACHIEVEMENT,
            syncToCloudIfSignedIn = !wasUnlocked
        )
    }

    fun acquireCompetitor(competitorId: String) {
        val result = EmpireEconomyEngine.acquireCompetitor(_gameState.value, competitorId)
        applySimulationResult(result, SoundEffect.ACHIEVEMENT)
    }

    fun takeLoan(offerId: String) {
        val result = EmpireEconomyEngine.takeLoan(_gameState.value, offerId)
        applySimulationResult(result, SoundEffect.REVENUE_COLLECT)
    }

    fun repayLoan(amount: Double) {
        val result = EmpireEconomyEngine.repayLoan(_gameState.value, amount)
        applySimulationResult(result, SoundEffect.SELECT)
    }

    fun buyInvestment(instrumentId: String, shares: Int = 5) {
        val result = EmpireEconomyEngine.buyInvestment(_gameState.value, instrumentId, shares)
        applySimulationResult(result, SoundEffect.PURCHASE_SUCCESS)
    }

    fun sellInvestment(instrumentId: String) {
        val result = EmpireEconomyEngine.sellInvestment(_gameState.value, instrumentId)
        applySimulationResult(result, SoundEffect.REVENUE_COLLECT)
    }

    fun purchaseProperty(propertyId: String) {
        val result = EmpireEconomyEngine.purchaseProperty(_gameState.value, propertyId)
        applySimulationResult(result, SoundEffect.PURCHASE_SUCCESS)
    }

    fun purchaseLuxury(luxuryId: String) {
        val result = EmpireEconomyEngine.purchaseLuxury(_gameState.value, luxuryId)
        applySimulationResult(result, SoundEffect.ACHIEVEMENT)
    }

    fun convertGoldToCash(goldCost: Int = 25, cashBonus: Double = 15_000.0) {
        val result = EmpireEconomyEngine.convertGoldToCash(_gameState.value, goldCost, cashBonus)
        applySimulationResult(result, SoundEffect.REVENUE_COLLECT)
    }

    fun collectOfflineEarnings() {
        val result = EmpireEconomyEngine.collectOfflineEarnings(_gameState.value)
        applySimulationResult(result, SoundEffect.REVENUE_COLLECT)
    }

    fun collectInstantDividend() {
        val result = EmpireEconomyEngine.collectInstantDividend(_gameState.value)
        applySimulationResult(result, SoundEffect.REVENUE_COLLECT, syncToCloudIfSignedIn = result.succeeded)
    }

    fun setDayNight(value: Float) {
        _gameState.value = _gameState.value.copy(timeOfDay = value.coerceIn(0f, 1f))
    }

    fun completeTutorial() {
        updateSettings { it.copy(onboardingCompleted = true, tutorialCompleted = true) }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        soundEngine.updateSettings(next)
        settingsPersistJob?.cancel()
        settingsPersistJob = viewModelScope.launch {
            delay(80L)
            val snapshot = _settings.value
            settingsStore.updateSettings { snapshot }
        }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        updateSettings { it.copy(graphicsQuality = quality) }
        soundEngine.playSfx(SoundEffect.SELECT)
    }

    fun resetEmpire() {
        viewModelScope.launch {
            val fresh = EmpireGameState(
                ceoName = _gameState.value.ceoName,
                companyName = _gameState.value.companyName,
                candidates = EmpireCatalog.generateCandidates(1),
                competitors = EmpireCatalog.initialCompetitors
            )
            _cinematicQueue.value = emptyList()
            _bannerNotice.value = null
            _gameState.value = fresh
            saveDao.deleteSave(saveKey)
            persistLocal()
            if (!currentUserId.isNullOrBlank()) {
                cloudRepo?.syncFullState(currentUserId, fresh)
            }
            soundEngine.playSfx(SoundEffect.SELECT)
            postNotice("New Empire Started", "Fresh $25,000 seed capital ready in Dubai.", true)
        }
    }

    fun syncCloudManually() {
        val repo = cloudRepo
        if (currentUserId.isNullOrBlank() || repo == null) {
            postNotice("Guest Mode", "Sign in with Google to enable cloud save sync.", false)
            return
        }
        viewModelScope.launch {
            _cloudSyncStatus.value = "Syncing..."
            val res = repo.syncFullState(currentUserId, _gameState.value)
            _cloudSyncStatus.value = if (res.isSuccess) "Synced just now" else "Offline cache active"
        }
    }

    fun playUiTap() = soundEngine.playSfx(SoundEffect.TAP)

    fun playSound(effect: SoundEffect) = soundEngine.playSfx(effect)

    private fun persistLocalAsync() {
        viewModelScope.launch { persistLocal() }
    }

    private fun persistNow(tx: TransactionEntry? = null) {
        viewModelScope.launch {
            persistLocal()
            if (!currentUserId.isNullOrBlank()) {
                syncToCloud(tx)
            }
        }
    }

    internal suspend fun persistLocal() {
        try {
            val json = LocalEmpireSerializer.toJson(_gameState.value)
            saveDao.upsertSave(
                LocalEmpireSaveEntity(
                    saveKey = saveKey,
                    payloadJson = json,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun syncToCloud(tx: TransactionEntry? = null) {
        val uid = currentUserId ?: return
        val repo = cloudRepo ?: return
        val res = repo.syncFullState(uid, _gameState.value)
        if (tx != null) {
            repo.recordTransaction(uid, tx)
        }
        _cloudSyncStatus.value = if (res.isSuccess) "Cloud Save Synced" else "Saved Locally (Offline)"
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stopMusic()
    }
}
