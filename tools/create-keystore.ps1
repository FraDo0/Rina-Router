# Create the Rina Route release keystore AND the keystore.properties file.
#
#   powershell -ExecutionPolicy Bypass -File tools\create-keystore.ps1
#
# You type the passwords (they are never echoed, never stored in git, and
# never written to your shell history). The keystore lands next to the Gradle
# build files:
#
#   Rina Route\rina-route-release.jks
#   Rina Route\keystore.properties
#
# Both are git-ignored. BACK UP THE KEYSTORE — if you lose it you can never
# update the app on a phone that already has it installed.

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
$ProjectDir = Join-Path $RepoRoot "Rina Route"
$Keystore = Join-Path $ProjectDir "rina-route-release.jks"
$Properties = Join-Path $ProjectDir "keystore.properties"
$Alias = "rina-route"

function Read-Secret([string]$Prompt) {
    $secure = Read-Host $Prompt -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    return $plain
}

if (Test-Path $Keystore) {
    Write-Host "ERROR: $Keystore already exists."
    Write-Host "       Never overwrite a release keystore — you would no longer be able"
    Write-Host "       to update the app on devices that have the current build."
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

$CN = Read-Host "Certificate name (e.g. FraDo)"
$O = Read-Host "Organization (e.g. FraDo)"
$City = Read-Host "City"
$C = Read-Host "Country code (e.g. PH)"

Write-Host ""
$StorePass = Read-Secret "Keystore password (min 6 chars, hidden)"
$KeyPass = Read-Secret "Key password (press Enter to reuse the keystore password)"
if (-not $KeyPass) { $KeyPass = $StorePass }
if ($StorePass.Length -lt 6) { Write-Host "ERROR: keystore password must be at least 6 characters."; exit 1 }

Write-Host ""
Write-Host "==> Generating keystore (validity 10000 days / ~27 years)..."
$env:RR_STORE_PASS = $StorePass
$env:RR_KEY_PASS = $KeyPass
& $Keytool.Source -genkeypair -v `
    -keystore $Keystore `
    -storetype JKS `
    -alias $Alias `
    -keyalg RSA -keysize 4096 -validity 10000 `
    -dname "CN=$CN, O=$O, L=$City, C=$C" `
    -storepass:env RR_STORE_PASS `
    -keypass:env RR_KEY_PASS
if ($LASTEXITCODE -ne 0) { Write-Host "ERROR: keytool failed."; exit 1 }
Remove-Item Env:\RR_STORE_PASS, Env:\RR_KEY_PASS -ErrorAction SilentlyContinue

# --- keystore.properties --------------------------------------------------
@(
    "# Rina Route release signing config (git-ignored — do not commit).",
    "# Regenerate with tools/create-keystore.ps1",
    "storeFile=rina-route-release.jks",
    "storePassword=$StorePass",
    "keyAlias=$Alias",
    "keyPassword=$KeyPass"
) | Set-Content $Properties -Encoding utf8

Write-Host ""
Write-Host "==> Created:"
Get-ChildItem $Keystore, $Properties | Select-Object Name, Length | Format-Table
Write-Host "Next: powershell -ExecutionPolicy Bypass -File tools\build-release.ps1"
Write-Host "Back up $Keystore somewhere safe — it is the only key that can sign this app."
