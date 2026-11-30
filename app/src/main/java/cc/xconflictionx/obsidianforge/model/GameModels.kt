package cc.xconflictionx.obsidianforge.model

import androidx.compose.ui.graphics.Color

enum class MaterialType(
    val displayName: String,
    val symbol: String,
    val accentColor: Color,
    val baseEmberValue: Long
) {
    OBSIDIAN_ORE("Obsidian Ore", "Ob", Color(0xFFB8B0A0), 3L),
    FERRITE_ORE("Ferrite Ore", "Fe", Color(0xFFD49A5A), 6L),
    EMBER_QUARTZ("Ember Quartz", "Eq", Color(0xFFF38020), 14L),
    PYRITE_ORE("Pyrite Ore", "Py", Color(0xFFE8C15A), 28L),
    AETHER_SHARD("Aether Shard", "Ae", Color(0xFF7CC6D6), 65L),
    VOID_TITANIUM("Void Titanium", "Vt", Color(0xFFA78BFA), 140L),
    QUANTUM_DUST("Quantum Dust", "Qd", Color(0xFFF4B942), 320L)
}

enum class AlloyType(
    val displayName: String,
    val symbol: String,
    val accentColor: Color,
    val smeltSeconds: Float,
    val emberValue: Long,
    val recipe: Map<MaterialType, Long>
) {
    OBSIDIAN_INGOT(
        "Obsidian Ingot", "Ob-Bar", Color(0xFFD4CFC4), 6f, 65L,
        mapOf(MaterialType.OBSIDIAN_ORE to 15L)
    ),
    FERRITE_STEEL(
        "Ferrite Steel", "Fe-Bar", Color(0xFFD99B52), 9f, 150L,
        mapOf(MaterialType.FERRITE_ORE to 16L, MaterialType.OBSIDIAN_ORE to 8L)
    ),
    EMBER_BRONZE(
        "Ember Bronze", "Em-Bar", Color(0xFFF38020), 13f, 380L,
        mapOf(MaterialType.EMBER_QUARTZ to 12L, MaterialType.FERRITE_ORE to 14L)
    ),
    PYRITE_GOLD(
        "Pyrite Gold", "Py-Bar", Color(0xFFF2C94C), 17f, 820L,
        mapOf(MaterialType.PYRITE_ORE to 14L, MaterialType.EMBER_QUARTZ to 10L)
    ),
    AETHER_GLASS(
        "Aether Glass", "Ae-Bar", Color(0xFF7CC6D6), 22f, 1900L,
        mapOf(MaterialType.AETHER_SHARD to 14L, MaterialType.PYRITE_ORE to 12L)
    ),
    VOID_ALLOY(
        "Void Alloy", "Vt-Bar", Color(0xFFB794F4), 28f, 4800L,
        mapOf(MaterialType.VOID_TITANIUM to 12L, MaterialType.QUANTUM_DUST to 6L)
    )
}

enum class ExtractionSiteType(
    val index: Int,
    val displayName: String,
    val sectorCode: String,
    val unlockCostEmberMarks: Long,
    val mapAngleDeg: Float,
    val mapDistanceFraction: Float, // 0.25..0.88 from hub
    val nodeRadiusDp: Float,
    val yields: List<Pair<MaterialType, Float>> // sums to 1.0f
) {
    SHAFT_ALPHA(
        1, "Basalt Shaft I", "SEC-01", 0L, -145f, 0.34f, 22f,
        listOf(MaterialType.OBSIDIAN_ORE to 1.0f)
    ),
    FERRITE_QUARRY(
        2, "Ferrite Quarry", "SEC-02", 120L, -35f, 0.42f, 24f,
        listOf(MaterialType.OBSIDIAN_ORE to 0.45f, MaterialType.FERRITE_ORE to 0.55f)
    ),
    EMBER_FISSURE(
        3, "Ember Fissure", "SEC-03", 480L, 42f, 0.52f, 25f,
        listOf(MaterialType.FERRITE_ORE to 0.50f, MaterialType.EMBER_QUARTZ to 0.50f)
    ),
    CALDERA_VEIN(
        4, "Caldera Vein", "SEC-04", 1800L, 145f, 0.62f, 26f,
        listOf(MaterialType.EMBER_QUARTZ to 0.45f, MaterialType.PYRITE_ORE to 0.55f)
    ),
    CRYO_RIFT(
        5, "Cryo Rift", "SEC-05", 6500L, -92f, 0.72f, 27f,
        listOf(MaterialType.PYRITE_ORE to 0.40f, MaterialType.AETHER_SHARD to 0.60f)
    ),
    ABYSSAL_FAULT(
        6, "Abyssal Fault", "SEC-06", 22000L, 18f, 0.80f, 28f,
        listOf(MaterialType.AETHER_SHARD to 0.45f, MaterialType.VOID_TITANIUM to 0.55f)
    ),
    SINGULARITY_CORE(
        7, "Singularity Well", "SEC-07", 85000L, 108f, 0.86f, 30f,
        listOf(MaterialType.VOID_TITANIUM to 0.50f, MaterialType.QUANTUM_DUST to 0.50f)
    )
}

