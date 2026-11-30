package cc.xconflictionx.obsidianforge.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cc.xconflictionx.obsidianforge.model.AlloyType
import cc.xconflictionx.obsidianforge.model.ExtractionSiteType
import cc.xconflictionx.obsidianforge.model.ForgedRelic
import cc.xconflictionx.obsidianforge.model.GameState
import cc.xconflictionx.obsidianforge.model.ManagerCatalog
import cc.xconflictionx.obsidianforge.model.MaterialType
import cc.xconflictionx.obsidianforge.model.RelicCatalog
import cc.xconflictionx.obsidianforge.model.RelicDefinition
import cc.xconflictionx.obsidianforge.model.RelicRarity
import cc.xconflictionx.obsidianforge.model.ResearchCatalog
import cc.xconflictionx.obsidianforge.model.ResearchProject
import cc.xconflictionx.obsidianforge.model.SiteInstance
import cc.xconflictionx.obsidianforge.model.SmelterSlot
import cc.xconflictionx.obsidianforge.model.SoundSettings
import cc.xconflictionx.obsidianforge.model.SyndicateManager
import cc.xconflictionx.obsidianforge.ui.components.NoirEmpireCanvas
import cc.xconflictionx.obsidianforge.ui.components.RelicArtwork
import cc.xconflictionx.obsidianforge.viewmodel.ForgeMechanics
import cc.xconflictionx.obsidianforge.viewmodel.ForgeViewModel
import cc.xconflictionx.obsidianforge.viewmodel.SiteUpgradeStat
import kotlin.math.roundToInt

private val NoirInk = Color(0xFF0A0A0C)
private val NoirPanel = Color(0xEE121114)
private val NoirCard = Color(0xFF18171B)
private val NoirIvory = Color(0xFFEAE2D0)
private val NoirMuted = Color(0xFFA69E8E)
private val NoirSubtle = Color(0xFF6E685E)
private val NoirBrass = Color(0xFFD99B43)
private val NoirAmber = Color(0xFFF38020)
private val NoirBorder = Color(0xFF3A352C)
private val NoirSuccess = Color(0xFF9EC5A2)

private enum class OverlayDrawer(val label: String, val icon: ImageVector) {
    RESOURCES("Cargo", Icons.Filled.Inventory2),
    SMELTER("Smelter", Icons.Filled.Whatshot),
    RESEARCH("Tech", Icons.Filled.Science),
    FORGE("Forge", Icons.Filled.LocalFireDepartment),
    VAULT("Vault", Icons.Filled.Diamond)
}

