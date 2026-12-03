# Obsidian Forge

**Obsidian Forge is a dark-noir industrial idle mining, smelting, and relic-forging game for Android built natively with Kotlin and Jetpack Compose.**

Command a subterranean foundry network from the Central Citadel: unlock extraction sectors on a pannable noir empire map, dispatch autonomous ore shuttles at 30 Hz, smelt rare alloys in blast furnaces, hire Syndicate managers, research industrial upgrades, and forge 12 collectible relics on the road to Empire Ascension.

---

## Why Obsidian Forge?

- **Most mobile idle games drown players in ads, timers, and paywalls** — forcing constant internet connections and microtransactions just to progress.
- **Flat spreadsheet menus lack atmosphere** — many incremental games reduce mining empires to static lists of buttons.
- **Obsidian Forge puts a living noir foundry in your pocket** — featuring an interactive 30 Hz shuttle-logistics map, synthesized PCM audio, deep alloy and relic progression, and 100% offline play with zero ads.

---

## Key Features

- **Interactive Noir Empire Map** — Pan and zoom across the Foundry Citadel and 7 unlockable extraction sectors (`Basalt Shaft I` through `Singularity Well`) with animated 30 Hz shuttle corridors, delivery popups, and tappable passing asteroid/meteor events.
- **Extraction, Logistics & Market Economy** — Independently upgrade **Mine Rate**, **Shuttle Speed**, and **Cargo Hold** per sector while managing 7 raw ores and 6 refined alloys with manual fraction selling or per-ore **Auto-Sell**.
- **Smelter Furnaces & Industrial Research** — Run up to 3 blast furnace slots refining ores into high-value alloys (`Obsidian Ingot` through `Void Alloy`) and unlock 8 empire-wide industrial tech upgrades.
- **Syndicate Managers & 12 Collectible Relics** — Recruit 5 specialist managers for sector and smelting boosts, and forge/ascend 12 custom-illustrated vector relics (`Uncommon` to `Mythic`) with stackable Mark I–III bonuses.
- **Empire Ascension (Prestige) & Offline Progress** — Ascend at 25,000+ Empire Value to earn permanent **Sovereign Shards** (+25% global multiplier each) while keeping forged relics and managers, backed by 8-second auto-saves and up to 4 hours of offline shuttle calculation.
- **Pure Kotlin Synthesized PCM Audio** — Real-time `AudioTrack` sound effects and ambient industrial drone (muted by default) with independent Master, SFX, Ambient, and Haptics controls.

---

## How It Works

1. **Extract & Dispatch Shuttles** — Unlock mining sectors around the Central Citadel and upgrade mine rates, shuttle speeds, and cargo holds to keep ore flowing.
2. **Smelt & Trade** — Feed raw ores into blast furnaces to forge refined alloys or toggle Auto-Sell for steady passive Ember Marks.
3. **Recruit, Research & Forge Relics** — Assign Syndicate managers, complete industrial research projects, and craft 12 unique relics in the Relic Vault for permanent multipliers.
4. **Ascend Your Empire** — Trigger Empire Ascension to claim Sovereign Shards and accelerate every future run while retaining your relics and Syndicate roster.

---

## Privacy & Security

- **100% Offline Gameplay** — Runs completely on-device with zero internet permissions required and no cloud accounts.
- **Zero Ads & Zero Telemetry** — No ad SDKs, no analytics trackers, and no microtransactions.
- **Local JSON Auto-Save** — Game state persists cleanly in local Android `SharedPreferences` every 8 seconds and on app pause.
- **Respectful Audio Defaults** — Synthesized audio starts muted by default so the app never interrupts your music or podcasts.

---

## How It Compares

| Capability | Typical Mobile Idle Games | Obsidian Forge |
|---|---|---|
| **Monetization & Ads** | Ad-gated boosts, loot boxes, energy timers | 100% free, zero ads, zero microtransactions |
| **Visuals & Simulation** | Static menu lists | Interactive pannable/zoomable 30 Hz Jetpack Compose map |
| **Offline & Privacy** | Always-online servers & tracking SDKs | 100% offline local JSON saves with zero telemetry |
| **Audio Engine** | Bloated media bundles or unmuted autoplay | Pure Kotlin synthesized PCM audio, muted by default |