data class SiteInstance(
    val siteType: ExtractionSiteType,
    val unlocked: Boolean = false,
    val mineRateLevel: Int = 1,
    val shuttleSpeedLevel: Int = 1,
    val cargoLevel: Int = 1,
    val stockpiledOre: Map<MaterialType, Double> = emptyMap(),
    // Shuttle logistics animation state
    val shuttleProgress: Float = 0f, // 0 = at Hub, 1 = at Site
    val shuttleInbound: Boolean = false,
    val shuttleCargo: Map<MaterialType, Long> = emptyMap()
) {
    fun totalStockpiled(): Double = stockpiledOre.values.sum()
    fun totalCargo(): Long = shuttleCargo.values.sum()
}

data class SmelterSlot(
    val slotIndex: Int,
    val unlocked: Boolean = false,
    val assignedAlloy: AlloyType? = null,
    val progress: Float = 0f, // 0f..1f
    val unlockCostEmberMarks: Long = 0L
)

enum class RelicRarity(
    val label: String,
    val color: Color,
    val containerColor: Color
) {
    UNCOMMON("UNCOMMON", Color(0xFF9EC5A2), Color(0xFF142116)),
    RARE("RARE", Color(0xFF7CC6D6), Color(0xFF112026)),
    EPIC("EPIC", Color(0xFFB794F4), Color(0xFF1F162B)),
    MYTHIC("MYTHIC", Color(0xFFF38020), Color(0xFF2B1A0D))
}

enum class RelicShape {
    COMPASS,
    GAUNTLET,
    AUTOMATON_CORE,
    REACTOR,
    CHRONOMETER,
    CROWN,
    MONOLITH,
    BLADE,
    LANTERN,
    ORRERY,
    SOVEREIGN_MASK,
    OBSIDIAN_HEART
}

enum class RelicBonusType {
    MINE_RATE,
    SHUTTLE_SPEED,
    CARGO_CAPACITY,
    SMELT_SPEED,
    MARKET_VALUE
}

data class RelicDefinition(
    val id: String,
    val name: String,
    val title: String,
    val rarity: RelicRarity,
    val shape: RelicShape,
    val primaryColor: Color,
    val secondaryColor: Color,
    val lore: String,
    val bonusType: RelicBonusType,
    val bonusPercentPerMark: Int,
    val bonusDescription: String,
    val alloyRecipe: Map<AlloyType, Long>
)

data class ForgedRelic(
    val relicId: String,
    val markLevel: Int = 1,
    val serialNumber: Int = 1,
    val forgedAtEpochMs: Long = 0L
)

data class SoundSettings(
    val isMuted: Boolean = true,
    val masterVolume: Float = 0.80f,
    val sfxVolume: Float = 0.85f,
    val ambientVolume: Float = 0.30f,
    val hapticsEnabled: Boolean = true
)

data class DeliveryPopup(
    val id: Long,
    val text: String,
    val color: Color,
    val angleDeg: Float,
    val createdAtMs: Long
)

enum class ResearchBonusType {
    MINE_RATE,
    SHUTTLE_SPEED,
    CARGO_CAPACITY,
    SMELT_SPEED,
    MARKET_VALUE
}

data class ResearchProject(
    val id: String,
    val name: String,
    val subtitle: String,
    val bonusType: ResearchBonusType,
    val bonusPercent: Int,
    val prereqId: String? = null,
    val oreCost: Map<MaterialType, Long> = emptyMap(),
    val alloyCost: Map<AlloyType, Long> = emptyMap()
)