@Composable
fun ObsidianForgeApp(viewModel: ForgeViewModel) {
    val state by viewModel.state.collectAsState()
    val deliveries by viewModel.deliveries.collectAsState()

    var activeDrawer by remember { mutableStateOf<OverlayDrawer?>(null) }
    var showSoundSettings by remember { mutableStateOf(false) }
    var showCitadelModal by remember { mutableStateOf(false) }
    var pickingManagerForSite by remember { mutableStateOf<ExtractionSiteType?>(null) }
    var inspectedRelic by remember { mutableStateOf<RelicDefinition?>(null) }
    var pickingAlloyForSlot by remember { mutableStateOf<Int?>(null) }

    val readyForgeCount = remember(state.alloys, state.forgedRelics) {
        RelicCatalog.allRelics.count { relic ->
            val existing = state.forgedRelics[relic.id]
            val targetMark = (existing?.markLevel ?: 0) + 1
            targetMark <= 3 && ForgeMechanics.canAfford(
                state.alloys,
                RelicCatalog.recipeForMark(relic, targetMark)
            )
        }
    }
    val readyResearchCount = remember(state.ores, state.alloys, state.completedResearch) {
        ResearchCatalog.allProjects.count { ForgeMechanics.canResearch(state, it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoirInk)
    ) {
        // 1. FULL-SCREEN LIVE NOIR EMPIRE MAP (always running!)
        NoirEmpireCanvas(
            state = state,
            deliveries = deliveries,
            onSelectSite = { site ->
                activeDrawer = null
                viewModel.selectSite(site)
            },
            onTapCitadel = {
                activeDrawer = null
                viewModel.selectSite(null)
                showCitadelModal = true
            },
            onTapAsteroid = { viewModel.claimPassingAsteroid() },
            modifier = Modifier.fillMaxSize()
        )

        // 2. FLOATING ART-DECO TOP HUD BAR + LIVE SMELTER MINI-STRIP
        Column(modifier = Modifier.align(Alignment.TopCenter)) {
            NoirTopHudBar(
                state = state,
                onQuickToggleMute = { viewModel.toggleMute() },
                onOpenSoundSettings = { showSoundSettings = true }
            )
            LiveSmelterStrip(
                smelters = state.smelters,
                onOpenSmelter = {
                    viewModel.selectSite(null)
                    activeDrawer = OverlayDrawer.SMELTER
                }
            )
        }

        // Offline haul banner
        state.offlineGainSummary?.let { summary ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 68.dp, start = 14.dp, end = 14.dp)
                    .fillMaxWidth()
                    .background(Color(0xEE21180E))
                    .border(1.2.dp, NoirBrass)
                    .clickable { viewModel.dismissOfflineSummary() }
                    .padding(10.dp)
            ) {
                Text(
                    text = "$summary  (TAP TO DISMISS)",
                    color = NoirIvory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 3. BOTTOM AREA: Either Site Control Panel OR Active Drawer Overlay + Floating Bottom Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            if (activeDrawer != null) {
                NoirDrawerOverlay(
                    drawer = activeDrawer!!,
                    state = state,
                    onClose = { activeDrawer = null },
                    onSellOre = { ore, frac -> viewModel.sellOre(ore, frac) },
                    onSellAlloy = { alloy, frac -> viewModel.sellAlloy(alloy, frac) },
                    onToggleAutoSell = { viewModel.toggleAutoSellOre(it) },
                    onUnlockSmelter = { viewModel.unlockSmelterSlot(it) },
                    onPickAlloyForSlot = { pickingAlloyForSlot = it },
                    onCompleteResearch = { viewModel.completeResearch(it) },
                    onForgeRelic = { viewModel.forgeOrAscendRelic(it) },
                    onInspectRelic = { inspectedRelic = it }
                )
            } else {
                val selectedSite = state.selectedSite?.let { state.sites[it] }
                if (selectedSite != null) {
                    SiteInspectorBar(
                        state = state,
                        site = selectedSite,
                        onClose = { viewModel.selectSite(null) },
                        onUnlock = { viewModel.unlockSite(selectedSite.siteType) },
                        onUpgrade = { stat, count -> viewModel.upgradeSite(selectedSite.siteType, stat, count) },
                        onOpenManagers = { pickingManagerForSite = selectedSite.siteType }
                    )
                } else {
                    // Subtle map hint pill when nothing is selected
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xCC121114))
                                .border(1.dp, NoirBorder)
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "TAP SECTORS TO UPGRADE  •  PINCH & DRAG TO EXPLORE",
                                color = NoirMuted,
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                        }
                    }
                }
            }

            // Floating Art-Deco Bottom Dock
            NoirBottomDock(
                activeDrawer = activeDrawer,
                readyResearchCount = readyResearchCount,
                readyForgeCount = readyForgeCount,
                vaultCount = state.forgedRelics.size,
                onToggleDrawer = { drawer ->
                    viewModel.selectSite(null)
                    activeDrawer = if (activeDrawer == drawer) null else drawer
                }
            )
        }
    }

    // Alloy Picker Dialog for a Smelter Slot
    pickingAlloyForSlot?.let { slotIndex ->
        AlloyPickerDialog(
            state = state,
            onSelect = { alloy ->
                viewModel.assignSmelterAlloy(slotIndex, alloy)
                pickingAlloyForSlot = null
            },
            onDismiss = { pickingAlloyForSlot = null }
        )
    }

    // Manager Roster Dialog for a Sector
    pickingManagerForSite?.let { targetSite ->
        ManagerRosterDialog(
            state = state,
            siteType = targetSite,
            onHire = { viewModel.hireManager(it) },
            onAssign = { mId ->
                viewModel.assignManagerToSite(targetSite, mId)
                pickingManagerForSite = null
            },
            onDismiss = { pickingManagerForSite = null }
        )
    }

    if (showCitadelModal) {
        CitadelCommandDialog(
            state = state,
            onAscend = {
                if (viewModel.ascendEmpire()) showCitadelModal = false
            },
            onDismiss = { showCitadelModal = false }
        )
    }

    if (showSoundSettings) {
        SoundSettingsDialog(
            settings = state.soundSettings,
            onToggleMute = { viewModel.toggleMute() },
            onUpdateSettings = { viewModel.updateSoundSettings(it) },
            onTestChime = { viewModel.playTestSound() },
            onDismiss = { showSoundSettings = false }
        )
    }

    inspectedRelic?.let { relic ->
        val forged = state.forgedRelics[relic.id]
        RelicInspectDialog(
            relic = relic,
            forged = forged,
            alloys = state.alloys,
            onForgeOrAscend = { viewModel.forgeOrAscendRelic(relic) },
            onDismiss = { inspectedRelic = null }
        )
    }

    state.newlyForgedRelic?.let { forged ->
        RelicCatalog.byId(forged.relicId)?.let { relic ->
            RelicForgedRevealDialog(
                relic = relic,
                forged = forged,
                onDismiss = { viewModel.dismissRelicReveal() }
            )
        }
    }
}

@Composable
private fun LiveSmelterStrip(
    smelters: List<SmelterSlot>,
    onOpenSmelter: () -> Unit
) {
    val active = smelters.filter { it.unlocked && it.assignedAlloy != null }
    if (active.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xBB0D0C0F))
            .clickable { onOpenSmelter() }
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        active.forEach { slot ->
            val alloy = slot.assignedAlloy ?: return@forEach
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = alloy.symbol.uppercase(),
                        color = alloy.accentColor,
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (slot.progress > 0f) "${(slot.progress * 100).roundToInt()}%" else "WAIT",
                        color = if (slot.progress > 0f) NoirAmber else NoirSubtle,
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { slot.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp),
                    color = alloy.accentColor,
                    trackColor = NoirInk
                )
            }
        }
    }
}

