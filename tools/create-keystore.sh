#!/usr/bin/env bash
# Create the Rina Route release keystore AND the keystore.properties file.
#
#   ./tools/create-keystore.sh
#
# You type the passwords (they are never echoed, never stored in git, and
# never written to your shell history). The keystore lands next to the Gradle
# build files:
#
#   Rina Route/rina-route-release.jks
#   Rina Route/keystore.properties
#
# Both are git-ignored. BACK UP THE KEYSTORE — if you lose it you can never
# update the app on a phone that already has it installed.

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT_DIR="$REPO_ROOT/Rina Route"
KEYSTORE="$PROJECT_DIR/rina-route-release.jks"
PROPERTIES="$PROJECT_DIR/keystore.properties"
ALIAS="rina-route"

if [ -f "$KEYSTORE" ]; then
    echo "ERROR: $KEYSTORE already exists."
    echo "       Never overwrite a release keystore — you would no longer be able"
    echo "       to update the app on devices that have the current build."
    exit 1
fi

# --- JDK (keytool) --------------------------------------------------------
if [ -z "${JAVA_HOME:-}" ] && ! command -v keytool >/dev/null 2>&1; then
    for candidate in "$HOME"/tools/jdk-17* /usr/lib/jvm/*17*; do
        [ -x "$candidate/bin/keytool" ] && JAVA_HOME="$candidate" && break
    done
fi
if [ -n "${JAVA_HOME:-}" ]; then
    export JAVA_HOME
    export PATH="$JAVA_HOME/bin:$PATH"
fi
command -v keytool >/dev/null 2>&1 || { echo "ERROR: keytool not found. Set JAVA_HOME to a JDK 17."; exit 1; }

read -r -p "Certificate name (e.g. FraDo): " CN
read -r -p "Organization (e.g. FraDo): " O
read -r -p "City: " CITY
read -r -p "Country code (e.g. PH): " C

echo
read -r -s -p "Keystore password (min 6 chars, hidden): " STORE_PASS; echo
read -r -s -p "Key password (press Enter to reuse the keystore password): " KEY_PASS; echo
[ -z "$KEY_PASS" ] && KEY_PASS="$STORE_PASS"
if [ "${#STORE_PASS}" -lt 6 ]; then
    echo "ERROR: keystore password must be at least 6 characters."
    exit 1
fi

echo
echo "==> Generating keystore (validity 10000 days / ~27 years)..."
export RR_STORE_PASS="$STORE_PASS"
export RR_KEY_PASS="$KEY_PASS"
keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storetype JKS \
    -alias "$ALIAS" \
    -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=$CN, O=$O, L=$CITY, C=$C" \
    -storepass:env RR_STORE_PASS \
    -keypass:env RR_KEY_PASS
unset RR_STORE_PASS RR_KEY_PASS

# --- keystore.properties --------------------------------------------------
cat > "$PROPERTIES" <<EOF
# Rina Route release signing config (git-ignored — do not commit).
# Regenerate with tools/create-keystore.sh
storeFile=rina-route-release.jks
storePassword=$STORE_PASS
keyAlias=$ALIAS
keyPassword=$KEY_PASS
EOF
chmod 600 "$PROPERTIES"

echo
echo "==> Created:"
ls -l "$KEYSTORE" "$PROPERTIES"
echo
echo "Next: ./tools/build-release.sh   (then upload the APK to GitHub Releases)"
echo "Back up $KEYSTORE somewhere safe — it is the only key that can sign this app."
