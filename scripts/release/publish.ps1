<#
.SYNOPSIS
  Puts RapidRead on Google Play through PlayPublish (RR-T45).

.DESCRIPTION
  1. Builds the signed bundle (build-release.ps1), unless -SkipBuild.
  2. Writes PlayPublish\games\rapidread\game.json from this repo: store text from fastlane\, images from
     fastlane\ and assets\store\, version and bundle from app\build.gradle.kts and dist\. Edit those, never game.json.
  3. Checks it against Play's rules (playpublish validate) and writes the submission script (playpublish plan).
  4. Checks the privacy policy is live.
  5. With -Run: opens PlayPublish and carries the script out in its Play Console pane. PlayPublish fills in every
     page and uploads everything, then leaves "Save and publish" and "Send for review" for a person to press.

  Without -Run nothing outside this PC changes. The app is submitted as FREE, which Play never lets you undo.

.EXAMPLE
  .\scripts\release\publish.ps1            # build, check and write the submission script
.EXAMPLE
  .\scripts\release\publish.ps1 -Run       # the same, then submit to the internal testing track
.EXAMPLE
  .\scripts\release\publish.ps1 -SkipBuild -Run -Only store-listing,release
#>
param(
    [ValidateSet('internal', 'closed', 'open', 'production')][string]$Track = 'internal',
    [switch]$Run,
    [switch]$SkipBuild,
    [string]$Only,
    [string]$PlayPublish
)
$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (-not $PlayPublish) { $PlayPublish = Join-Path (Split-Path $Root) 'PlayPublish' }
if (-not (Test-Path (Join-Path $PlayPublish 'PlayPublish.slnx'))) { throw "PlayPublish not found at $PlayPublish (pass -PlayPublish <folder>)." }
$Package = 'com.mindattic.rapidread'
$PrivacyUrl = "https://mindattic.com/privacy/$Package.html"
$utf8 = New-Object System.Text.UTF8Encoding($false)