@Composable
private fun NoirTopHudBar(
    state: GameState,
    onQuickToggleMute: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMuted = state.soundSettings.isMuted
    val empireVal = ForgeMechanics.empireValue(state)
    val orePerSec = ForgeMechanics.totalOrePerSec(state)
    val fleet = ForgeMechanics.totalActiveShuttles(state)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEE141215), Color(0xCC0A090C))
                )
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "◆ OBSIDIAN FORGE ◆",
                    color = NoirIvory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.8.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "◈ ${formatCompact(state.emberMarks)} EM",
                        color = NoirAmber,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${"%.1f".format(orePerSec)}/s • $fleet SHIPS • VAL ◈${formatCompact(empireVal)}",
                        color = NoirBrass,
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick 1-Tap Mute / Unmute Button
            Box(
                modifier = Modifier
                    .background(if (isMuted) NoirCard else Color(0xFF281A0D))
                    .border(1.dp, if (isMuted) NoirBorder else NoirAmber)
                    .clickable { onQuickToggleMute() }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = if (isMuted) NoirMuted else NoirAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isMuted) "MUTED" else "AUDIO",
                        color = if (isMuted) NoirMuted else NoirAmber,
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            IconButton(
                onClick = onOpenSoundSettings,
                modifier = Modifier
                    .size(32.dp)
                    .background(NoirCard)
                    .border(1.dp, NoirBorder)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Sound settings",
                    tint = NoirIvory,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(color = NoirBrass.copy(alpha = 0.55f), thickness = 1.dp)
    }
}

@Composable
private fun SiteInspectorBar(
    state: GameState,
    site: SiteInstance,
    onClose: () -> Unit,
    onUnlock: () -> Unit,
    onUpgrade: (SiteUpgradeStat, Int) -> Unit,
    onOpenManagers: () -> Unit
) {
    val st = site.siteType
    var buyMultiplier by remember { mutableStateOf(1) } // 1, 5, or 0 (MAX)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NoirPanel)
            .border(1.2.dp, NoirBrass)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${st.sectorCode}  •  ${st.displayName.uppercase()}",
                    color = NoirIvory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                val yieldsText = st.yields.joinToString("  |  ") { (mat, share) ->
                    "${(share * 100).roundToInt()}% ${mat.displayName}"
                }
                Text(
                    text = yieldsText,
                    color = NoirBrass,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (site.unlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1 to "1x", 5 to "5x", 0 to "MAX").forEach { (m, lbl) ->
                        val active = buyMultiplier == m
                        Box(
                            modifier = Modifier
                                .background(if (active) Color(0xFF2D1C0E) else NoirInk)
                                .border(1.dp, if (active) NoirAmber else NoirBorder)
                                .clickable { buyMultiplier = m }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = lbl,
                                color = if (active) NoirAmber else NoirMuted,
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Close, "Close", tint = NoirMuted, modifier = Modifier.size(18.dp))
            }
        }

        if (!site.unlocked) {
            val canUnlock = state.emberMarks >= st.unlockCostEmberMarks
            NoirButton(
                text = "UNLOCK SECTOR  •  ◈ ${formatCompact(st.unlockCostEmberMarks)} EMBER MARKS",
                enabled = canUnlock,
                onClick = onUnlock
            )
        } else {
            val mineRate = ForgeMechanics.siteMineRatePerSec(state, site)
            val tripSec = ForgeMechanics.shuttleOneWaySeconds(state, site) * 2.0
            val cargo = ForgeMechanics.shuttleCargoCapacity(state, site)
            val ships = ForgeMechanics.shuttlesOnCorridor(site)
            val pile = site.totalStockpiled().roundToInt()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${"%.1f".format(mineRate)}/s  •  ${"%.1fs".format(tripSec)}  •  $ships SHIP${if (ships > 1) "S" else ""}  •  HOLD $cargo",
                    color = NoirMuted,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp
                )
                Text(
                    text = "PILE: $pile",
                    color = if (pile > cargo * 2) NoirAmber else NoirSuccess,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Syndicate Manager Assignment Strip
            val assignedMgr = ForgeMechanics.managerForSite(state, st)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (assignedMgr != null) Color(0xFF211A10) else NoirInk)
                    .border(1.dp, if (assignedMgr != null) NoirBrass else NoirBorder)
                    .clickable { onOpenManagers() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (assignedMgr != null) {
                        "★ FOREMAN: ${assignedMgr.name.uppercase()} (${assignedMgr.role.label})"
                    } else {
                        "☆ NO FOREMAN ASSIGNED  •  TAP TO HIRE / ASSIGN"
                    },
                    color = if (assignedMgr != null) NoirBrass else NoirMuted,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "CHANGE",
                    color = NoirAmber,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SiteUpgradeStat.entries.forEach { stat ->
                    val lvl = when (stat) {
                        SiteUpgradeStat.MINE_RATE -> site.mineRateLevel
                        SiteUpgradeStat.SHUTTLE_SPEED -> site.shuttleSpeedLevel
                        SiteUpgradeStat.CARGO -> site.cargoLevel
                    }
                    val (qty, cost) = ForgeMechanics.siteMultiUpgradeCost(site, stat, buyMultiplier, state.emberMarks)
                    val affordable = state.emberMarks >= cost
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (affordable) Color(0xFF241B11) else NoirCard)
                            .border(1.dp, if (affordable) NoirAmber else NoirBorder)
                            .clickable(enabled = affordable) { onUpgrade(stat, buyMultiplier) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stat.label.uppercase(),
                            color = NoirIvory,
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (qty > 1) "LVL $lvl (+$qty)" else "LVL $lvl",
                            color = NoirBrass,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "◈ ${formatCompact(cost)}",
                            color = if (affordable) NoirAmber else NoirSubtle,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoirDrawerOverlay(
    drawer: OverlayDrawer,
    state: GameState,
    onClose: () -> Unit,
    onSellOre: (MaterialType, Float) -> Unit,
    onSellAlloy: (AlloyType, Float) -> Unit,
    onToggleAutoSell: (MaterialType) -> Unit,
    onUnlockSmelter: (Int) -> Unit,
    onPickAlloyForSlot: (Int) -> Unit,
    onCompleteResearch: (ResearchProject) -> Unit,
    onForgeRelic: (RelicDefinition) -> Unit,
    onInspectRelic: (RelicDefinition) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.68f)
            .background(NoirPanel)
            .border(1.2.dp, NoirBrass)
    ) {
        // Art-Deco Drawer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171519))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (drawer) {
                    OverlayDrawer.RESOURCES -> "◆ CARGO MANIFEST & EXCHANGE"
                    OverlayDrawer.SMELTER -> "◆ BLAST SMELTER FURNACES"
                    OverlayDrawer.RESEARCH -> "◆ METROPOLIS RESEARCH TREE"
                    OverlayDrawer.FORGE -> "◆ RELIC FORGE BLUEPRINTS"
                    OverlayDrawer.VAULT -> "◆ METROPOLIS COLLECTIBLE VAULT"
                },
                color = NoirIvory,
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Close, "Close", tint = NoirBrass, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = NoirBrass.copy(alpha = 0.5f), thickness = 1.dp)

        when (drawer) {
            OverlayDrawer.RESOURCES -> ResourcesDrawerContent(
                state = state,
                onSellOre = onSellOre,
                onSellAlloy = onSellAlloy,
                onToggleAutoSell = onToggleAutoSell
            )
            OverlayDrawer.SMELTER -> SmelterDrawerContent(
                state = state,
                onUnlockSmelter = onUnlockSmelter,
                onPickAlloyForSlot = onPickAlloyForSlot
            )
            OverlayDrawer.RESEARCH -> ResearchDrawerContent(
                state = state,
                onCompleteResearch = onCompleteResearch
            )
            OverlayDrawer.FORGE -> ForgeDrawerContent(
                state = state,
                onForgeRelic = onForgeRelic,
                onInspectRelic = onInspectRelic
            )
            OverlayDrawer.VAULT -> VaultDrawerContent(
                state = state,
                onInspectRelic = onInspectRelic
            )
        }
    }
}

