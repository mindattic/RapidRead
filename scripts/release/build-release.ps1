<#
.SYNOPSIS
  Builds the signed Play bundle for RapidRead (RR-T21) and files it under dist\<versionCode>\.

.DESCRIPTION
  Runs `gradlew :app:bundleRelease`, then copies the .aab and R8's mapping.txt to
  dist\<versionCode>\ and prints the bundle's SHA-256. Without keystore.properties (or the
  RAPIDREAD_* environment variables) the bundle comes out UNSIGNED and this script says so:
  create the key first with scripts\release\create-upload-key.ps1.
  Upload the .aab in Play Console; upload mapping.txt too (App bundle explorer, or the release page).
  Bump versionCode (and versionName) in app\build.gradle.kts before every upload.

.EXAMPLE
  .\scripts\release\build-release.ps1
#>
$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Set-Location $Root

$gradle = Get-Content (Join-Path $Root "app\build.gradle.kts") -Raw
$code = [regex]::Match($gradle, 'versionCode\s*=\s*(\d+)').Groups[1].Value
$name = [regex]::Match($gradle, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
if (-not $code) { throw "versionCode not found in app\build.gradle.kts" }
Write-Host "Building RapidRead $name (versionCode $code)..."

& (Join-Path $Root "gradlew.bat") :app:bundleRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw "bundleRelease failed" }

$aab = Join-Path $Root "app\build\outputs\bundle\release\app-release.aab"
$map = Join-Path $Root "app\build\outputs\mapping\release\mapping.txt"
if (-not (Test-Path $aab)) { throw "Bundle not found: $aab" }

$dist = Join-Path $Root "dist\$code"
New-Item -ItemType Directory -Force $dist | Out-Null
$outAab = Join-Path $dist "RapidRead-$name-$code-release.aab"
Copy-Item $aab $outAab -Force
if (Test-Path $map) { Copy-Item $map (Join-Path $dist "mapping.txt") -Force } else { Write-Warning "mapping.txt not found; R8 may be off." }

$signed = $false
$hasProps = Test-Path (Join-Path $Root "keystore.properties")
$hasEnv = $env:RAPIDREAD_KEYSTORE_PATH -and $env:RAPIDREAD_STORE_PASSWORD -and $env:RAPIDREAD_KEY_ALIAS -and $env:RAPIDREAD_KEY_PASSWORD
if ($hasProps -or $hasEnv) { $signed = $true }

Write-Host ""
Write-Host "Bundle:  $outAab"
Write-Host "Mapping: $(Join-Path $dist 'mapping.txt')"
Write-Host "SHA-256: $((Get-FileHash $outAab -Algorithm SHA256).Hash)"
if ($signed) { Write-Host "Signed with the upload key from keystore.properties / environment." }
else { Write-Warning "UNSIGNED bundle: Play will reject it. Run scripts\release\create-upload-key.ps1 first." }
