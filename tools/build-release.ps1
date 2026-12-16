# Build a signed release APK of Rina Route and stage it for a GitHub release.
#
#   powershell -ExecutionPolicy Bypass -File tools\build-release.ps1
#
# Requires (see Rina Route\keystore.properties.example):
#   - Rina Route\keystore.properties   (your signing config, git-ignored)
#   - Rina Route\rina-route-release.jks (your keystore, git-ignored)
#
# Output:
#   release\Rina-Route-v<version>.apk
#   release\SHA256SUMS.txt
#   release\RELEASE_NOTES.md

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
$ProjectDir = Join-Path $RepoRoot "Rina Route"
$ReleaseDir = Join-Path $RepoRoot "release"

$KeystoreProps = Join-Path $ProjectDir "keystore.properties"
if (-not (Test-Path $KeystoreProps)) {
    Write-Host "ERROR: $KeystoreProps is missing."
    Write-Host "       Copy-Item '$ProjectDir\keystore.properties.example' '$KeystoreProps'"
    Write-Host "       and fill in your keystore values."
    exit 1
}

$GradleFile = Join-Path $ProjectDir "app\build.gradle.kts"
$Version = ([regex]::Match((Get-Content $GradleFile -Raw), 'versionName\s*=\s*"([^"]+)"')).Groups[1].Value
Write-Host "==> Building Rina Route v$Version (release, signed)"

Push-Location $ProjectDir
try {
    & .\gradlew.bat :app:assembleRelease
    if ($LASTEXITCODE -ne 0) { throw "gradle build failed" }
} finally {
    Pop-Location
}

$Apk = Join-Path $ProjectDir "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $Apk)) { throw "build finished but $Apk is missing" }

New-Item -ItemType Directory -Force -Path $ReleaseDir | Out-Null
$Staged = Join-Path $ReleaseDir "Rina-Route-v$Version.apk"
Copy-Item $Apk $Staged -Force

# Checksum
$hash = (Get-FileHash $Staged -Algorithm SHA256).Hash.ToLower()
"$hash  $(Split-Path $Staged -Leaf)" | Set-Content (Join-Path $ReleaseDir "SHA256SUMS.txt") -Encoding utf8

# Release notes: the CHANGELOG section for this version
$changelog = Get-Content (Join-Path $RepoRoot "CHANGELOG.md") -Raw
$pattern = "(?ms)^## \[$([regex]::Escape($Version))\].*?(?=^## \[|\z)"
$notes = [regex]::Match($changelog, $pattern).Value
$notes | Set-Content (Join-Path $ReleaseDir "RELEASE_NOTES.md") -Encoding utf8

Write-Host ""
Write-Host "==> Staged for GitHub:"
Get-ChildItem $ReleaseDir | Select-Object Name, Length | Format-Table
Write-Host "SHA-256: $hash"
Write-Host ""
Write-Host "Next: commit the source changes, tag v$Version, push, then upload the"
Write-Host "APK + SHA256SUMS.txt as release assets on GitHub."
