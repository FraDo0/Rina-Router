# Create the release keystore using the passwords ALREADY in keystore.properties.
#
#   powershell -ExecutionPolicy Bypass -File tools\create-keystore-from-properties.ps1
#
# This is the counterpart to tools/create-keystore.ps1: that one prompts for the
# passwords and writes keystore.properties, this one keeps the passwords you
# already put there and just creates the matching keystore.
#
# The passwords are read straight from the file and handed to keytool through
# environment variables. They are never echoed, never printed, never stored in
# your shell history.
#
# Optional certificate fields (defaults shown):
#   -Cn FraDo -Org FraDo -City Manila -Country PH

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
$ProjectDir = Join-Path $RepoRoot "Rina Route"
$Properties = Join-Path $ProjectDir "keystore.properties"

$CN = "FraDo"; $Org = "FraDo"; $City = "Manila"; $Country = "PH"
for ($i = 0; $i -lt $args.Count; $i++) {
    switch ($args[$i]) {
        "-Cn"     { $CN = $args[$i+1]; $i++ }
        "-Org"    { $Org = $args[$i+1]; $i++ }
        "-City"   { $City = $args[$i+1]; $i++ }
        "-Country" { $Country = $args[$i+1]; $i++ }
    }
}

if (-not (Test-Path $Properties)) { Write-Host "ERROR: $Properties not found. Run tools\create-keystore.ps1 first."; exit 1 }

# Read a property without echoing it.
function Get-Prop([string]$Name) {
    $line = Select-String -Path $Properties -Pattern ("^" + [regex]::Escape($Name) + "=") | Select-Object -First 1
    if (-not $line) { return "" }
    return ($line.Line -split "=", 2)[1].TrimEnd("`r")
}

$StorePass = Get-Prop "storePassword"
$KeyPass = Get-Prop "keyPassword"
$Alias = Get-Prop "keyAlias"
$StoreFileRel = Get-Prop "storeFile"

if (-not $StorePass -or $StorePass -eq "CHANGE_ME") {
    Write-Host "ERROR: storePassword in keystore.properties is still the placeholder."
    Write-Host "       Put your real keystore password there (line 16) and run this again."
    exit 1
}
if (-not $KeyPass -or $KeyPass -eq "CHANGE_ME") {
    Write-Host "NOTE: keyPassword is the placeholder - using the keystore password for the key too."
    $KeyPass = $StorePass
}
if (-not $Alias -or $Alias -eq "CHANGE_ME") { $Alias = "rina-route" }
if (-not $StoreFileRel -or $StoreFileRel -eq "CHANGE_ME") { $StoreFileRel = "rina-route-release.jks" }

if ([System.IO.Path]::IsPathRooted($StoreFileRel)) { $Keystore = $StoreFileRel }
else { $Keystore = Join-Path $ProjectDir $StoreFileRel }

if (Test-Path $Keystore) {
    Write-Host "ERROR: $Keystore already exists."
    Write-Host "       Never overwrite a release keystore - you would no longer be able to"
    Write-Host "       update the app on devices that have the current build installed."
    exit 1
}

# --- JDK (keytool) --------------------------------------------------------
$Keytool = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $Keytool) {
    $JavaHome = $env:JAVA_HOME
    if (-not $JavaHome) {
        $candidates = Get-ChildItem "$HOME\tools" -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue
        if ($candidates) { $JavaHome = $candidates[0].FullName }
    }
    if (-not $JavaHome) { Write-Host "ERROR: keytool not found. Set JAVA_HOME to a JDK 17."; exit 1 }
    $env:JAVA_HOME = $JavaHome
    $env:PATH = "$JavaHome\bin;$env:PATH"
    $Keytool = Get-Command keytool
}

Write-Host "==> Creating keystore from keystore.properties"
Write-Host "    keystore : $Keystore"
Write-Host "    alias    : $Alias"
Write-Host "    cert     : CN=$CN, O=$Org, L=$City, C=$Country"
Write-Host "    validity : 10000 days (~27 years)"
Write-Host ""

$env:RR_STORE_PASS = $StorePass
$env:RR_KEY_PASS = $KeyPass
& $Keytool.Source -genkeypair -v `
    -keystore $Keystore `
    -storetype JKS `
    -alias $Alias `
    -keyalg RSA -keysize 4096 -validity 10000 `
    -dname "CN=$CN, O=$Org, L=$City, C=$Country" `
    -storepass:env RR_STORE_PASS `
    -keypass:env RR_KEY_PASS
if ($LASTEXITCODE -ne 0) { Write-Host "ERROR: keytool failed."; exit 1 }

Write-Host ""
Write-Host "==> Verifying keystore..."
& $Keytool.Source -list -keystore $Keystore -alias $Alias -storepass:env RR_STORE_PASS | Select-Object -First 4
if ($LASTEXITCODE -ne 0) { Write-Host "ERROR: keystore could not be opened with the password from keystore.properties."; exit 1 }
Remove-Item Env:\RR_STORE_PASS, Env:\RR_KEY_PASS -ErrorAction SilentlyContinue

Write-Host ""
Write-Host "==> Keystore created: $Keystore"
Write-Host "Next: powershell -ExecutionPolicy Bypass -File tools\build-release.ps1"
Write-Host "Back the keystore up outside the repo - it is the only key that can sign this app."
