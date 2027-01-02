param(
    [switch]$Debug,
    [switch]$SkipTests,
    [switch]$NoInstall,
    [switch]$Install,
    [switch]$Launch,
    [switch]$Run,
    [string]$Device = "",
    [switch]$Help
)

if ($Help) {
    Write-Host @'
Usage: .\.build.ps1 [options]
  Build/deploy script for ObsidianForge

  -Debug                           Build Debug instead of Release
  -SkipTests                       Skip unit tests
  -NoInstall                       Build only; skip install
  -Install                         Install after building
  -Launch                          Launch after install
  -Run                             Install/launch after build
  -Device <string>                 Target ADB device serial
  -Help                            Show this help
'@
    return
}

Clear-Host
$ErrorActionPreference = "Stop"
$Configuration = if ($Debug) { "Debug" } else { "Release" }
Push-Location $PSScriptRoot
try {
    Write-Host "=== Building Obsidian Forge ($Configuration) ===" -ForegroundColor Cyan

    if (-not $SkipTests) {
        Write-Host "Running unit tests (testDebugUnitTest)..." -ForegroundColor Yellow
        & .\gradlew.bat :app:testDebugUnitTest --no-watch-fs
        if ($LASTEXITCODE -ne 0) {
            throw "Unit tests failed with exit code $LASTEXITCODE"
        }
    }

    $buildTask = if ($Configuration -eq "Release") { ":app:assembleRelease" } else { ":app:assembleDebug" }
    Write-Host "Assembling APK ($buildTask)..." -ForegroundColor Yellow
    & .\gradlew.bat $buildTask --no-watch-fs
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle build failed with exit code $LASTEXITCODE"
    }

    $apkDir = Join-Path $PSScriptRoot ("app\build\outputs\apk\" + $Configuration.ToLowerInvariant())
    $apk = Get-ChildItem -Path $apkDir -Filter "*.apk" -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if (-not $apk) {
        throw "Expected APK artifact not found in $apkDir"
    }

    $sizeMb = [Math]::Round($apk.Length / 1MB, 2)
    Write-Host ("Build succeeded! Verified artifact: {0} ({1} MB)" -f $apk.FullName, $sizeMb) -ForegroundColor Green

    $explicit = $Install -or $Launch -or $Run -or [bool]$Device
    if (-not $NoInstall) {
        $adb = Get-Command adb -ErrorAction SilentlyContinue
        if (-not $adb) {
            $sdkAdb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
            if (Test-Path $sdkAdb) { $adb = $sdkAdb }
        } else {
            $adb = $adb.Source
        }

        if (-not $adb) {
            if ($explicit) { throw "adb.exe not found on PATH or in Android SDK platform-tools." }
            Write-Host "adb.exe not found — skipping install/launch." -ForegroundColor Yellow
            return
        }

        Write-Host "Checking connected Android devices..." -ForegroundColor Yellow
        $deviceLines = @(& $adb devices | Where-Object { $_ -match "\s+device$" })
        if ($deviceLines.Count -eq 0) {
            if ($explicit) { throw "No authorized Android device detected via ADB. Connect your phone with USB Debugging enabled." }
            Write-Host "No Android device attached — skipping install/launch." -ForegroundColor Yellow
            return
        }

        $targetSerial = if ($Device) { $Device } else { ($deviceLines[0].Trim() -split "\s+")[0] }
        Write-Host "Installing Obsidian Forge ($Configuration) on device $targetSerial..." -ForegroundColor Cyan
        & $adb -s $targetSerial install -r -d $apk.FullName
        if ($LASTEXITCODE -ne 0) {
            throw "adb install failed with exit code $LASTEXITCODE"
        }

        if ($Run -or $Launch -or (-not $Install)) {
            Write-Host "Launching Obsidian Forge on device $targetSerial..." -ForegroundColor Cyan
            & $adb -s $targetSerial shell am start -n "cc.xconflictionx.obsidianforge/.MainActivity"
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to launch app on device $targetSerial"
            }
            Write-Host "Obsidian Forge installed and launched on $targetSerial!" -ForegroundColor Green
        }
    }
} finally {
    Pop-Location
}