---

## Tech Stack

| Component | Details |
| --- | --- |
| **Language** | Kotlin `2.2.10` (Java 11 target) |
| **UI** | Jetpack Compose (BOM `2025.09.01`), Material 3, custom Canvas graphics |
| **Architecture** | MVVM (`AndroidViewModel` + `StateFlow`), immutable `GameState` |
| **Persistence** | Local `SharedPreferences` JSON serialization (100% offline, no telemetry) |
| **Android SDK** | `minSdk 26` (Android 8.0), `compileSdk 37`, `targetSdk 37` |
| **Build System** | Gradle (Kotlin DSL) + Android Gradle Plugin `9.4.1` |

## Project Structure

```text
ObsidianForge/
├── .build.ps1                                 # PowerShell build, test, and ADB install script
├── build.gradle.kts                           # Root Gradle configuration
├── gradle/libs.versions.toml                  # Dependency & plugin version catalog
└── app/
    ├── build.gradle.kts                       # App module config & dependencies
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/cc/xconflictionx/obsidianforge/
        │   │   ├── MainActivity.kt            # Entry point & lifecycle hooks
        │   │   ├── audio/SoundEngine.kt       # Pure Kotlin PCM SFX & ambient synth
        │   │   ├── data/GameStorage.kt        # JSON save/load via SharedPreferences
        │   │   ├── model/GameModels.kt        # Ores, alloys, sites, tech, managers, relics, state
        │   │   ├── viewmodel/ForgeViewModel.kt# 30Hz game loop, ForgeMechanics, actions
        │   │   └── ui/
        │   │       ├── components/
        │   │       │   ├── NoirEmpireCanvas.kt# Interactive empire map & shuttle renderer
        │   │       │   └── RelicArtwork.kt    # Custom vector artwork for all 12 relics
        │   │       ├── screens/ObsidianForgeApp.kt # HUD, drawers, modals, settings UI
        │   │       └── theme/Theme.kt         # Dark noir color scheme & typography
        │   └── res/                           # App icons, sector backgrounds, XML themes
        └── test/java/cc/xconflictionx/obsidianforge/
            └── ForgeMechanicsTest.kt          # Unit tests for economy, scaling, and catalogs
```

## Prerequisites

- **JDK 11+** (or Android Studio's bundled JBR)
- **Android SDK** with Platform 37 installed (`local.properties` pointing to `sdk.dir`)
- **ADB** (optional, for installing directly to a connected Android device)

## Building & Running

### PowerShell Build Script (Windows)

The included `.build.ps1` script runs unit tests, builds the APK (defaulting to `Release`), verifies the output artifact, and optionally installs and launches it via ADB:

```powershell
# Run unit tests, build Release APK, and install/launch on a connected ADB device
.\.build.ps1

# Build Release APK without installing to a device
.\.build.ps1 -NoInstall

# Build Debug APK and skip unit tests
.\.build.ps1 -Configuration Debug -SkipTests -NoInstall
```

### Gradle CLI

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Assemble Release APK
./gradlew :app:assembleRelease

# Assemble Debug APK
./gradlew :app:assembleDebug
```

Built APKs are output to `app/build/outputs/apk/release/` or `app/build/outputs/apk/debug/`.

## Testing

Unit tests live in `app/src/test/java/cc/xconflictionx/obsidianforge/ForgeMechanicsTest.kt` and cover:

- Default muted audio state
- Initial sector and smelter unlock state
- Shuttle logistics and relic multiplier scaling
- Smelter duration, upgrade cost scaling, and ore pricing
- Relic catalog completeness (12 unique relics and shapes)

Run the test suite with:

```bash
./gradlew :app:testDebugUnitTest
```