@Composable
private fun ResearchDrawerContent(
    state: GameState,
    onCompleteResearch: (ResearchProject) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        items(ResearchCatalog.allProjects, key = { it.id }) { proj ->
            val completed = proj.id in state.completedResearch
            val prereqMet = proj.prereqId == null || proj.prereqId in state.completedResearch
            val canDo = ForgeMechanics.canResearch(state, proj)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (completed) Color(0xFF142016) else NoirCard)
                    .border(
                        1.dp,
                        when {
                            completed -> NoirSuccess
                            canDo -> NoirAmber
                            else -> NoirBorder
                        }
                    )
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = proj.name.uppercase(),
                            color = if (completed) NoirSuccess else NoirIvory,
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = proj.subtitle,
                            color = NoirBrass,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = when {
                            completed -> "RESEARCHED"
                            !prereqMet -> "LOCKED"
                            canDo -> "READY"
                            else -> "PENDING"
                        },
                        color = when {
                            completed -> NoirSuccess
                            canDo -> NoirAmber
                            else -> NoirSubtle
                        },
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                if (!completed) {
                    val costParts = mutableListOf<String>()
                    proj.oreCost.forEach { (m, q) ->
                        val have = state.ores[m] ?: 0L
                        costParts.add("$have/$q ${m.symbol}")
                    }
                    proj.alloyCost.forEach { (a, q) ->
                        val have = state.alloys[a] ?: 0L
                        costParts.add("$have/$q ${a.displayName}")
                    }
                    if (!prereqMet) {
                        val reqName = proj.prereqId?.let { ResearchCatalog.byId(it)?.name } ?: "Prior Project"
                        Text(
                            text = "REQUIRES: $reqName",
                            color = NoirSubtle,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp
                        )
                    } else {
                        Text(
                            text = costParts.joinToString("  •  "),
                            color = if (canDo) NoirSuccess else NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        NoirButton(
                            text = "COMMISSION RESEARCH",
                            enabled = canDo,
                            onClick = { onCompleteResearch(proj) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourcesDrawerContent(
    state: GameState,
    onSellOre: (MaterialType, Float) -> Unit,
    onSellAlloy: (AlloyType, Float) -> Unit,
    onToggleAutoSell: (MaterialType) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "RAW ORES (TOGGLE AUTO-SELL OR SELL MANUALLY)",
                color = NoirBrass,
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        items(MaterialType.entries) { ore ->
            val stock = state.ores[ore] ?: 0L
            val price = ForgeMechanics.oreSellPrice(state, ore)
            val auto = ore in state.autoSellOres
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NoirCard)
                    .border(1.dp, if (auto) NoirAmber else NoirBorder)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${ore.displayName} (${ore.symbol})",
                            color = ore.accentColor,
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "STOCK: ${formatCompact(stock)}   •   ◈ $price EM each",
                            color = NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(if (auto) Color(0xFF2E1B0E) else NoirInk)
                            .border(1.dp, if (auto) NoirAmber else NoirBorder)
                            .clickable { onToggleAutoSell(ore) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (auto) "AUTO-SELL ON" else "AUTO-SELL OFF",
                            color = if (auto) NoirAmber else NoirSubtle,
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoirSmallButton("SELL 50%", stock > 0L, Modifier.weight(1f)) { onSellOre(ore, 0.5f) }
                    NoirSmallButton(
                        if (stock > 0L) "SELL ALL (+◈${formatCompact(stock * price)})" else "NO STOCK",
                        stock > 0L,
                        Modifier.weight(1.4f),
                        highlight = true
                    ) { onSellOre(ore, 1f) }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "REFINED ALLOY BARS",
                color = NoirBrass,
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        items(AlloyType.entries) { alloy ->
            val stock = state.alloys[alloy] ?: 0L
            val price = ForgeMechanics.alloySellPrice(state, alloy)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NoirCard)
                    .border(1.dp, NoirBorder)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alloy.displayName,
                        color = alloy.accentColor,
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "STOCK: $stock  •  ◈ $price EM",
                        color = NoirMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.5.sp
                    )
                }
                NoirSmallButton(
                    text = if (stock > 0L) "SELL ALL" else "EMPTY",
                    enabled = stock > 0L,
                    modifier = Modifier.width(96.dp),
                    highlight = stock > 0L
                ) { onSellAlloy(alloy, 1f) }
            }
        }
    }
}

@Composable
private fun SmelterDrawerContent(
    state: GameState,
    onUnlockSmelter: (Int) -> Unit,
    onPickAlloyForSlot: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.smelters, key = { it.slotIndex }) { slot ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NoirCard)
                    .border(1.dp, if (slot.unlocked && slot.progress > 0f) NoirAmber else NoirBorder)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FURNACE BAY #${slot.slotIndex + 1}",
                        color = NoirBrass,
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    if (slot.unlocked) {
                        val alloy = slot.assignedAlloy
                        Text(
                            text = if (alloy != null) {
                                if (slot.progress > 0f) "SMELTING..." else "WAITING FOR ORE"
                            } else {
                                "IDLE"
                            },
                            color = if (slot.progress > 0f) NoirAmber else NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!slot.unlocked) {
                    val canUnlock = state.emberMarks >= slot.unlockCostEmberMarks
                    NoirButton(
                        text = "UNLOCK FURNACE BAY  •  ◈ ${formatCompact(slot.unlockCostEmberMarks)} EM",
                        enabled = canUnlock,
                        onClick = { onUnlockSmelter(slot.slotIndex) }
                    )
                } else {
                    val alloy = slot.assignedAlloy
                    if (alloy != null) {
                        val dur = ForgeMechanics.smelterDurationSec(state, alloy)
                        val recipeText = alloy.recipe.entries.joinToString(" + ") { (m, q) -> "$q ${m.symbol}" }
                        Text(
                            text = "${alloy.displayName}  (${"%.1fs".format(dur)})",
                            color = alloy.accentColor,
                            fontFamily = FontFamily.Serif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "RECIPE: $recipeText   •   OWNED: ${state.alloys[alloy] ?: 0L}",
                            color = NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp
                        )
                        LinearProgressIndicator(
                            progress = { slot.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = NoirAmber,
                            trackColor = NoirInk
                        )
                    }
                    NoirSmallButton(
                        text = if (alloy == null) "ASSIGN ALLOY RECIPE" else "CHANGE ALLOY RECIPE",
                        enabled = true,
                        modifier = Modifier.fillMaxWidth(),
                        highlight = alloy == null
                    ) { onPickAlloyForSlot(slot.slotIndex) }
                }
            }
        }
    }
}

