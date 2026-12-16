#!/usr/bin/env bash
# Build a signed release APK of Rina Route and stage it for a GitHub release.
#
#   ./tools/build-release.sh
#
# Requires (see Rina Route/keystore.properties.example):
#   - Rina Route/keystore.properties   (your signing config, git-ignored)
#   - Rina Route/rina-route-release.jks (your keystore, git-ignored)
#
# Output:
#   release/Rina-Route-v<version>.apk
#   release/SHA256SUMS.txt
#   release/RELEASE_NOTES.md

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT_DIR="$REPO_ROOT/Rina Route"
RELEASE_DIR="$REPO_ROOT/release"

if [ ! -f "$PROJECT_DIR/keystore.properties" ]; then
    echo "ERROR: $PROJECT_DIR/keystore.properties is missing."
    echo "       cp '$PROJECT_DIR/keystore.properties.example' '$PROJECT_DIR/keystore.properties'"
    echo "       and fill in your keystore values."
    exit 1
fi

# --- JDK 17 ---------------------------------------------------------------
if [ -z "${JAVA_HOME:-}" ] && ! command -v java >/dev/null 2>&1; then
    for candidate in "$HOME"/tools/jdk-17* /usr/lib/jvm/*17*; do
        [ -x "$candidate/bin/java" ] && JAVA_HOME="$candidate" && break
    done
fi
if [ -n "${JAVA_HOME:-}" ]; then
    export JAVA_HOME
    export PATH="$JAVA_HOME/bin:$PATH"
fi
command -v java >/dev/null 2>&1 || { echo "ERROR: no JDK 17 found. Set JAVA_HOME."; exit 1; }

# --- Android SDK ----------------------------------------------------------
# This repo is synced between Windows and Linux; if local.properties still
# points at a Windows SDK path, use ANDROID_HOME instead and restore the file.
if grep -qiE '^sdk\.dir=.*[A-Za-z]:\\' "$PROJECT_DIR/local.properties" 2>/dev/null; then
    mv -f "$PROJECT_DIR/local.properties" "$PROJECT_DIR/local.properties.windows-tmp"
    trap 'mv -f "$PROJECT_DIR/local.properties.windows-tmp" "$PROJECT_DIR/local.properties" 2>/dev/null' EXIT
    export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
    export ANDROID_SDK_ROOT="$ANDROID_HOME"
fi

VERSION="$(grep -oP 'versionName\s*=\s*"\K[^"]+' "$PROJECT_DIR/app/build.gradle.kts")"
echo "==> Building Rina Route v$VERSION (release, signed)"

cd "$PROJECT_DIR"
./gradlew :app:assembleRelease

APK="$PROJECT_DIR/app/build/outputs/apk/release/app-release.apk"
[ -f "$APK" ] || { echo "ERROR: build finished but $APK is missing"; exit 1; }

mkdir -p "$RELEASE_DIR"
STAGED="$RELEASE_DIR/Rina-Route-v$VERSION.apk"
cp -f "$APK" "$STAGED"

# Checksum
if command -v sha256sum >/dev/null 2>&1; then
    ( cd "$RELEASE_DIR" && sha256sum "$(basename "$STAGED")" > SHA256SUMS.txt )
else
    ( cd "$RELEASE_DIR" && shasum -a 256 "$(basename "$STAGED")" > SHA256SUMS.txt )
fi

# Release notes: the CHANGELOG section for this version
awk -v v="$VERSION" '
    $0 ~ "^## \\[" v "\\]" { grab=1; next }
    grab && /^## \[/ { exit }
    grab { print }
' "$REPO_ROOT/CHANGELOG.md" > "$RELEASE_DIR/RELEASE_NOTES.md"

echo
echo "==> Staged for GitHub:"
ls -lh "$RELEASE_DIR"
echo
echo "SHA-256: $(cut -d' ' -f1 "$RELEASE_DIR/SHA256SUMS.txt")"
echo
echo "Next: commit the source changes, tag v$VERSION, push, then upload the"
echo "APK + SHA256SUMS.txt as release assets on GitHub."
