package cc.xconflictionx.obsidianforge.data

import android.content.Context
import cc.xconflictionx.obsidianforge.model.AlloyType
import cc.xconflictionx.obsidianforge.model.ExtractionSiteType
import cc.xconflictionx.obsidianforge.model.ForgedRelic
import cc.xconflictionx.obsidianforge.model.GameState
import cc.xconflictionx.obsidianforge.model.MaterialType
import cc.xconflictionx.obsidianforge.model.SiteInstance
import cc.xconflictionx.obsidianforge.model.SmelterSlot
import cc.xconflictionx.obsidianforge.model.SoundSettings
import org.json.JSONArray
import org.json.JSONObject

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class LoadedSave(
        val state: GameState,
        val lastSavedEpochMs: Long
    )

    fun save(state: GameState) {
        val root = JSONObject()
        root.put("version", 4)
        root.put("savedAt", System.currentTimeMillis())
        root.put("emberMarks", state.emberMarks)
        root.put("sovereignShards", state.sovereignShards)
        root.put("ascensionCount", state.ascensionCount)
        root.put("nextSerialNumber", state.nextSerialNumber)
        root.put("totalEmberMarksEarned", state.totalEmberMarksEarned)

        val oresObj = JSONObject()
        state.ores.forEach { (m, q) -> if (q > 0L) oresObj.put(m.name, q) }
        root.put("ores", oresObj)

        val alloysObj = JSONObject()
        state.alloys.forEach { (a, q) -> if (q > 0L) alloysObj.put(a.name, q) }
        root.put("alloys", alloysObj)

        val autoSellArr = JSONArray()
        state.autoSellOres.forEach { autoSellArr.put(it.name) }
        root.put("autoSellOres", autoSellArr)

        val sitesObj = JSONObject()
        state.sites.forEach { (st, inst) ->
            val so = JSONObject()
            so.put("unlocked", inst.unlocked)
            so.put("mineRateLevel", inst.mineRateLevel)
            so.put("shuttleSpeedLevel", inst.shuttleSpeedLevel)
            so.put("cargoLevel", inst.cargoLevel)
            sitesObj.put(st.name, so)
        }
        root.put("sites", sitesObj)

        val smeltersArr = JSONArray()
        state.smelters.forEach { slot ->
            val sm = JSONObject()
            sm.put("slotIndex", slot.slotIndex)
            sm.put("unlocked", slot.unlocked)
            sm.put("assignedAlloy", slot.assignedAlloy?.name ?: "")
            sm.put("progress", slot.progress.toDouble())
            smeltersArr.put(sm)
        }
        root.put("smelters", smeltersArr)

        val researchArr = JSONArray()
        state.completedResearch.forEach { researchArr.put(it) }
        root.put("completedResearch", researchArr)

        val hiredArr = JSONArray()
        state.hiredManagers.forEach { hiredArr.put(it) }
        root.put("hiredManagers", hiredArr)

        val assignedObj = JSONObject()
        state.siteManagers.forEach { (st, mId) -> assignedObj.put(st.name, mId) }
        root.put("siteManagers", assignedObj)

        val relicsArr = JSONArray()
        state.forgedRelics.values.forEach { r ->
            val ro = JSONObject()
            ro.put("relicId", r.relicId)
            ro.put("markLevel", r.markLevel)
            ro.put("serialNumber", r.serialNumber)
            ro.put("forgedAtEpochMs", r.forgedAtEpochMs)
            relicsArr.put(ro)
        }
        root.put("forgedRelics", relicsArr)

        val soundObj = JSONObject()
        soundObj.put("isMuted", state.soundSettings.isMuted)
        soundObj.put("masterVolume", state.soundSettings.masterVolume.toDouble())
        soundObj.put("sfxVolume", state.soundSettings.sfxVolume.toDouble())
        soundObj.put("ambientVolume", state.soundSettings.ambientVolume.toDouble())
        soundObj.put("hapticsEnabled", state.soundSettings.hapticsEnabled)
        root.put("soundSettings", soundObj)

        prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
    }

    fun load(): LoadedSave {
        val raw = prefs.getString(KEY_STATE_JSON, null)
            ?: return LoadedSave(GameState(), System.currentTimeMillis())

        return try {
            val root = JSONObject(raw)
            val savedAt = root.optLong("savedAt", System.currentTimeMillis())

            val ores = mutableMapOf<MaterialType, Long>()
            root.optJSONObject("ores")?.let { obj ->
                MaterialType.entries.forEach { m ->
                    val v = obj.optLong(m.name, 0L)
                    if (v > 0L) ores[m] = v
                }
            }

            val alloys = mutableMapOf<AlloyType, Long>()
            root.optJSONObject("alloys")?.let { obj ->
                AlloyType.entries.forEach { a ->
                    val v = obj.optLong(a.name, 0L)
                    if (v > 0L) alloys[a] = v
                }
            }

            val autoSell = mutableSetOf<MaterialType>()
            root.optJSONArray("autoSellOres")?.let { arr ->
                for (i in 0 until arr.length()) {
                    runCatching { MaterialType.valueOf(arr.getString(i)) }.getOrNull()?.let { autoSell.add(it) }
                }
            }

            val sites = GameState.defaultSites().toMutableMap()
            root.optJSONObject("sites")?.let { obj ->
                ExtractionSiteType.entries.forEach { st ->
                    obj.optJSONObject(st.name)?.let { so ->
                        sites[st] = SiteInstance(
                            siteType = st,
                            unlocked = so.optBoolean("unlocked", st == ExtractionSiteType.SHAFT_ALPHA),
                            mineRateLevel = so.optInt("mineRateLevel", 1).coerceAtLeast(1),
                            shuttleSpeedLevel = so.optInt("shuttleSpeedLevel", 1).coerceAtLeast(1),
                            cargoLevel = so.optInt("cargoLevel", 1).coerceAtLeast(1)
                        )
                    }
                }
            }

            val defaultSmelters = GameState.defaultSmelters()
            val smelters = defaultSmelters.toMutableList()
            root.optJSONArray("smelters")?.let { arr ->
                for (i in 0 until minOf(arr.length(), smelters.size)) {
                    val sm = arr.optJSONObject(i) ?: continue
                    val alloyName = sm.optString("assignedAlloy", "")
                    val alloy = runCatching { AlloyType.valueOf(alloyName) }.getOrNull()
                    smelters[i] = smelters[i].copy(
                        unlocked = sm.optBoolean("unlocked", i == 0),
                        assignedAlloy = alloy,
                        progress = sm.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f)
                    )
                }
            }

            val completedResearch = mutableSetOf<String>()
            root.optJSONArray("completedResearch")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "")
                    if (id.isNotBlank()) completedResearch.add(id)
                }
            }

            val hiredManagers = mutableSetOf<String>()
            root.optJSONArray("hiredManagers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "")
                    if (id.isNotBlank()) hiredManagers.add(id)
                }
            }

            val siteManagers = mutableMapOf<ExtractionSiteType, String>()
            root.optJSONObject("siteManagers")?.let { obj ->
                ExtractionSiteType.entries.forEach { st ->
                    val mId = obj.optString(st.name, "")
                    if (mId.isNotBlank()) siteManagers[st] = mId
                }
            }

            val forgedRelics = mutableMapOf<String, ForgedRelic>()
            root.optJSONArray("forgedRelics")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val ro = arr.optJSONObject(i) ?: continue
                    val id = ro.optString("relicId", "")
                    if (id.isNotBlank()) {
                        forgedRelics[id] = ForgedRelic(
                            relicId = id,
                            markLevel = ro.optInt("markLevel", 1).coerceIn(1, 3),
                            serialNumber = ro.optInt("serialNumber", 1),
                            forgedAtEpochMs = ro.optLong("forgedAtEpochMs", 0L)
                        )
                    }
                }
            }

            val soundSettings = root.optJSONObject("soundSettings")?.let { so ->
                SoundSettings(
                    isMuted = so.optBoolean("isMuted", true),
                    masterVolume = so.optDouble("masterVolume", 0.80).toFloat().coerceIn(0f, 1f),
                    sfxVolume = so.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                    ambientVolume = so.optDouble("ambientVolume", 0.30).toFloat().coerceIn(0f, 1f),
                    hapticsEnabled = so.optBoolean("hapticsEnabled", true)
                )
            } ?: SoundSettings(isMuted = true)

            LoadedSave(
                state = GameState(
                    emberMarks = root.optLong("emberMarks", 60L).coerceAtLeast(0L),
                    sovereignShards = root.optLong("sovereignShards", 0L).coerceAtLeast(0L),
                    ascensionCount = root.optInt("ascensionCount", 0).coerceAtLeast(0),
                    ores = ores,
                    alloys = alloys,
                    autoSellOres = autoSell,
                    sites = sites,
                    smelters = smelters,
                    completedResearch = completedResearch,
                    hiredManagers = hiredManagers,
                    siteManagers = siteManagers,
                    forgedRelics = forgedRelics,
                    nextSerialNumber = root.optInt("nextSerialNumber", forgedRelics.size + 1),
                    totalEmberMarksEarned = root.optLong("totalEmberMarksEarned", 0L),
                    soundSettings = soundSettings
                ),
                lastSavedEpochMs = savedAt
            )
        } catch (_: Throwable) {
            LoadedSave(GameState(), System.currentTimeMillis())
        }
    }

    companion object {
        private const val PREFS_NAME = "obsidian_forge_empire_v3"
        private const val KEY_STATE_JSON = "game_state_json"
    }
}