# ---- 1. Bundle ------------------------------------------------------------------------------
if (-not (Test-Path (Join-Path $Root 'keystore.properties')) -and -not $env:RAPIDREAD_KEYSTORE_PATH) {
    throw 'No upload key. Run scripts\release\create-upload-key.ps1 once, then back it up.'
}
if (-not $SkipBuild) { & (Join-Path $PSScriptRoot 'build-release.ps1') }
$gradle = [IO.File]::ReadAllText((Join-Path $Root 'app\build.gradle.kts'))
$code = [regex]::Match($gradle, 'versionCode\s*=\s*(\d+)').Groups[1].Value
$version = [regex]::Match($gradle, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
$aab = Join-Path $Root "dist\$code\RapidRead-$version-$code-release.aab"
if (-not (Test-Path $aab)) { throw "No bundle at $aab. Run without -SkipBuild." }

# ---- 2. Profile -----------------------------------------------------------------------------
$meta = Join-Path $Root 'fastlane\metadata\android\en-US'
function Read-Meta([string]$name) { ([IO.File]::ReadAllText((Join-Path $meta $name)) -replace "`r`n", "`n").Trim() }
$gameDir = Join-Path $PlayPublish 'games\rapidread'
New-Item -ItemType Directory -Force $gameDir | Out-Null
# Paths relative to the profile, so it works wherever the workspace is checked out.
function Get-ProfilePath([string]$path) {
    [Uri]::UnescapeDataString(([Uri]"$gameDir\").MakeRelativeUri([Uri]$path).ToString())
}
function Get-Shots([string]$slot) {
    @(Get-ChildItem (Join-Path $meta "images\$slot\*.png") | Sort-Object Name | ForEach-Object { Get-ProfilePath $_.FullName })
}
$profileData = [ordered]@{
    '$schema'     = '../../schema/game.schema.json'
    id            = 'rapidread'
    packageName   = $Package
    appName       = Read-Meta 'title.txt'
    free          = $true
    listing       = [ordered]@{ shortDescription = Read-Meta 'short_description.txt'; fullDescription = Read-Meta 'full_description.txt' }
    storeSettings = [ordered]@{
        appOrGame = 'App'; category = 'Books & Reference'; tags = @()
        website = 'https://github.com/mindattic/RapidRead'
    }
    graphics      = [ordered]@{
        icon           = Get-ProfilePath (Join-Path $Root 'assets\store\icon.png')
        featureGraphic = Get-ProfilePath (Join-Path $Root 'assets\store\feature-graphic.png')
        phone          = Get-Shots 'phoneScreenshots'
        foldable       = Get-Shots 'foldableScreenshots'
        tablet7        = Get-Shots 'sevenInchScreenshots'
        tablet10       = Get-Shots 'tenInchScreenshots'
    }
    appContent    = [ordered]@{ privacyPolicyUrl = $PrivacyUrl; contentRating = [ordered]@{ category = 'All Other App Types' } }
    release       = [ordered]@{
        aab = Get-ProfilePath $aab; track = $Track; releaseName = "$code ($version)"
        notes = [ordered]@{ 'en-US' = Read-Meta "changelogs\$code.txt" }
    }
}
$game = Join-Path $gameDir 'game.json'
[IO.File]::WriteAllText($game, ((ConvertTo-Json $profileData -Depth 8) -replace "`r`n", "`n") + "`n", $utf8)
Write-Host "Profile: $game"

# ---- 3. Check and plan ------------------------------------------------------------------------
$cli = Join-Path $PlayPublish 'src\PlayPublish.Cli\bin\Release\net10.0\playpublish.dll'
$window = Join-Path $PlayPublish 'src\PlayPublish\bin\Release\net10.0-windows10.0.19041.0\PlayPublish.exe'
# An open PlayPublish window locks its own files; then the copy already built is used.
if (-not (Get-Process PlayPublish -ErrorAction SilentlyContinue)) {
    dotnet build (Join-Path $PlayPublish 'PlayPublish.slnx') -c Release -v q --nologo
    if ($LASTEXITCODE -ne 0) { throw 'PlayPublish did not build.' }
}
dotnet $cli validate $game
if ($LASTEXITCODE -ne 0) { throw 'The profile breaks a Play rule (listed above).' }
dotnet $cli plan $game
if ($LASTEXITCODE -ne 0) { throw 'PlayPublish could not write the submission script.' }

# ---- 4. Privacy policy ------------------------------------------------------------------------
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$live = $false
try { $live = (Invoke-WebRequest $PrivacyUrl -UseBasicParsing -TimeoutSec 20).Content -match 'RapidRead' } catch { Write-Verbose $_ }
if (-not $live) { throw "The privacy policy is not live at $PrivacyUrl. Copy docs\privacy.html to mindattic.com\privacy\$Package.html and deploy the mindattic-privacy site." }
Write-Host "Privacy policy is live: $PrivacyUrl"

if (-not $Run) {
    Write-Host ''
    Write-Host "Ready. RapidRead $version is checked and its submission script is $gameDir\submission.md"
    Write-Host 'Submit it with: .\scripts\release\publish.ps1 -SkipBuild -Run'
    return
}

# ---- 5. Submit ----------------------------------------------------------------------------------
if (-not (Get-Process PlayPublish -ErrorAction SilentlyContinue)) { Start-Process $window -WorkingDirectory $PlayPublish }
Write-Host ''
Write-Host 'In the PlayPublish window, make sure the right-hand pane is signed in to the Play Console.'
Read-Host 'Press Enter here when it shows your developer account' | Out-Null
$runArgs = @('run', $game)
if ($Only) { $runArgs += @('--only', $Only) }
dotnet $cli @runArgs
if ($LASTEXITCODE -ne 0) { throw "The run stopped. The log above names the step; fix it, then repeat it with -SkipBuild -Run -Only <step>." }
