package cc.xconflictionx.obsidianforge.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cc.xconflictionx.obsidianforge.audio.SoundEngine
import cc.xconflictionx.obsidianforge.data.GameStorage
import cc.xconflictionx.obsidianforge.model.AlloyType
import cc.xconflictionx.obsidianforge.model.DeliveryPopup
import cc.xconflictionx.obsidianforge.model.ExtractionSiteType
import cc.xconflictionx.obsidianforge.model.ForgedRelic
import cc.xconflictionx.obsidianforge.model.GameState
import cc.xconflictionx.obsidianforge.model.ManagerCatalog
import cc.xconflictionx.obsidianforge.model.MaterialType
import cc.xconflictionx.obsidianforge.model.PassingAsteroid
import cc.xconflictionx.obsidianforge.model.RelicBonusType
import cc.xconflictionx.obsidianforge.model.RelicCatalog
import cc.xconflictionx.obsidianforge.model.RelicDefinition
import cc.xconflictionx.obsidianforge.model.ResearchBonusType
import cc.xconflictionx.obsidianforge.model.ResearchCatalog
import cc.xconflictionx.obsidianforge.model.ResearchProject
import cc.xconflictionx.obsidianforge.model.SiteInstance
import cc.xconflictionx.obsidianforge.model.SoundSettings
import cc.xconflictionx.obsidianforge.model.SyndicateManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong

enum class SiteUpgradeStat(val label: String) {
    MINE_RATE("Mine Rate"),
    SHUTTLE_SPEED("Shuttle Speed"),
    CARGO("Cargo Hold")
}

object ForgeMechanics {
    fun relicBonusMultiplier(state: GameState, type: RelicBonusType): Double {
        var percentSum = 0
        state.forgedRelics.values.forEach { forged ->
            val def = RelicCatalog.byId(forged.relicId) ?: return@forEach
            if (def.bonusType == type) {
                percentSum += def.bonusPercentPerMark * forged.markLevel
            }
        }
        return 1.0 + percentSum / 100.0
    }

    fun researchBonusMultiplier(state: GameState, type: ResearchBonusType): Double {
        var percentSum = 0
        state.completedResearch.forEach { id ->
            val proj = ResearchCatalog.byId(id) ?: return@forEach
            if (proj.bonusType == type) percentSum += proj.bonusPercent
        }
        return 1.0 + percentSum / 100.0
    }

    fun prestigeMultiplier(state: GameState): Double = 1.0 + state.sovereignShards * 0.25

    fun pendingSovereignShards(state: GameState): Long {
        val valTotal = empireValue(state)
        if (valTotal < 25_000L) return 0L
        return kotlin.math.sqrt(valTotal / 12_000.0).toLong().coerceAtLeast(1L)
    }

    fun managerForSite(state: GameState, siteType: ExtractionSiteType): SyndicateManager? {
        val mId = state.siteManagers[siteType] ?: return null
        return ManagerCatalog.byId(mId)
    }

    /** Raw ore extracted per second at a site */
    fun siteMineRatePerSec(state: GameState, site: SiteInstance): Double {
        val base = 1.6 + (site.mineRateLevel - 1) * 1.15 + (site.mineRateLevel - 1).toDouble().pow(1.25) * 0.25
        val mgrMult = 1.0 + ((managerForSite(state, site.siteType)?.mineBonusPct ?: 0) / 100.0)
        return base *
            mgrMult *
            prestigeMultiplier(state) *
            relicBonusMultiplier(state, RelicBonusType.MINE_RATE) *
            researchBonusMultiplier(state, ResearchBonusType.MINE_RATE)
    }

