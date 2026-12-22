<#
.SYNOPSIS
  Creates the Google Play UPLOAD key for RapidRead (RR-T21) and the keystore.properties that
  app/build.gradle.kts reads for signed release builds.

.DESCRIPTION
  Play App Signing keeps the real app-signing key; this key only signs the bundle you upload.
  Writes (both gitignored):
    signing\rapidread-upload.jks         PKCS12 keystore, alias rapidread-upload, RSA 4096, ~27 years
    signing\rapidread-upload-cert.pem    the upload certificate (Play Console asks for it on a key reset)
    keystore.properties                  storeFile / storePassword / keyAlias / keyPassword
  Refuses to overwrite an existing keystore. The password is written only to keystore.properties and
  is never printed.

  BACK UP signing\ AND keystore.properties NOW: a password manager AND an offline copy away from this PC.
  If the upload key is lost, Google can reset it, but only after an identity check that takes days.

.EXAMPLE
  .\scripts\release\create-upload-key.ps1
#>
$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Set-Location $Root
$Alias = "rapidread-upload"
$StoreRel = "signing/rapidread-upload.jks"
$Store = Join-Path $Root $StoreRel
$Props = Join-Path $Root "keystore.properties"
$utf8 = New-Object System.Text.UTF8Encoding($false)

$keytool = "keytool"
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\keytool.exe"))) { $keytool = Join-Path $env:JAVA_HOME "bin\keytool.exe" }
elseif (Test-Path "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe") { $keytool = "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" }
if (-not (Get-Command $keytool -ErrorAction SilentlyContinue)) { throw "keytool not found: set JAVA_HOME to a JDK (17+)." }

$VaultKey = Join-Path $env:APPDATA "MindAttic\PlayPublish\signing\com.mindattic.rapidread\rapidread-upload.jks"
if (Test-Path $VaultKey) { throw "RapidRead's upload key already exists in $(Split-Path $VaultKey). Copy it back into signing\ and keystore.properties to the repo root." }
if ((Test-Path $Store) -or (Test-Path $Props)) {
  throw "$StoreRel or keystore.properties already exists; not overwriting. Move them away first."
}
New-Item -ItemType Directory -Force (Join-Path $Root "signing") | Out-Null

# PKCS12 uses one password for store and key.
$chars = [char[]]'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789'
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$Password = -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })

& $keytool -genkeypair -keystore $Store -storetype PKCS12 -alias $Alias -keyalg RSA -keysize 4096 -validity 10000 `
  -storepass $Password -keypass $Password -dname "CN=RapidRead Upload, O=MindAttic LLC" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "keytool -genkeypair failed" }

$pem = & $keytool -exportcert -rfc -keystore $Store -alias $Alias -storepass $Password
[System.IO.File]::WriteAllText((Join-Path $Root "signing\rapidread-upload-cert.pem"), (($pem -join "`n") + "`n"), $utf8)

$propsText = @"
# Local release signing (gitignored). Read by app/build.gradle.kts.
storeFile=$StoreRel
storePassword=$Password
keyAlias=$Alias
keyPassword=$Password
"@
[System.IO.File]::WriteAllText($Props, ($propsText -replace "`r`n", "`n") + "`n", $utf8)

# A second copy where PlayPublish keeps every app's upload key, so deleting this checkout can't lose it.
$Vault = Join-Path $env:APPDATA "MindAttic\PlayPublish\signing\com.mindattic.rapidread"
New-Item -ItemType Directory -Force $Vault | Out-Null
Copy-Item $Store, (Join-Path $Root "signing\rapidread-upload-cert.pem"), $Props $Vault

Write-Host ""
Write-Host "Upload key created: $StoreRel (alias $Alias)"
& $keytool -list -v -keystore $Store -storepass $Password -alias $Alias | Select-String -Pattern 'SHA1:|SHA256:'
Write-Host ""
Write-Host "Wrote keystore.properties (password inside; not printed)."
Write-Host ""
Write-Host "Second copy on this PC: $Vault"
Write-Host "BACK UP NOW, in two places away from this PC:"
Write-Host "  - $Root\signing\  (the .jks and the .pem)"
Write-Host "  - the storePassword from $Root\keystore.properties (password manager)"
Write-Host "Neither is in git. Losing the key means a multi-day identity check with Google."
Write-Host ""
Write-Host "Next: .\scripts\release\build-release.ps1"
