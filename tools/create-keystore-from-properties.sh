#!/usr/bin/env bash
# Create the release keystore using the passwords ALREADY in keystore.properties.
#
#   ./tools/create-keystore-from-properties.sh
#
# This is the counterpart to tools/create-keystore.sh: that one prompts for the
# passwords and writes keystore.properties, this one keeps the passwords you
# already put there and just creates the matching keystore.
#
# The passwords are read straight from the file and handed to keytool through
# environment variables. They are never echoed, never printed, never stored in
# your shell history.
#
# Optional certificate fields (defaults shown):
#   --cn FraDo --org FraDo --city Manila --country PH

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT_DIR="$REPO_ROOT/Rina Route"
PROPERTIES="$PROJECT_DIR/keystore.properties"

CN="FraDo"; ORG="FraDo"; CITY="Manila"; COUNTRY="PH"
while [ $# -gt 0 ]; do
    case "$1" in
        --cn) CN="$2"; shift 2 ;;
        --org) ORG="$2"; shift 2 ;;
        --city) CITY="$2"; shift 2 ;;
        --country) COUNTRY="$2"; shift 2 ;;
        *) echo "Unknown option: $1"; exit 1 ;;
    esac
done

[ -f "$PROPERTIES" ] || { echo "ERROR: $PROPERTIES not found. Run tools/create-keystore.sh first."; exit 1; }

# Read a property without echoing it. \r is stripped so CRLF files still work
# (java.util.Properties also ignores it).
get_prop() {
    grep -m1 -E "^$1=" "$PROPERTIES" | cut -d= -f2- | tr -d '\r'
}

STORE_PASS="$(get_prop storePassword)"
KEY_PASS="$(get_prop keyPassword)"
ALIAS="$(get_prop keyAlias)"
STORE_FILE_REL="$(get_prop storeFile)"

if [ -z "$STORE_PASS" ] || [ "$STORE_PASS" = "CHANGE_ME" ]; then
    echo "ERROR: storePassword in keystore.properties is still the placeholder."
    echo "       Put your real keystore password there (line 16) and run this again."
    exit 1
fi
if [ -z "$KEY_PASS" ] || [ "$KEY_PASS" = "CHANGE_ME" ]; then
    echo "NOTE: keyPassword is the placeholder — using the keystore password for the key too."
    KEY_PASS="$STORE_PASS"
fi
if [ -z "$ALIAS" ] || [ "$ALIAS" = "CHANGE_ME" ]; then ALIAS="rina-route"; fi
if [ -z "$STORE_FILE_REL" ] || [ "$STORE_FILE_REL" = "CHANGE_ME" ]; then
    STORE_FILE_REL="rina-route-release.jks"
fi

case "$STORE_FILE_REL" in
    /*) KEYSTORE="$STORE_FILE_REL" ;;
    *)  KEYSTORE="$PROJECT_DIR/$STORE_FILE_REL" ;;
esac

if [ -f "$KEYSTORE" ]; then
    echo "ERROR: $KEYSTORE already exists."
    echo "       Never overwrite a release keystore — you would no longer be able to"
    echo "       update the app on devices that have the current build installed."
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

echo "==> Creating keystore from keystore.properties"
echo "    keystore : $KEYSTORE"
echo "    alias    : $ALIAS"
echo "    cert     : CN=$CN, O=$ORG, L=$CITY, C=$COUNTRY"
echo "    validity : 10000 days (~27 years)"
echo

export RR_STORE_PASS="$STORE_PASS"
export RR_KEY_PASS="$KEY_PASS"
keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storetype JKS \
    -alias "$ALIAS" \
    -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=$CN, O=$ORG, L=$CITY, C=$COUNTRY" \
    -storepass:env RR_STORE_PASS \
    -keypass:env RR_KEY_PASS
unset RR_STORE_PASS RR_KEY_PASS

# Verify the keystore opens with the same password Gradle will use.
echo
echo "==> Verifying keystore..."
export RR_STORE_PASS="$STORE_PASS"
keytool -list -keystore "$KEYSTORE" -alias "$ALIAS" -storepass:env RR_STORE_PASS >/dev/null 2>&1 \
    || { echo "ERROR: keystore could not be opened with the password from keystore.properties."; exit 1; }
keytool -list -keystore "$KEYSTORE" -alias "$ALIAS" -storepass:env RR_STORE_PASS 2>/dev/null | head -4
unset RR_STORE_PASS

chmod 600 "$KEYSTORE"
echo
echo "==> Keystore created: $KEYSTORE"
echo "Next: ./tools/build-release.sh"
echo "Back the keystore up outside the repo — it is the only key that can sign this app."
