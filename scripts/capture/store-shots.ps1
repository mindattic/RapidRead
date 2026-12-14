<#
.SYNOPSIS
  Captures RapidRead's Play Store screenshots on emulators (RR-T5): phone, 7" tablet, 10" tablet and
  foldable (unfolded inner screen and folded outer screen).

.DESCRIPTION
  For each device it boots the AVD headless, installs the APK, clears app data, sets a clean demo
  status bar (10:47, full battery and signal), feeds in a demo article through the share sheet and
  captures: home, reader paused (with its sentence), reader playing, settings, and the reader in the
  Black theme. Images are padded to Play's 2:1 limit where needed and written to
  fastlane/metadata/android/en-US/images/<slot>/.

  Run it after `gradlew :app:assembleRelease` (or pass -Apk). A release APK must be signed to install:
  pass a signed APK, or let the script sign a copy with the Android debug key (test installs only;
  the screenshots look identical).

.EXAMPLE
  ./scripts/capture/store-shots.ps1
  ./scripts/capture/store-shots.ps1 -Devices phone,tablet10
#>
param(
    [string]$Sdk = $(if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { 'D:\Android\Sdk' }),
    [string]$Apk,
    [string[]]$Devices = @('phone', 'tablet7', 'tablet10', 'foldable')
)
# Continue, not Stop: adb writes harmless warnings to stderr, which Windows PowerShell treats as errors.
$ErrorActionPreference = 'Continue'
$repo = Resolve-Path (Join-Path $PSScriptRoot '..\..')
$adb = Join-Path $Sdk 'platform-tools\adb.exe'
$emulator = Join-Path $Sdk 'emulator\emulator.exe'
$images = Join-Path $repo 'fastlane\metadata\android\en-US\images'
$work = Join-Path ([IO.Path]::GetTempPath()) 'rapidread-shots'
New-Item -ItemType Directory -Force $work | Out-Null
Add-Type -AssemblyName System.Drawing

$avds = @{
    phone    = @{ Avd = 'trekui_pixel_7_api36';      Slot = 'phoneScreenshots' }
    # API 37: the taskbar hides itself; on API 33 it stays pinned across the bottom of every shot.
    tablet7  = @{ Avd = 'trekui_tablet_7in_api37.0'; Slot = 'sevenInchScreenshots' }
    tablet10 = @{ Avd = 'trekui_pixel_tablet_api36'; Slot = 'tenInchScreenshots' }
    foldable = @{ Avd = 'trekui_pixel_fold_api36';   Slot = 'foldableScreenshots' }
}

$demo = @'
Speed reading is not about skipping words. It is about removing the work your eyes do between them.

When you read a page, your eyes jump from word to word several times a second, and each jump costs time. RapidRead shows each word in the same place, so your eyes can stay still while the text comes to you.

Start at a comfortable pace, then raise it a little at a time. Most people are surprised by how quickly three hundred words per minute begins to feel slow.
'@

if (-not $Apk) {
    $unsigned = Get-ChildItem (Join-Path $repo 'app\build\outputs\apk\release\*.apk') | Select-Object -First 1
    if (-not $unsigned) { throw 'No release APK. Run gradlew :app:assembleRelease first, or pass -Apk.' }
    $bt = (Get-ChildItem (Join-Path $Sdk 'build-tools') | Sort-Object Name | Select-Object -Last 1).FullName
    $Apk = Join-Path $work 'rapidread-shots.apk'
    & "$bt\zipalign.exe" -f 4 $unsigned.FullName "$Apk.aligned"
    & "$bt\apksigner.bat" sign --ks "$env:USERPROFILE\.android\debug.keystore" --ks-pass pass:android --key-pass pass:android --out $Apk "$Apk.aligned"
}