object ResearchCatalog {
    val allProjects: List<ResearchProject> = listOf(
        ResearchProject(
            id = "seismic_bore",
            name = "Seismic Bore Resonance",
            subtitle = "+35% All Sector Mine Rate",
            bonusType = ResearchBonusType.MINE_RATE,
            bonusPercent = 35,
            oreCost = mapOf(MaterialType.OBSIDIAN_ORE to 45L)
        ),
        ResearchProject(
            id = "twin_thrusters",
            name = "Twin-Thruster Manifold",
            subtitle = "+30% All Shuttle Flight Speed",
            bonusType = ResearchBonusType.SHUTTLE_SPEED,
            bonusPercent = 30,
            prereqId = "seismic_bore",
            oreCost = mapOf(MaterialType.OBSIDIAN_ORE to 60L, MaterialType.FERRITE_ORE to 35L)
        ),
        ResearchProject(
            id = "blast_chimneys",
            name = "Pressurized Blast Chimneys",
            subtitle = "+35% Smelter Furnace Speed",
            bonusType = ResearchBonusType.SMELT_SPEED,
            bonusPercent = 35,
            prereqId = "seismic_bore",
            alloyCost = mapOf(AlloyType.OBSIDIAN_INGOT to 3L)
        ),
        ResearchProject(
            id = "cargo_bulkheads",
            name = "Expanded Cargo Bulkheads",
            subtitle = "+40% Shuttle Cargo Hold",
            bonusType = ResearchBonusType.CARGO_CAPACITY,
            bonusPercent = 40,
            prereqId = "twin_thrusters",
            alloyCost = mapOf(AlloyType.FERRITE_STEEL to 3L, AlloyType.OBSIDIAN_INGOT to 4L)
        ),
        ResearchProject(
            id = "gilded_ledger",
            name = "Gilded Ledger Syndicate",
            subtitle = "+30% Ore & Alloy Sale Value",
            bonusType = ResearchBonusType.MARKET_VALUE,
            bonusPercent = 30,
            prereqId = "blast_chimneys",
            alloyCost = mapOf(AlloyType.EMBER_BRONZE to 3L, AlloyType.FERRITE_STEEL to 3L)
        ),
        ResearchProject(
            id = "overclock_smelter",
            name = "Overclocked Furnace Relay",
            subtitle = "+50% Smelter Furnace Speed",
            bonusType = ResearchBonusType.SMELT_SPEED,
            bonusPercent = 50,
            prereqId = "gilded_ledger",
            alloyCost = mapOf(AlloyType.PYRITE_GOLD to 4L, AlloyType.EMBER_BRONZE to 4L)
        ),
        ResearchProject(
            id = "deep_crust_tap",
            name = "Deep-Crust Core Tap",
            subtitle = "+65% All Sector Mine Rate",
            bonusType = ResearchBonusType.MINE_RATE,
            bonusPercent = 65,
            prereqId = "cargo_bulkheads",
            alloyCost = mapOf(AlloyType.AETHER_GLASS to 4L, AlloyType.PYRITE_GOLD to 4L)
        ),
        ResearchProject(
            id = "metropolis_charter",
            name = "Metropolis Grand Charter",
            subtitle = "+100% Ore & Alloy Sale Value",
            bonusType = ResearchBonusType.MARKET_VALUE,
            bonusPercent = 100,
            prereqId = "deep_crust_tap",
            alloyCost = mapOf(AlloyType.VOID_ALLOY to 4L, AlloyType.AETHER_GLASS to 5L)
        )
    )

    fun byId(id: String): ResearchProject? = allProjects.find { it.id == id }
}

enum class ManagerRole(val label: String) {
    MINER("Mine Rate"),
    DISPATCHER("Shuttle Speed"),
    QUARTERMASTER("Cargo Hold"),
    DIRECTOR("Mine + Speed"),
    BARON("All Stats + Smelt")
}

data class SyndicateManager(
    val id: String,
    val name: String,
    val title: String,
    val role: ManagerRole,
    val hireCostEmberMarks: Long,
    val mineBonusPct: Int = 0,
    val speedBonusPct: Int = 0,
    val cargoBonusPct: Int = 0,
    val globalSmeltBonusPct: Int = 0
)