@Composable
private fun ForgeDrawerContent(
    state: GameState,
    onForgeRelic: (RelicDefinition) -> Unit,
    onInspectRelic: (RelicDefinition) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(RelicCatalog.allRelics, key = { it.id }) { relic ->
            val forged = state.forgedRelics[relic.id]
            val currentMark = forged?.markLevel ?: 0
            val nextMark = currentMark + 1
            val isMaxed = currentMark >= 3
            val recipe = if (isMaxed) emptyMap() else RelicCatalog.recipeForMark(relic, nextMark)
            val canForge = !isMaxed && ForgeMechanics.canAfford(state.alloys, recipe)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NoirCard)
                    .border(1.dp, if (canForge) NoirAmber else NoirBorder)
                    .clickable { onInspectRelic(relic) }
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(NoirInk)
                            .border(1.dp, relic.rarity.color.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        RelicArtwork(
                            relic = relic,
                            unlocked = forged != null,
                            markLevel = currentMark.coerceAtLeast(1),
                            animate = forged != null,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RarityBadge(relic.rarity)
                            if (forged != null) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "MK ${romanMark(forged.markLevel)}",
                                    color = NoirBrass,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Text(
                            text = relic.name,
                            color = NoirIvory,
                            fontFamily = FontFamily.Serif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = relic.bonusDescription,
                            color = NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.5.sp
                        )
                    }
                }

                if (!isMaxed) {
                    val costSummary = recipe.entries.joinToString("  •  ") { (alloy, needed) ->
                        val have = state.alloys[alloy] ?: 0L
                        "$have/$needed ${alloy.displayName}"
                    }
                    Text(
                        text = costSummary,
                        color = if (canForge) NoirSuccess else NoirMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    NoirButton(
                        text = if (currentMark == 0) "FORGE COLLECTIBLE" else "ASCEND TO MARK ${romanMark(nextMark)}",
                        enabled = canForge,
                        onClick = { onForgeRelic(relic) }
                    )
                } else {
                    Text(
                        text = "MAX ASCENSION  •  MARK III MASTERWORK",
                        color = NoirSuccess,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultDrawerContent(
    state: GameState,
    onInspectRelic: (RelicDefinition) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val count = state.forgedRelics.size
        val total = RelicCatalog.allRelics.size
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "COLLECTED: $count / $total RELICS",
                color = NoirBrass,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "${((count.toFloat() / total) * 100f).roundToInt()}%",
                color = NoirAmber,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(RelicCatalog.allRelics, key = { it.id }) { relic ->
                val forged = state.forgedRelics[relic.id]
                val unlocked = forged != null
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NoirCard)
                        .border(1.dp, if (unlocked) relic.rarity.color else NoirBorder)
                        .clickable { onInspectRelic(relic) }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        RarityBadge(relic.rarity)
                        Text(
                            text = if (forged != null) "#${"%03d".format(forged.serialNumber)}" else "LOCKED",
                            color = NoirSubtle,
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp
                        )
                    }
                    RelicArtwork(
                        relic = relic,
                        unlocked = unlocked,
                        markLevel = forged?.markLevel ?: 1,
                        animate = unlocked,
                        modifier = Modifier.size(84.dp)
                    )
                    Text(
                        text = relic.name,
                        color = if (unlocked) NoirIvory else NoirMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun NoirBottomDock(
    activeDrawer: OverlayDrawer?,
    readyResearchCount: Int,
    readyForgeCount: Int,
    vaultCount: Int,
    onToggleDrawer: (OverlayDrawer) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xEE0B0A0D))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = NoirBrass.copy(alpha = 0.55f), thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            OverlayDrawer.entries.forEach { drawer ->
                val selected = activeDrawer == drawer
                val badge = when (drawer) {
                    OverlayDrawer.RESEARCH -> if (readyResearchCount > 0) "$readyResearchCount" else null
                    OverlayDrawer.FORGE -> if (readyForgeCount > 0) "$readyForgeCount" else null
                    OverlayDrawer.VAULT -> "$vaultCount/${RelicCatalog.allRelics.size}"
                    else -> null
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) Color(0xFF281A0D) else NoirCard)
                        .border(1.dp, if (selected) NoirAmber else NoirBorder)
                        .clickable { onToggleDrawer(drawer) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = drawer.icon,
                            contentDescription = drawer.label,
                            tint = if (selected) NoirAmber else NoirIvory,
                            modifier = Modifier.size(17.dp)
                        )
                        if (badge != null) {
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = badge,
                                color = if (drawer == OverlayDrawer.FORGE || drawer == OverlayDrawer.RESEARCH) NoirAmber else NoirBrass,
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = drawer.label.uppercase(),
                        color = if (selected) NoirAmber else NoirMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagerRosterDialog(
    state: GameState,
    siteType: ExtractionSiteType,
    onHire: (SyndicateManager) -> Unit,
    onAssign: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val currentId = state.siteManagers[siteType]
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoirPanel)
                .border(1.5.dp, NoirBrass)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "◆ SYNDICATE FOREMEN (${siteType.sectorCode})",
                color = NoirIvory,
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            ManagerCatalog.allManagers.forEach { mgr ->
                val hired = mgr.id in state.hiredManagers
                val assignedHere = currentId == mgr.id
                val assignedElsewhere = state.siteManagers.entries.find { it.value == mgr.id && it.key != siteType }?.key
                val canHire = !hired && state.emberMarks >= mgr.hireCostEmberMarks

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (assignedHere) Color(0xFF281D10) else NoirCard)
                        .border(1.dp, if (assignedHere) NoirAmber else NoirBorder)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${mgr.name}  •  ${mgr.role.label}",
                            color = if (hired) NoirIvory else NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (assignedElsewhere != null) {
                                "${mgr.title} (On ${assignedElsewhere.sectorCode})"
                            } else {
                                mgr.title
                            },
                            color = NoirBrass,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (!hired) {
                        NoirSmallButton(
                            text = "HIRE ◈${formatCompact(mgr.hireCostEmberMarks)}",
                            enabled = canHire,
                            modifier = Modifier.width(96.dp),
                            highlight = canHire
                        ) { onHire(mgr) }
                    } else if (assignedHere) {
                        NoirSmallButton("UNASSIGN", true, Modifier.width(88.dp)) { onAssign(null) }
                    } else {
                        NoirSmallButton("ASSIGN", true, Modifier.width(88.dp), highlight = true) { onAssign(mgr.id) }
                    }
                }
            }
            NoirSmallButton("CLOSE", true, Modifier.fillMaxWidth()) { onDismiss() }
        }
    }
}