    /** Round trips per second (progress units per second for one-way leg is speed * 2) */
    fun shuttleOneWaySeconds(state: GameState, site: SiteInstance): Double {
        val distanceFactor = 1.2 + site.siteType.mapDistanceFraction * 2.2
        val speedFactor = 1.0 + (site.shuttleSpeedLevel - 1) * 0.24
        val mgrMult = 1.0 + ((managerForSite(state, site.siteType)?.speedBonusPct ?: 0) / 100.0)
        val relicMult = relicBonusMultiplier(state, RelicBonusType.SHUTTLE_SPEED) *
            researchBonusMultiplier(state, ResearchBonusType.SHUTTLE_SPEED)
        return (distanceFactor / (speedFactor * mgrMult * relicMult)).coerceAtLeast(0.28)
    }

    fun shuttleCargoCapacity(state: GameState, site: SiteInstance): Long {
        val base = 6.0 + (site.cargoLevel - 1) * 4.5 + (site.cargoLevel - 1).toDouble().pow(1.2) * 0.8
        val mgrMult = 1.0 + ((managerForSite(state, site.siteType)?.cargoBonusPct ?: 0) / 100.0)
        val mult = mgrMult *
            relicBonusMultiplier(state, RelicBonusType.CARGO_CAPACITY) *
            researchBonusMultiplier(state, ResearchBonusType.CARGO_CAPACITY)
        return (base * mult)
            .roundToLong()
            .coerceAtLeast(3L)
    }

    fun shuttlesOnCorridor(site: SiteInstance): Int = when {
        !site.unlocked -> 0
        site.shuttleSpeedLevel >= 8 -> 3
        site.shuttleSpeedLevel >= 4 -> 2
        else -> 1
    }

    fun totalOrePerSec(state: GameState): Double =
        state.sites.values.filter { it.unlocked }.sumOf { siteMineRatePerSec(state, it) }

    fun totalActiveShuttles(state: GameState): Int =
        state.sites.values.sumOf { shuttlesOnCorridor(it) }

    fun siteUpgradeCost(site: SiteInstance, stat: SiteUpgradeStat): Long {
        val level = when (stat) {
            SiteUpgradeStat.MINE_RATE -> site.mineRateLevel
            SiteUpgradeStat.SHUTTLE_SPEED -> site.shuttleSpeedLevel
            SiteUpgradeStat.CARGO -> site.cargoLevel
        }
        val siteBase = (site.siteType.unlockCostEmberMarks * 0.16).coerceAtLeast(18.0)
        return (siteBase * 1.38.pow((level - 1).toDouble())).roundToLong().coerceAtLeast(15L)
    }

    fun siteMultiUpgradeCost(site: SiteInstance, stat: SiteUpgradeStat, count: Int, availableMarks: Long): Pair<Int, Long> {
        var temp = site
        var totalCost = 0L
        var bought = 0
        val limit = if (count <= 0) 25 else count
        for (i in 0 until limit) {
            val nextCost = siteUpgradeCost(temp, stat)
            if (count <= 0 && totalCost + nextCost > availableMarks) break
            totalCost += nextCost
            bought++
            temp = when (stat) {
                SiteUpgradeStat.MINE_RATE -> temp.copy(mineRateLevel = temp.mineRateLevel + 1)
                SiteUpgradeStat.SHUTTLE_SPEED -> temp.copy(shuttleSpeedLevel = temp.shuttleSpeedLevel + 1)
                SiteUpgradeStat.CARGO -> temp.copy(cargoLevel = temp.cargoLevel + 1)
            }
        }
        if (bought == 0) {
            return 1 to siteUpgradeCost(site, stat)
        }
        return bought to totalCost
    }

    fun oreSellPrice(state: GameState, ore: MaterialType): Long {
        val mult = prestigeMultiplier(state) *
            relicBonusMultiplier(state, RelicBonusType.MARKET_VALUE) *
            researchBonusMultiplier(state, ResearchBonusType.MARKET_VALUE)
        return (ore.baseEmberValue * mult).roundToLong().coerceAtLeast(1L)
    }

