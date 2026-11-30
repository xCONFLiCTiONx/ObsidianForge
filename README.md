# Obsidian Forge

**Obsidian Forge** is a dark-noir industrial idle mining, smelting, and relic-forging game for Android, built with **Kotlin** and **Jetpack Compose**.

Command a subterranean foundry network from the Central Citadel: unlock extraction sectors, dispatch autonomous ore shuttles, refine alloys in blast furnaces, hire Syndicate managers, research industrial upgrades, and forge 12 collectible relics on the path to Empire Ascension.

---

## Features

- **Interactive Noir Empire Map**
  - Pannable and zoomable canvas centered on the Foundry Citadel with 7 unlockable extraction sectors (`Basalt Shaft I` through `Singularity Well`).
  - Real-time 30 Hz shuttle logistics simulation with animated flight corridors, floating delivery popups, and up to 3 active shuttles per corridor as shuttle speed scales.
  - Periodic **passing asteroid / meteor events** (including rare golden variants) that can be tapped on the map for bonus ore and Ember Marks.
- **Extraction & Logistics Upgrades**
  - Independently upgrade **Mine Rate**, **Shuttle Speed**, and **Cargo Hold** for every unlocked sector with single or bulk purchases.
- **Cargo & Market**
  - Manage 7 raw ores (`Obsidian Ore`, `Ferrite Ore`, `Ember Quartz`, `Pyrite Ore`, `Aether Shard`, `Void Titanium`, `Quantum Dust`) and 6 refined alloys.
  - Sell manually in fractions or enable per-ore **Auto-Sell** on delivery for passive **Ember Marks**.
- **Smelter Furnaces**
  - 3 smelter slots (1 unlocked at start, 2 unlockable) that continuously refine raw ores into `Obsidian Ingot`, `Ferrite Steel`, `Ember Bronze`, `Pyrite Gold`, `Aether Glass`, and `Void Alloy`.
- **Research Tree (Tech)**
  - 8 progressive industrial research projects providing empire-wide multipliers to mine rate, shuttle flight speed, cargo capacity, furnace speed, and market value.
- **Syndicate Managers**
  - Hire 5 specialists (`Vance Mercer`, `Clara Sterling`, `Orson Kade`, `Elena Voss`, and `The Foundry Baron`) and assign them to sectors for targeted stat boosts and global smelting bonuses.
- **Relic Forge & Vault**
  - Forge and ascend **12 unique relics** (from *Ember Compass* to *The Obsidian Heart*) across 4 rarities (`Uncommon`, `Rare`, `Epic`, `Mythic`), each with custom vector artwork, serial numbers, and stackable Mark I–III passive bonuses.
- **Empire Ascension (Prestige)**
  - Once your Empire Value reaches 25,000+, ascend to earn **Sovereign Shards** (+25% global multiplier per shard) while keeping your forged relics and hired managers.
- **Offline Progress & Auto-Save**
  - Automatically saves state locally as JSON every 8 seconds and on app pause, with offline shuttle delivery calculation for up to 4 hours at 50% efficiency.
- **Synthesized PCM Audio**
  - Pure Kotlin real-time `AudioTrack` synthesizer for SFX and ambient drone (starts **muted by default**) with independent Master, SFX, Ambient, and Haptics settings.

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

---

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

---

## Prerequisites

- **JDK 11+** (or Android Studio's bundled JBR)
- **Android SDK** with Platform 37 installed (`local.properties` pointing to `sdk.dir`)
- **ADB** (optional, for installing directly to a connected Android device)

---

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

---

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