@Composable
private fun CitadelCommandDialog(
    state: GameState,
    onAscend: () -> Unit,
    onDismiss: () -> Unit
) {
    val empireVal = ForgeMechanics.empireValue(state)
    val pendingShards = ForgeMechanics.pendingSovereignShards(state)
    val currentBoostPct = state.sovereignShards * 25L

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoirPanel)
                .border(1.5.dp, NoirAmber)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "◆ METROPOLIS FOUNDRY CITADEL ◆",
                color = NoirAmber,
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "Sovereign Shards: ✦ ${state.sovereignShards}  (+$currentBoostPct% Global Boost)",
                color = NoirIvory,
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Empire Value: ◈ ${formatCompact(empireVal)}   •   Ascensions: ${state.ascensionCount}",
                color = NoirMuted,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp
            )
            Text(
                text = "Vault Relics: ${state.forgedRelics.size}/${RelicCatalog.allRelics.size}   •   Hired Foremen: ${state.hiredManagers.size}/${ManagerCatalog.allManagers.size}",
                color = NoirBrass,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NoirCard)
                    .border(1.dp, if (pendingShards > 0L) NoirAmber else NoirBorder)
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (pendingShards > 0L) {
                            "ASCENSION READY: +✦ $pendingShards SOVEREIGN SHARDS"
                        } else {
                            "REACH ◈ 25.0K EMPIRE VALUE TO ASCEND"
                        },
                        color = if (pendingShards > 0L) NoirAmber else NoirMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Resets sectors, ores & research in exchange for permanent +25% Mine, Smelt & Value per Shard. Keeps all Forged Collectibles & Hired Foremen forever!",
                        color = NoirMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoirSmallButton("CLOSE", true, Modifier.weight(1f)) { onDismiss() }
                NoirSmallButton(
                    text = if (pendingShards > 0L) "ASCEND (+✦$pendingShards)" else "LOCKED",
                    enabled = pendingShards > 0L,
                    modifier = Modifier.weight(1.3f),
                    highlight = true
                ) { onAscend() }
            }
        }
    }
}