    fun alloySellPrice(state: GameState, alloy: AlloyType): Long {
        val mult = prestigeMultiplier(state) *
            relicBonusMultiplier(state, RelicBonusType.MARKET_VALUE) *
            researchBonusMultiplier(state, ResearchBonusType.MARKET_VALUE)
        return (alloy.emberValue * mult).roundToLong().coerceAtLeast(1L)
    }

    fun smelterDurationSec(state: GameState, alloy: AlloyType): Float {
        val baronActive = state.siteManagers.values.any {
            (ManagerCatalog.byId(it)?.globalSmeltBonusPct ?: 0) > 0
        }
        val mgrMult = if (baronActive) 1.30 else 1.0
        val mult = (prestigeMultiplier(state) *
            mgrMult *
            relicBonusMultiplier(state, RelicBonusType.SMELT_SPEED) *
            researchBonusMultiplier(state, ResearchBonusType.SMELT_SPEED)).toFloat()
        return (alloy.smeltSeconds / mult).coerceAtLeast(0.9f)
    }

    fun canResearch(state: GameState, project: ResearchProject): Boolean {
        if (project.id in state.completedResearch) return false
        if (project.prereqId != null && project.prereqId !in state.completedResearch) return false
        return canAfford(state.ores, project.oreCost) && canAfford(state.alloys, project.alloyCost)
    }

    fun empireValue(state: GameState): Long {
        var total = state.emberMarks
        state.ores.forEach { (m, q) -> total += q * oreSellPrice(state, m) }
        state.alloys.forEach { (a, q) -> total += q * alloySellPrice(state, a) }
        state.sites.values.filter { it.unlocked }.forEach { s ->
            total += s.siteType.unlockCostEmberMarks
            total += (s.mineRateLevel + s.shuttleSpeedLevel + s.cargoLevel) * 25L
        }
        state.forgedRelics.values.forEach { f -> total += f.markLevel * 1200L }
        return total
    }

    fun <T> canAfford(stock: Map<T, Long>, cost: Map<T, Long>): Boolean =
        cost.all { (k, needed) -> (stock[k] ?: 0L) >= needed }

    fun <T> spend(stock: Map<T, Long>, cost: Map<T, Long>): Map<T, Long> {
        val next = stock.toMutableMap()
        cost.forEach { (k, needed) ->
            next[k] = ((next[k] ?: 0L) - needed).coerceAtLeast(0L)
        }
        return next
    }
}

class ForgeViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application.applicationContext)
    val soundEngine = SoundEngine()

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _deliveries = MutableStateFlow<List<DeliveryPopup>>(emptyList())
    val deliveries: StateFlow<List<DeliveryPopup>> = _deliveries.asStateFlow()

    private var nextPopupId = 1L
    private var ticks = 0

    init {
        val loaded = storage.load()
        var initialState = loaded.state

        // Offline haul calculation (up to 4 hours at 50% efficiency)
        val elapsedSec = ((System.currentTimeMillis() - loaded.lastSavedEpochMs) / 1000L)
            .coerceIn(0L, 4L * 3600L)
        if (elapsedSec >= 30L) {
            val gainedOres = mutableMapOf<MaterialType, Long>()
            var gainedMarks = 0L
            initialState.sites.values.filter { it.unlocked }.forEach { site ->
                val minePerSec = ForgeMechanics.siteMineRatePerSec(initialState, site)
                val roundTripSec = ForgeMechanics.shuttleOneWaySeconds(initialState, site) * 2.0
                val haulPerSec = ForgeMechanics.shuttleCargoCapacity(initialState, site) / roundTripSec
                val effectivePerSec = minOf(minePerSec, haulPerSec) * 0.5
                val totalHauled = (effectivePerSec * elapsedSec).roundToLong()
                if (totalHauled > 0L) {
                    site.siteType.yields.forEach { (mat, share) ->
                        val qty = (totalHauled * share).roundToLong().coerceAtLeast(1L)
                        if (mat in initialState.autoSellOres) {
                            gainedMarks += qty * ForgeMechanics.oreSellPrice(initialState, mat)
                        } else {
                            gainedOres[mat] = (gainedOres[mat] ?: 0L) + qty
                        }
                    }
                }
            }
            if (gainedOres.isNotEmpty() || gainedMarks > 0L) {
                val nextOres = initialState.ores.toMutableMap()
                gainedOres.forEach { (m, q) -> nextOres[m] = (nextOres[m] ?: 0L) + q }
                val summaryParts = mutableListOf<String>()
                if (gainedMarks > 0L) summaryParts.add("+◈$gainedMarks Ember Marks")
                gainedOres.entries.sortedByDescending { it.value }.take(2).forEach { (m, q) ->
                    summaryParts.add("+$q ${m.symbol}")
                }
                initialState = initialState.copy(
                    ores = nextOres,
                    emberMarks = initialState.emberMarks + gainedMarks,
                    totalEmberMarksEarned = initialState.totalEmberMarksEarned + gainedMarks,
                    offlineGainSummary = "Shuttles delivered ${summaryParts.joinToString(", ")} while away."
                )
            }
        }

        _state.value = initialState
        soundEngine.updateSettings(initialState.soundSettings)
        startEmpireLoop()
    }

    private fun startEmpireLoop() {
        viewModelScope.launch {
            val dtSec = 0.033f // 30Hz butter-smooth shuttle flight & smelting
            while (true) {
                delay(33L)
                ticks++
                val now = System.currentTimeMillis()

                if (_deliveries.value.isNotEmpty()) {
                    _deliveries.update { list -> list.filter { now - it.createdAtMs < 1100L } }
                }

                val spawnedPopups = mutableListOf<DeliveryPopup>()

                _state.update { s ->
                    val nextOres = s.ores.toMutableMap()
                    val nextAlloys = s.alloys.toMutableMap()
                    val nextSites = s.sites.toMutableMap()
                    var marksDelta = 0L

                    // 1. Mine & Shuttle Logistics for every unlocked Extraction Site
                    s.sites.forEach { (siteType, site) ->
                        if (!site.unlocked) return@forEach

                        val mineRate = ForgeMechanics.siteMineRatePerSec(s, site)
                        val nextPile = site.stockpiledOre.toMutableMap()
                        siteType.yields.forEach { (mat, share) ->
                            nextPile[mat] = (nextPile[mat] ?: 0.0) + mineRate * share * dtSec
                        }

                        val legSec = ForgeMechanics.shuttleOneWaySeconds(s, site).toFloat()
                        var prog = site.shuttleProgress
                        var inbound = site.shuttleInbound
                        var cargo = site.shuttleCargo

                        if (!inbound) {
                            // Flying OUT from Hub to Site
                            prog += dtSec / legSec
                            if (prog >= 1f) {
                                prog = 1f
                                inbound = true
                                // Load up to Cargo Capacity from Site stockpile
                                val cap = ForgeMechanics.shuttleCargoCapacity(s, site)
                                var remainingCap = cap
                                val loaded = mutableMapOf<MaterialType, Long>()
                                siteType.yields.forEach { (mat, _) ->
                                    if (remainingCap <= 0L) return@forEach
                                    val available = floor(nextPile[mat] ?: 0.0).toLong()
                                    val take = minOf(available, remainingCap)
                                    if (take > 0L) {
                                        loaded[mat] = take
                                        nextPile[mat] = ((nextPile[mat] ?: 0.0) - take).coerceAtLeast(0.0)
                                        remainingCap -= take
                                    }
                                }
                                cargo = loaded
                            }
                        } else {
                            // Flying IN from Site back to Central Foundry Hub
                            prog -= dtSec / legSec
                            if (prog <= 0f) {
                                prog = 0f
                                inbound = false
                                if (cargo.isNotEmpty()) {
                                    var deliveredMarks = 0L
                                    var mainText = ""
                                    var mainColor = siteType.yields.first().first.accentColor
                                    cargo.forEach { (mat, qty) ->
                                        if (mat in s.autoSellOres) {
                                            deliveredMarks += qty * ForgeMechanics.oreSellPrice(s, mat)
                                        } else {
                                            nextOres[mat] = (nextOres[mat] ?: 0L) + qty
                                            if (mainText.isEmpty()) {
                                                mainText = "+$qty ${mat.symbol}"
                                                mainColor = mat.accentColor
                                            }
                                        }
                                    }
                                    if (deliveredMarks > 0L) {
                                        marksDelta += deliveredMarks
                                        mainText = "+◈$deliveredMarks"
                                        mainColor = cc.xconflictionx.obsidianforge.ui.theme.ForgeColors.OrangeBright
                                    }
                                    if (mainText.isNotEmpty()) {
                                        spawnedPopups.add(
                                            DeliveryPopup(
                                                id = nextPopupId++,
                                                text = mainText,
                                                color = mainColor,
                                                angleDeg = siteType.mapAngleDeg,
                                                createdAtMs = now
                                            )
                                        )
                                    }
                                    cargo = emptyMap()
                                }
                            }
                        }

                        nextSites[siteType] = site.copy(
                            stockpiledOre = nextPile,
                            shuttleProgress = prog.coerceIn(0f, 1f),
                            shuttleInbound = inbound,
                            shuttleCargo = cargo
                        )
                    }

                    // 2. Smelter Furnace Slots (Raw Ores -> Refined Alloys)
                    val nextSmelters = s.smelters.map { slot ->
                        val alloy = slot.assignedAlloy
                        if (!slot.unlocked || alloy == null) {
                            slot
                        } else {
                            if (slot.progress == 0f) {
                                // Check if we can start smelting a batch
                                if (ForgeMechanics.canAfford(nextOres, alloy.recipe)) {
                                    alloy.recipe.forEach { (mat, needed) ->
                                        nextOres[mat] = ((nextOres[mat] ?: 0L) - needed).coerceAtLeast(0L)
                                    }
                                    slot.copy(progress = 0.01f)
                                } else {
                                    slot
                                }
                            } else {
                                val dur = ForgeMechanics.smelterDurationSec(s, alloy)
                                val nextP = slot.progress + (dtSec / dur)
                                if (nextP >= 1f) {
                                    nextAlloys[alloy] = (nextAlloys[alloy] ?: 0L) + 1L
                                    slot.copy(progress = 0f)
                                } else {
                                    slot.copy(progress = nextP)
                                }
                            }
                        }
                    }

                    // 3. Passing Rare Asteroid / Comet Event (every ~32s)
                    val nextAsteroid = when {
                        s.activeAsteroid != null -> {
                            val nextP = s.activeAsteroid.progress + dtSec / 13f
                            if (nextP >= 1f) null else s.activeAsteroid.copy(progress = nextP)
                        }
                        ticks % 960 == 300 -> {
                            val leftToRight = kotlin.random.Random.nextBoolean()
                            val y1 = 0.22f + kotlin.random.Random.nextFloat() * 0.45f
                            val y2 = (y1 + kotlin.random.Random.nextFloat() * 0.26f - 0.13f).coerceIn(0.18f, 0.72f)
                            PassingAsteroid(
                                id = nextPopupId++,
                                startX = if (leftToRight) -0.05f else 1.05f,
                                startY = y1,
                                endX = if (leftToRight) 1.05f else -0.05f,
                                endY = y2,
                                progress = 0f,
                                isGolden = kotlin.random.Random.nextFloat() < 0.35f
                            )
                        }
                        else -> null
                    }

                    s.copy(
                        emberMarks = s.emberMarks + marksDelta,
                        totalEmberMarksEarned = s.totalEmberMarksEarned + marksDelta,
                        ores = nextOres,
                        alloys = nextAlloys,
                        sites = nextSites,
                        smelters = nextSmelters,
                        activeAsteroid = nextAsteroid
                    )
                }

                if (spawnedPopups.isNotEmpty()) {
                    _deliveries.update { (it + spawnedPopups).takeLast(10) }
                }

                // Auto-save every 8 seconds (~240 ticks @ 33ms)
                if (ticks % 240 == 0) {
                    storage.save(_state.value)
                }
            }
        }
    }

    fun selectSite(siteType: ExtractionSiteType?) {
        _state.update { it.copy(selectedSite = siteType) }
    }

    fun unlockSite(siteType: ExtractionSiteType): Boolean {
        val s = _state.value
        val inst = s.sites[siteType] ?: return false
        if (inst.unlocked || s.emberMarks < siteType.unlockCostEmberMarks) return false
        val nextSites = s.sites.toMutableMap()
        nextSites[siteType] = inst.copy(unlocked = true)
        val updated = s.copy(
            emberMarks = s.emberMarks - siteType.unlockCostEmberMarks,
            sites = nextSites,
            selectedSite = siteType
        )
        _state.value = updated
        soundEngine.playForgeRelic()
        storage.save(updated)
        return true
    }

    fun upgradeSite(siteType: ExtractionSiteType, stat: SiteUpgradeStat, buyCount: Int = 1): Boolean {
        val s = _state.value
        val inst = s.sites[siteType] ?: return false
        if (!inst.unlocked) return false
        val (levelsToAdd, cost) = ForgeMechanics.siteMultiUpgradeCost(inst, stat, buyCount, s.emberMarks)
        if (levelsToAdd <= 0 || s.emberMarks < cost) return false

        val nextInst = when (stat) {
            SiteUpgradeStat.MINE_RATE -> inst.copy(mineRateLevel = inst.mineRateLevel + levelsToAdd)
            SiteUpgradeStat.SHUTTLE_SPEED -> inst.copy(shuttleSpeedLevel = inst.shuttleSpeedLevel + levelsToAdd)
            SiteUpgradeStat.CARGO -> inst.copy(cargoLevel = inst.cargoLevel + levelsToAdd)
        }
        val nextSites = s.sites.toMutableMap()
        nextSites[siteType] = nextInst
        val updated = s.copy(
            emberMarks = s.emberMarks - cost,
            sites = nextSites
        )
        _state.value = updated
        soundEngine.playUpgrade()
        storage.save(updated)
        return true
    }

    fun completeResearch(project: ResearchProject): Boolean {
        val s = _state.value
        if (!ForgeMechanics.canResearch(s, project)) return false
        val updated = s.copy(
            ores = ForgeMechanics.spend(s.ores, project.oreCost),
            alloys = ForgeMechanics.spend(s.alloys, project.alloyCost),
            completedResearch = s.completedResearch + project.id
        )
        _state.value = updated
        soundEngine.playForgeRelic()
        storage.save(updated)
        return true
    }

    fun sellOre(ore: MaterialType, fraction: Float): Boolean {
        val s = _state.value
        val owned = s.ores[ore] ?: 0L
        if (owned <= 0L) return false
        val qty = if (fraction >= 0.99f) owned else (owned * fraction).roundToLong().coerceIn(1L, owned)
        val payout = qty * ForgeMechanics.oreSellPrice(s, ore)
        val nextOres = s.ores.toMutableMap()
        nextOres[ore] = (owned - qty).coerceAtLeast(0L)
        val updated = s.copy(
            ores = nextOres,
            emberMarks = s.emberMarks + payout,
            totalEmberMarksEarned = s.totalEmberMarksEarned + payout
        )
        _state.value = updated
        soundEngine.playMarketSale()
        storage.save(updated)
        return true
    }

    fun sellAlloy(alloy: AlloyType, fraction: Float): Boolean {
        val s = _state.value
        val owned = s.alloys[alloy] ?: 0L
        if (owned <= 0L) return false
        val qty = if (fraction >= 0.99f) owned else (owned * fraction).roundToLong().coerceIn(1L, owned)
        val payout = qty * ForgeMechanics.alloySellPrice(s, alloy)
        val nextAlloys = s.alloys.toMutableMap()
        nextAlloys[alloy] = (owned - qty).coerceAtLeast(0L)
        val updated = s.copy(
            alloys = nextAlloys,
            emberMarks = s.emberMarks + payout,
            totalEmberMarksEarned = s.totalEmberMarksEarned + payout
        )
        _state.value = updated
        soundEngine.playMarketSale()
        storage.save(updated)
        return true
    }

    fun toggleAutoSellOre(ore: MaterialType) {
        _state.update { s ->
            val next = if (ore in s.autoSellOres) s.autoSellOres - ore else s.autoSellOres + ore
            s.copy(autoSellOres = next)
        }
        storage.save(_state.value)
    }

    fun unlockSmelterSlot(slotIndex: Int): Boolean {
        val s = _state.value
        val slot = s.smelters.getOrNull(slotIndex) ?: return false
        if (slot.unlocked || s.emberMarks < slot.unlockCostEmberMarks) return false
        val nextSmelters = s.smelters.map {
            if (it.slotIndex == slotIndex) it.copy(unlocked = true) else it
        }
        val updated = s.copy(
            emberMarks = s.emberMarks - slot.unlockCostEmberMarks,
            smelters = nextSmelters
        )
        _state.value = updated
        soundEngine.playUpgrade()
        storage.save(updated)
        return true
    }

    fun assignSmelterAlloy(slotIndex: Int, alloy: AlloyType?) {
        _state.update { s ->
            val nextSmelters = s.smelters.map {
                if (it.slotIndex == slotIndex && it.unlocked) {
                    it.copy(assignedAlloy = alloy, progress = 0f)
                } else {
                    it
                }
            }
            s.copy(smelters = nextSmelters)
        }
        storage.save(_state.value)
    }

    fun forgeOrAscendRelic(relic: RelicDefinition): Boolean {
        val s = _state.value
        val existing = s.forgedRelics[relic.id]
        val targetMark = (existing?.markLevel ?: 0) + 1
        if (targetMark > 3) return false
        val recipe = RelicCatalog.recipeForMark(relic, targetMark)
        if (!ForgeMechanics.canAfford(s.alloys, recipe)) return false

        val forged = if (existing == null) {
            ForgedRelic(
                relicId = relic.id,
                markLevel = 1,
                serialNumber = s.nextSerialNumber,
                forgedAtEpochMs = System.currentTimeMillis()
            )
        } else {
            existing.copy(markLevel = targetMark)
        }

        val nextRelics = s.forgedRelics.toMutableMap()
        nextRelics[relic.id] = forged
        val updated = s.copy(
            alloys = ForgeMechanics.spend(s.alloys, recipe),
            forgedRelics = nextRelics,
            nextSerialNumber = if (existing == null) s.nextSerialNumber + 1 else s.nextSerialNumber,
            newlyForgedRelic = forged
        )
        _state.value = updated
        soundEngine.playForgeRelic()
        storage.save(updated)
        return true
    }

    fun claimPassingAsteroid(): Boolean {
        val s = _state.value
        val ast = s.activeAsteroid ?: return false
        val unlockedSites = s.sites.values.filter { it.unlocked }
        val highestSite = unlockedSites.maxByOrNull { it.siteType.index } ?: return false
        val rewardOre = highestSite.siteType.yields.last().first
        val baseQty = (ForgeMechanics.siteMineRatePerSec(s, highestSite) * 28.0).roundToLong().coerceAtLeast(18L)
        val oreQty = if (ast.isGolden) baseQty * 2L else baseQty
        val bonusMarks = (oreQty * ForgeMechanics.oreSellPrice(s, rewardOre) * 0.6).roundToLong().coerceAtLeast(45L)

        val nextOres = s.ores.toMutableMap()
        nextOres[rewardOre] = (nextOres[rewardOre] ?: 0L) + oreQty
        val updated = s.copy(
            ores = nextOres,
            emberMarks = s.emberMarks + bonusMarks,
            totalEmberMarksEarned = s.totalEmberMarksEarned + bonusMarks,
            activeAsteroid = null
        )
        _state.value = updated
        _deliveries.update {
            (it + DeliveryPopup(
                id = nextPopupId++,
                text = "METEOR! +$oreQty ${rewardOre.symbol}  +◈$bonusMarks",
                color = cc.xconflictionx.obsidianforge.ui.theme.ForgeColors.OrangeBright,
                angleDeg = -90f,
                createdAtMs = System.currentTimeMillis()
            )).takeLast(10)
        }
        soundEngine.playVeinShatter()
        storage.save(updated)
        return true
    }

    fun hireManager(manager: SyndicateManager): Boolean {
        val s = _state.value
        if (manager.id in s.hiredManagers || s.emberMarks < manager.hireCostEmberMarks) return false
        val updated = s.copy(
            emberMarks = s.emberMarks - manager.hireCostEmberMarks,
            hiredManagers = s.hiredManagers + manager.id
        )
        _state.value = updated
        soundEngine.playUpgrade()
        storage.save(updated)
        return true
    }

    fun assignManagerToSite(siteType: ExtractionSiteType, managerId: String?) {
        _state.update { s ->
            val next = s.siteManagers.toMutableMap()
            if (managerId == null) {
                next.remove(siteType)
            } else if (managerId in s.hiredManagers) {
                // Unassign from any previous site first
                val prevEntry = next.entries.find { it.value == managerId }
                if (prevEntry != null) next.remove(prevEntry.key)
                next[siteType] = managerId
            }
            s.copy(siteManagers = next)
        }
        storage.save(_state.value)
    }

    fun ascendEmpire(): Boolean {
        val s = _state.value
        val earnedShards = ForgeMechanics.pendingSovereignShards(s)
        if (earnedShards <= 0L) return false
        val resetState = GameState(
            emberMarks = 120L,
            sovereignShards = s.sovereignShards + earnedShards,
            ascensionCount = s.ascensionCount + 1,
            forgedRelics = s.forgedRelics,
            nextSerialNumber = s.nextSerialNumber,
            hiredManagers = s.hiredManagers,
            totalEmberMarksEarned = s.totalEmberMarksEarned,
            soundSettings = s.soundSettings,
            offlineGainSummary = "Empire Ascended! Gained +✦$earnedShards Sovereign Shards (+${(s.sovereignShards + earnedShards) * 25}% Global Boost)."
        )
        _state.value = resetState
        soundEngine.playForgeRelic()
        storage.save(resetState)
        return true
    }

    fun dismissRelicReveal() {
        _state.update { it.copy(newlyForgedRelic = null) }
    }

    fun dismissOfflineSummary() {
        _state.update { it.copy(offlineGainSummary = null) }
    }

    fun toggleMute() {
        val current = _state.value.soundSettings
        updateSoundSettings(current.copy(isMuted = !current.isMuted))
    }

    fun updateSoundSettings(newSettings: SoundSettings) {
        val updated = _state.value.copy(soundSettings = newSettings)
        _state.value = updated
        soundEngine.updateSettings(newSettings)
        storage.save(updated)
    }

    fun playTestSound() {
        soundEngine.playTestChime()
    }

    fun onAppPause() {
        soundEngine.onPause()
        storage.save(_state.value)
    }

    fun onAppResume() {
        soundEngine.onResume()
    }

    override fun onCleared() {
        storage.save(_state.value)
        soundEngine.release()
        super.onCleared()
    }
}