function Invoke-Adb { & $adb @args 2>$null }
function Clear-AnrDialog {
    # A slow headless boot often leaves "System UI isn't responding" up; choose Wait so it goes away.
    for ($i = 0; $i -lt 3; $i++) {
        $p = Find-Text 'Wait'
        if (-not $p) { return }
        Invoke-Adb shell input tap $p[0] $p[1]; Start-Sleep 2
    }
}
function Set-DemoBar {
    Invoke-Adb shell settings put global sysui_demo_allowed 1
    Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command enter | Out-Null
    Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1047 | Out-Null
    Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false | Out-Null
    Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e fully true | Out-Null
    Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command network -e mobile show -e datatype none -e level 4 -e fully true | Out-Null
    Invoke-Adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false | Out-Null
}
function Snap([string]$path) {
    Clear-AnrDialog
    Invoke-Adb shell screencap -p /sdcard/shot.png
    Invoke-Adb pull -q /sdcard/shot.png $path | Out-Null
}
function Find-Text([string]$text) {
    Invoke-Adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    # The dump sometimes fails while the UI is busy; treat that as "not found" rather than an error.
    try { $xml = [xml](Invoke-Adb exec-out cat /sdcard/ui.xml) } catch { return $null }
    if (-not $xml) { return $null }
    $node = $xml.SelectNodes('//node') | Where-Object { $_.text -eq $text -or $_.'content-desc' -eq $text } | Select-Object -First 1
    if (-not $node) { return $null }
    $b = [regex]::Matches($node.bounds, '\d+') | ForEach-Object { [int]$_.Value }
    return @([int](($b[0] + $b[2]) / 2), [int](($b[1] + $b[3]) / 2))
}
function Tap-Text([string]$text, [int]$scrolls = 10) {
    # Swipe in the middle of the screen, sized to it, so landscape tablets scroll too.
    $size = [regex]::Matches((Invoke-Adb shell wm size | Select-Object -Last 1), '\d+') | ForEach-Object { [int]$_.Value }
    $sw = $size[0]; $sh = $size[1]
    if ((Invoke-Adb shell dumpsys input | Select-String 'SurfaceOrientation: [13]')) { $sw, $sh = $sh, $sw }
    $x = [int]($sw / 2); $from = [int]($sh * 0.75); $to = [int]($sh * 0.35)
    for ($i = 0; $i -le $scrolls; $i++) {
        $p = Find-Text $text
        if ($p) { Invoke-Adb shell input tap $p[0] $p[1]; Start-Sleep -Milliseconds 800; return $true }
        Invoke-Adb shell input swipe $x $from $x $to 300; Start-Sleep -Milliseconds 500
    }
    Write-Warning "Could not find '$text' on screen"
    return $false
}
# Play requires each side's long edge to be at most 2x the short edge; pad with the edge colour if not.
function Fit-Play([string]$src, [string]$dst) {
    $img = [System.Drawing.Image]::FromFile($src)
    try {
        $w = $img.Width; $h = $img.Height
        $long = [Math]::Max($w, $h); $short = [Math]::Min($w, $h)
        if ($long -le 1.95 * $short) { $img.Save($dst, [System.Drawing.Imaging.ImageFormat]::Png); return }
        $newShort = [int][Math]::Ceiling($long / 1.95)
        $nw = if ($w -lt $h) { $newShort } else { $w }
        $nh = if ($w -lt $h) { $h } else { $newShort }
        $bmp = New-Object System.Drawing.Bitmap $nw, $nh
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        $edge = ([System.Drawing.Bitmap]$img).GetPixel(2, [int]($h / 2))
        $g.Clear($edge)
        $g.DrawImage($img, [int](($nw - $w) / 2), [int](($nh - $h) / 2), $w, $h)
        $bmp.Save($dst, [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose(); $bmp.Dispose()
    } finally { $img.Dispose() }
}

foreach ($device in $Devices) {
    $cfg = $avds[$device]
    if (-not $cfg) { Write-Warning "Unknown device '$device'"; continue }
    Write-Host "== $device ($($cfg.Avd))"
    $proc = Start-Process $emulator -ArgumentList '-avd', $cfg.Avd, '-no-window', '-no-audio', '-no-snapshot-save', '-no-boot-anim' -PassThru -WindowStyle Hidden
    Invoke-Adb wait-for-device
    for ($t = 0; (Invoke-Adb shell getprop sys.boot_completed 2>$null) -ne '1' -and $t -lt 200; $t++) { Start-Sleep 2 }
    # Let System UI finish settling after a cold headless boot before touching anything.
    Start-Sleep 45
    Clear-AnrDialog
    Set-DemoBar

    Invoke-Adb install -r $Apk | Out-Null
    Invoke-Adb shell pm clear com.mindattic.rapidread | Out-Null

    $variants = if ($device -eq 'foldable') { @('unfolded', 'folded') } else { @('') }
    foreach ($variant in $variants) {
        if ($variant -eq 'unfolded') { Invoke-Adb emu fold off 2>$null | Out-Null; Invoke-Adb emu unfold 2>$null | Out-Null; Start-Sleep 3 }
        if ($variant -eq 'folded') { Invoke-Adb emu fold 2>$null | Out-Null; Start-Sleep 3 }
        $tag = if ($variant) { "-$variant" } else { '' }
        $outDir = Join-Path $images $cfg.Slot
        New-Item -ItemType Directory -Force $outDir | Out-Null

        Invoke-Adb shell am force-stop com.mindattic.rapidread
        Clear-AnrDialog
        Set-DemoBar
        Invoke-Adb shell am start -W -n com.mindattic.rapidread/.MainActivity | Out-Null
        Start-Sleep 2
        # One line for the shell: the demo text has no quotes, and paragraph breaks don't survive `am`.
        $escaped = ($demo -replace '\s+', ' ').Trim()
        Invoke-Adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.SUBJECT "'Why speed reading works'" --es android.intent.extra.TEXT "'$escaped'" -n com.mindattic.rapidread/.MainActivity | Out-Null
        Start-Sleep 3
        1..30 | ForEach-Object { Invoke-Adb shell input keyevent 22 }   # step to "several", mid-sentence
        Start-Sleep 1
        Snap "$work\raw.png"; Fit-Play "$work\raw.png" "$outDir\2-reader-paused$tag.png"
        Invoke-Adb shell input keyevent 62; Start-Sleep 2.2
        Snap "$work\raw.png"; Fit-Play "$work\raw.png" "$outDir\3-reader-playing$tag.png"
        Invoke-Adb shell input keyevent 62; Start-Sleep 1
        Invoke-Adb shell input keyevent 4; Start-Sleep 2
        Snap "$work\raw.png"; Fit-Play "$work\raw.png" "$outDir\1-home$tag.png"
        if (Tap-Text 'Settings' 0) {
            Start-Sleep 1
            Snap "$work\raw.png"; Fit-Play "$work\raw.png" "$outDir\4-settings$tag.png"
            if (Tap-Text 'Black (AMOLED)') {
                Invoke-Adb shell input keyevent 4; Start-Sleep 1
                if (Tap-Text 'Continue reading' 0) {
                    Start-Sleep 2
                    Snap "$work\raw.png"; Fit-Play "$work\raw.png" "$outDir\5-reader-black$tag.png"
                }
                # Back to the default theme for the next variant.
                Tap-Text 'Reader settings' 0 | Out-Null; Start-Sleep 1; Tap-Text 'System' | Out-Null
            }
        }
    }

    Invoke-Adb emu kill | Out-Null
    $proc.WaitForExit(60000) | Out-Null
    Start-Sleep 5
}
Write-Host "Screenshots are in $images"