@Composable
private fun AlloyPickerDialog(
    state: GameState,
    onSelect: (AlloyType?) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoirPanel)
                .border(1.4.dp, NoirBrass)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "SELECT ALLOY TO SMELT",
                color = NoirIvory,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            AlloyType.entries.forEach { alloy ->
                val recipeStr = alloy.recipe.entries.joinToString(" + ") { (m, q) -> "$q ${m.symbol}" }
                val canStart = ForgeMechanics.canAfford(state.ores, alloy.recipe)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NoirCard)
                        .border(1.dp, if (canStart) NoirAmber else NoirBorder)
                        .clickable { onSelect(alloy) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = alloy.displayName,
                            color = alloy.accentColor,
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "$recipeStr  •  ${"%.0fs".format(alloy.smeltSeconds)}",
                            color = NoirMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = "◈ ${alloy.emberValue}",
                        color = NoirBrass,
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            NoirSmallButton("STOP FURNACE (IDLE)", true, Modifier.fillMaxWidth()) { onSelect(null) }
        }
    }
}

@Composable
private fun SoundSettingsDialog(
    settings: SoundSettings,
    onToggleMute: () -> Unit,
    onUpdateSettings: (SoundSettings) -> Unit,
    onTestChime: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoirPanel)
                .border(1.5.dp, NoirBrass)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "SOUND SETTINGS",
                color = NoirBrass,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.4.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (settings.isMuted) NoirCard else Color(0xFF281A0D))
                    .border(1.dp, if (settings.isMuted) NoirBorder else NoirAmber)
                    .clickable { onToggleMute() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (settings.isMuted) "AUDIO MUTED" else "AUDIO ACTIVE",
                    color = NoirIvory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Switch(
                    checked = !settings.isMuted,
                    onCheckedChange = { onToggleMute() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NoirInk,
                        checkedTrackColor = NoirAmber
                    )
                )
            }

            VolumeSlider("Master Volume", settings.masterVolume, !settings.isMuted) {
                onUpdateSettings(settings.copy(masterVolume = it))
            }
            VolumeSlider("Foundry & Forge SFX", settings.sfxVolume, !settings.isMuted) {
                onUpdateSettings(settings.copy(sfxVolume = it))
            }
            VolumeSlider("Subterranean Hum", settings.ambientVolume, !settings.isMuted) {
                onUpdateSettings(settings.copy(ambientVolume = it))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoirSmallButton("TEST CHIME", !settings.isMuted, Modifier.weight(1f)) { onTestChime() }
                NoirSmallButton("DONE", true, Modifier.weight(1f), highlight = true) { onDismiss() }
            }
        }
    }
}

