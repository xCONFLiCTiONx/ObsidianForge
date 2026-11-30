package cc.xconflictionx.obsidianforge

import cc.xconflictionx.obsidianforge.model.AlloyType
import cc.xconflictionx.obsidianforge.model.ExtractionSiteType
import cc.xconflictionx.obsidianforge.model.ForgedRelic
import cc.xconflictionx.obsidianforge.model.GameState
import cc.xconflictionx.obsidianforge.model.MaterialType
import cc.xconflictionx.obsidianforge.model.RelicCatalog
import cc.xconflictionx.obsidianforge.model.SoundSettings
import cc.xconflictionx.obsidianforge.viewmodel.ForgeMechanics
import cc.xconflictionx.obsidianforge.viewmodel.SiteUpgradeStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForgeMechanicsTest {

    @Test
    fun soundSettingsStartsMutedByDefault() {
        assertTrue("App must start muted by default", SoundSettings().isMuted)
        assertTrue("Initial GameState sound must be muted", GameState().soundSettings.isMuted)
    }

    @Test
    fun firstSectorStartsUnlockedAndOthersLocked() {
        val state = GameState()
        assertTrue(state.sites[ExtractionSiteType.SHAFT_ALPHA]!!.unlocked)
        assertFalse(state.sites[ExtractionSiteType.FERRITE_QUARRY]!!.unlocked)
        assertTrue(state.smelters.first().unlocked)
        assertFalse(state.smelters[1].unlocked)
    }

    @Test
    fun shuttleLogisticsScaleWithLevelsAndRelics() {
        val baseState = GameState()
        val baseSite = baseState.sites[ExtractionSiteType.SHAFT_ALPHA]!!
        val baseMine = ForgeMechanics.siteMineRatePerSec(baseState, baseSite)
        val baseTrip = ForgeMechanics.shuttleOneWaySeconds(baseState, baseSite)
        val baseCargo = ForgeMechanics.shuttleCargoCapacity(baseState, baseSite)

        val upgradedSite = baseSite.copy(mineRateLevel = 5, shuttleSpeedLevel = 5, cargoLevel = 5)
        val upgradedState = baseState.copy(
            forgedRelics = mapOf(
                "ember_compass" to ForgedRelic("ember_compass", markLevel = 2),
                "pyrite_chronometer" to ForgedRelic("pyrite_chronometer", markLevel = 2),
                "obsidian_gauntlet" to ForgedRelic("obsidian_gauntlet", markLevel = 2)
            )
        )
        assertTrue(ForgeMechanics.siteMineRatePerSec(upgradedState, upgradedSite) > baseMine * 3.0)
        assertTrue(ForgeMechanics.shuttleOneWaySeconds(upgradedState, upgradedSite) < baseTrip * 0.5)
        assertTrue(ForgeMechanics.shuttleCargoCapacity(upgradedState, upgradedSite) > baseCargo * 3L)
    }

    @Test
    fun smelterAndUpgradeCostsScaleCleanly() {
        val state = GameState()
        val site = state.sites[ExtractionSiteType.SHAFT_ALPHA]!!
        val c1 = ForgeMechanics.siteUpgradeCost(site, SiteUpgradeStat.MINE_RATE)
        val c5 = ForgeMechanics.siteUpgradeCost(site.copy(mineRateLevel = 5), SiteUpgradeStat.MINE_RATE)
        assertTrue(c5 > c1 * 2L)
        assertTrue(ForgeMechanics.smelterDurationSec(state, AlloyType.OBSIDIAN_INGOT) > 1f)
        assertTrue(ForgeMechanics.oreSellPrice(state, MaterialType.OBSIDIAN_ORE) >= 3L)
    }

    @Test
    fun relicCatalogHasTwelveUniqueCollectibles() {
        val relics = RelicCatalog.allRelics
        assertEquals(12, relics.size)
        assertEquals(12, relics.map { it.id }.toSet().size)
        assertEquals(12, relics.map { it.shape }.toSet().size)
    }
}