object ManagerCatalog {
    val allManagers: List<SyndicateManager> = listOf(
        SyndicateManager("mercer", "Vance Mercer", "Chief Bore Foreman", ManagerRole.MINER, 320L, mineBonusPct = 55),
        SyndicateManager("sterling", "Clara Sterling", "Airship Dispatcher", ManagerRole.DISPATCHER, 420L, speedBonusPct = 55),
        SyndicateManager("kade", "Orson Kade", "Freight Quartermaster", ManagerRole.QUARTERMASTER, 560L, cargoBonusPct = 65),
        SyndicateManager("voss", "Elena Voss", "Operations Director", ManagerRole.DIRECTOR, 2400L, mineBonusPct = 40, speedBonusPct = 40),
        SyndicateManager("baron", "The Foundry Baron", "Metropolis Magnate", ManagerRole.BARON, 12000L, mineBonusPct = 65, speedBonusPct = 65, cargoBonusPct = 65, globalSmeltBonusPct = 30)
    )

    fun byId(id: String): SyndicateManager? = allManagers.find { it.id == id }
}

data class PassingAsteroid(
    val id: Long,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val progress: Float = 0f, // 0f..1f
    val isGolden: Boolean = false
)

data class GameState(
    val emberMarks: Long = 60L,
    val sovereignShards: Long = 0L,
    val ascensionCount: Int = 0,
    val ores: Map<MaterialType, Long> = emptyMap(),
    val alloys: Map<AlloyType, Long> = emptyMap(),
    val autoSellOres: Set<MaterialType> = emptySet(),
    val sites: Map<ExtractionSiteType, SiteInstance> = defaultSites(),
    val selectedSite: ExtractionSiteType? = null,
    val smelters: List<SmelterSlot> = defaultSmelters(),
    val completedResearch: Set<String> = emptySet(),
    val hiredManagers: Set<String> = emptySet(),
    val siteManagers: Map<ExtractionSiteType, String> = emptyMap(),
    val activeAsteroid: PassingAsteroid? = null,
    val forgedRelics: Map<String, ForgedRelic> = emptyMap(),
    val nextSerialNumber: Int = 1,
    val totalEmberMarksEarned: Long = 0L,
    val soundSettings: SoundSettings = SoundSettings(isMuted = true),
    val newlyForgedRelic: ForgedRelic? = null,
    val offlineGainSummary: String? = null
) {
    companion object {
        fun defaultSites(): Map<ExtractionSiteType, SiteInstance> =
            ExtractionSiteType.entries.associateWith { st ->
                SiteInstance(
                    siteType = st,
                    unlocked = st == ExtractionSiteType.SHAFT_ALPHA
                )
            }

        fun defaultSmelters(): List<SmelterSlot> = listOf(
            SmelterSlot(slotIndex = 0, unlocked = true, assignedAlloy = AlloyType.OBSIDIAN_INGOT, unlockCostEmberMarks = 0L),
            SmelterSlot(slotIndex = 1, unlocked = false, assignedAlloy = null, unlockCostEmberMarks = 750L),
            SmelterSlot(slotIndex = 2, unlocked = false, assignedAlloy = null, unlockCostEmberMarks = 4500L)
        )
    }
}