@Composable
private fun VolumeSlider(label: String, value: Float, enabled: Boolean, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = if (enabled) NoirIvory else NoirSubtle, fontFamily = FontFamily.Serif, fontSize = 11.sp)
            Text("${(value * 100).roundToInt()}%", color = if (enabled) NoirBrass else NoirSubtle, fontFamily = FontFamily.Serif, fontSize = 11.sp)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            colors = SliderDefaults.colors(thumbColor = NoirAmber, activeTrackColor = NoirBrass, inactiveTrackColor = NoirInk)
        )
    }
}

@Composable
private fun RelicInspectDialog(
    relic: RelicDefinition,
    forged: ForgedRelic?,
    alloys: Map<AlloyType, Long>,
    onForgeOrAscend: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentMark = forged?.markLevel ?: 0
    val nextMark = currentMark + 1
    val isMax = currentMark >= 3
    val recipe = if (isMax) emptyMap() else RelicCatalog.recipeForMark(relic, nextMark)
    val canAfford = !isMax && ForgeMechanics.canAfford(alloys, recipe)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoirPanel)
                .border(1.5.dp, relic.rarity.color)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RarityBadge(relic.rarity)
                Text(
                    text = if (forged != null) "SERIAL #${"%03d".format(forged.serialNumber)} • MK ${romanMark(forged.markLevel)}" else "UNFORGED",
                    color = NoirMuted,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            RelicArtwork(relic, forged != null, currentMark.coerceAtLeast(1), true, Modifier.size(150.dp))
            Text(relic.name, color = NoirIvory, fontFamily = FontFamily.Serif, fontSize = 19.sp, fontWeight = FontWeight.Black)
            Text(relic.title, color = NoirBrass, fontFamily = FontFamily.Serif, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(relic.lore, color = NoirMuted, fontFamily = FontFamily.Serif, fontSize = 11.5.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(relic.bonusDescription, color = NoirSuccess, fontFamily = FontFamily.Serif, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoirSmallButton("CLOSE", true, Modifier.weight(1f)) { onDismiss() }
                if (!isMax) {
                    NoirSmallButton(
                        if (currentMark == 0) "FORGE RELIC" else "ASCEND MK ${romanMark(nextMark)}",
                        canAfford,
                        Modifier.weight(1.3f),
                        highlight = true
                    ) {
                        onForgeOrAscend()
                        onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
private fun RelicForgedRevealDialog(
    relic: RelicDefinition,
    forged: ForgedRelic,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoirPanel)
                .border(2.dp, relic.rarity.color)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (forged.markLevel == 1) "NEW COLLECTIBLE FORGED" else "ASCENDED TO MARK ${romanMark(forged.markLevel)}",
                color = NoirAmber,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.4.sp
            )
            Spacer(Modifier.height(8.dp))
            RelicArtwork(relic, true, forged.markLevel, true, Modifier.size(160.dp))
            RarityBadge(relic.rarity)
            Spacer(Modifier.height(6.dp))
            Text(relic.name, color = NoirIvory, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Vault Serial #${"%03d".format(forged.serialNumber)} • ${relic.bonusDescription}",
                color = NoirMuted,
                fontFamily = FontFamily.Serif,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            NoirButton("CLAIM INTO VAULT", true, onDismiss)
        }
    }
}

@Composable
private fun NoirButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(NoirBrass, NoirAmber, NoirBrass))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF1E1C1F), Color(0xFF17161A)))
                }
            )
            .border(
                1.2.dp,
                if (enabled) NoirIvory.copy(alpha = 0.75f) else NoirBorder
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) NoirInk else NoirSubtle,
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun NoirSmallButton(
    text: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(
                if (enabled && highlight) {
                    Brush.horizontalGradient(listOf(NoirBrass, NoirAmber))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF211E1D), Color(0xFF131216)))
                }
            )
            .border(1.dp, if (enabled) (if (highlight) NoirIvory.copy(alpha = 0.7f) else NoirBrass) else NoirBorder)
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 8.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) (if (highlight) NoirInk else NoirIvory) else NoirSubtle,
            fontFamily = FontFamily.Serif,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RarityBadge(rarity: RelicRarity) {
    Box(
        modifier = Modifier
            .background(rarity.containerColor)
            .border(1.dp, rarity.color)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = rarity.label,
            color = rarity.color,
            fontFamily = FontFamily.Serif,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}

private fun romanMark(mark: Int): String = when (mark) {
    1 -> "I"
    2 -> "II"
    else -> "III"
}

private fun formatCompact(n: Long): String = when {
    n >= 1_000_000L -> "%.1fM".format(n / 1_000_000.0)
    n >= 10_000L -> "%.1fK".format(n / 1_000.0)
    else -> n.toString()
}