object RelicCatalog {
    val allRelics: List<RelicDefinition> = listOf(
        RelicDefinition(
            id = "ember_compass",
            name = "Ember Compass",
            title = "Seismic Wayfinder",
            rarity = RelicRarity.UNCOMMON,
            shape = RelicShape.COMPASS,
            primaryColor = Color(0xFFD99B43),
            secondaryColor = Color(0xFFEAE2D0),
            lore = "An etched brass compass needle tuned to subterranean basalt fault lines.",
            bonusType = RelicBonusType.MINE_RATE,
            bonusPercentPerMark = 20,
            bonusDescription = "+20% All Site Mine Rate per Mark",
            alloyRecipe = mapOf(AlloyType.OBSIDIAN_INGOT to 3L)
        ),
        RelicDefinition(
            id = "obsidian_gauntlet",
            name = "Obsidian Gauntlet",
            title = "Hydraulic Hauler Brace",
            rarity = RelicRarity.UNCOMMON,
            shape = RelicShape.GAUNTLET,
            primaryColor = Color(0xFFF38020),
            secondaryColor = Color(0xFFA8A29E),
            lore = "Reinforced vulcanized iron joints that expand shuttle cargo holds.",
            bonusType = RelicBonusType.CARGO_CAPACITY,
            bonusPercentPerMark = 25,
            bonusDescription = "+25% Shuttle Cargo Capacity per Mark",
            alloyRecipe = mapOf(AlloyType.OBSIDIAN_INGOT to 4L, AlloyType.FERRITE_STEEL to 2L)
        ),
        RelicDefinition(
            id = "ferrite_automaton_core",
            name = "Ferrite Automaton",
            title = "Noir Ledger Engine",
            rarity = RelicRarity.UNCOMMON,
            shape = RelicShape.AUTOMATON_CORE,
            primaryColor = Color(0xFF9EC5A2),
            secondaryColor = Color(0xFFD99B43),
            lore = "A ticking mechanical broker that commands higher Ember Mark prices.",
            bonusType = RelicBonusType.MARKET_VALUE,
            bonusPercentPerMark = 20,
            bonusDescription = "+20% Ore & Alloy Sale Value per Mark",
            alloyRecipe = mapOf(AlloyType.FERRITE_STEEL to 4L, AlloyType.OBSIDIAN_INGOT to 3L)
        ),
        RelicDefinition(
            id = "magma_heart_reactor",
            name = "Magma Heart",
            title = "Blast Furnace Core",
            rarity = RelicRarity.RARE,
            shape = RelicShape.REACTOR,
            primaryColor = Color(0xFFEF6C45),
            secondaryColor = Color(0xFFF2C94C),
            lore = "A pressurized bronze crucible that superheats every smelter slot.",
            bonusType = RelicBonusType.SMELT_SPEED,
            bonusPercentPerMark = 25,
            bonusDescription = "+25% Smelter Speed per Mark",
            alloyRecipe = mapOf(AlloyType.EMBER_BRONZE to 3L, AlloyType.FERRITE_STEEL to 4L)
        ),
        RelicDefinition(
            id = "pyrite_chronometer",
            name = "Pyrite Chronometer",
            title = "Dispatch Regulator",
            rarity = RelicRarity.RARE,
            shape = RelicShape.CHRONOMETER,
            primaryColor = Color(0xFFF2C94C),
            secondaryColor = Color(0xFFEAE2D0),
            lore = "Synchronizes shuttle flight vectors across every deep-shaft corridor.",
            bonusType = RelicBonusType.SHUTTLE_SPEED,
            bonusPercentPerMark = 25,
            bonusDescription = "+25% Shuttle Flight Speed per Mark",
            alloyRecipe = mapOf(AlloyType.PYRITE_GOLD to 3L, AlloyType.EMBER_BRONZE to 3L)
        ),
        RelicDefinition(
            id = "volcanic_crown",
            name = "Volcanic Crown",
            title = "Foundry Baron Diadem",
            rarity = RelicRarity.RARE,
            shape = RelicShape.CROWN,
            primaryColor = Color(0xFFF38020),
            secondaryColor = Color(0xFFFDE047),
            lore = "Cast in gilded pyrite and obsidian filigree. A symbol of industrial dominion.",
            bonusType = RelicBonusType.MINE_RATE,
            bonusPercentPerMark = 35,
            bonusDescription = "+35% All Site Mine Rate per Mark",
            alloyRecipe = mapOf(AlloyType.PYRITE_GOLD to 5L, AlloyType.EMBER_BRONZE to 4L)
        ),
        RelicDefinition(
            id = "cryo_prism_monolith",
            name = "Cryo-Prism Monolith",
            title = "Abyssal Condenser",
            rarity = RelicRarity.EPIC,
            shape = RelicShape.MONOLITH,
            primaryColor = Color(0xFF7CC6D6),
            secondaryColor = Color(0xFFEAE2D0),
            lore = "Refracts furnace waste heat into pure smelting acceleration.",
            bonusType = RelicBonusType.SMELT_SPEED,
            bonusPercentPerMark = 40,
            bonusDescription = "+40% Smelter Speed per Mark",
            alloyRecipe = mapOf(AlloyType.AETHER_GLASS to 3L, AlloyType.PYRITE_GOLD to 4L)
        ),
        RelicDefinition(
            id = "aether_blade",
            name = "Aether Blade",
            title = "Rift-Bore Lance",
            rarity = RelicRarity.EPIC,
            shape = RelicShape.BLADE,
            primaryColor = Color(0xFF93C5FD),
            secondaryColor = Color(0xFF7CC6D6),
            lore = "A crystalline cutting spire that slices through deep-crust bedrock effortlessly.",
            bonusType = RelicBonusType.MINE_RATE,
            bonusPercentPerMark = 55,
            bonusDescription = "+55% All Site Mine Rate per Mark",
            alloyRecipe = mapOf(AlloyType.AETHER_GLASS to 5L, AlloyType.PYRITE_GOLD to 5L)
        ),
        RelicDefinition(
            id = "void_lantern",
            name = "Void Lantern",
            title = "Noir Beacon of the Deep",
            rarity = RelicRarity.EPIC,
            shape = RelicShape.LANTERN,
            primaryColor = Color(0xFFB794F4),
            secondaryColor = Color(0xFF7CC6D6),
            lore = "Guides autonomous shuttles through pitch-black abyssal corridors at double velocity.",
            bonusType = RelicBonusType.SHUTTLE_SPEED,
            bonusPercentPerMark = 45,
            bonusDescription = "+45% Shuttle Flight Speed per Mark",
            alloyRecipe = mapOf(AlloyType.VOID_ALLOY to 3L, AlloyType.AETHER_GLASS to 4L)
        ),
        RelicDefinition(
            id = "singularity_orrery",
            name = "Singularity Orrery",
            title = "Graviton Astrolabe",
            rarity = RelicRarity.MYTHIC,
            shape = RelicShape.ORRERY,
            primaryColor = Color(0xFFC084FC),
            secondaryColor = Color(0xFFF2C94C),
            lore = "Interlocking brass and void-alloy rings bending cargo mass into miniature pockets.",
            bonusType = RelicBonusType.CARGO_CAPACITY,
            bonusPercentPerMark = 75,
            bonusDescription = "+75% Shuttle Cargo Capacity per Mark",
            alloyRecipe = mapOf(AlloyType.VOID_ALLOY to 5L, AlloyType.AETHER_GLASS to 5L)
        ),
        RelicDefinition(
            id = "starlight_sovereign_mask",
            name = "Sovereign Mask",
            title = "Visage of the Metropolis",
            rarity = RelicRarity.MYTHIC,
            shape = RelicShape.SOVEREIGN_MASK,
            primaryColor = Color(0xFFF4B942),
            secondaryColor = Color(0xFFEAE2D0),
            lore = "An Art-Deco ceremonial helm forged for the undisputed architect of the deep.",
            bonusType = RelicBonusType.MARKET_VALUE,
            bonusPercentPerMark = 65,
            bonusDescription = "+65% Ore & Alloy Sale Value per Mark",
            alloyRecipe = mapOf(AlloyType.VOID_ALLOY to 7L, AlloyType.PYRITE_GOLD to 8L)
        ),
        RelicDefinition(
            id = "obsidian_heart",
            name = "The Obsidian Heart",
            title = "Apex Metropolis Relic",
            rarity = RelicRarity.MYTHIC,
            shape = RelicShape.OBSIDIAN_HEART,
            primaryColor = Color(0xFFF38020),
            secondaryColor = Color(0xFFFDE047),
            lore = "The crowning artifact of Obsidian Forge — uniting all six refined alloys into one eternal core.",
            bonusType = RelicBonusType.MINE_RATE,
            bonusPercentPerMark = 120,
            bonusDescription = "+120% All Site Mine Rate per Mark",
            alloyRecipe = mapOf(
                AlloyType.OBSIDIAN_INGOT to 8L,
                AlloyType.EMBER_BRONZE to 6L,
                AlloyType.AETHER_GLASS to 6L,
                AlloyType.VOID_ALLOY to 6L
            )
        )
    )

    fun byId(id: String): RelicDefinition? = allRelics.find { it.id == id }

    fun recipeForMark(relic: RelicDefinition, targetMark: Int): Map<AlloyType, Long> {
        val mult = when (targetMark) {
            1 -> 1.0
            2 -> 2.3
            else -> 4.5
        }
        return relic.alloyRecipe.mapValues { (_, qty) -> (qty * mult).toLong().coerceAtLeast(1L) }
    }
}
