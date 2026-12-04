#!/bin/bash
# Build the Mini Notes APK on-device: aapt2 + javac + d8 + apksigner.
# Output: build/MiniNotes.apk (debug-signed)
#
# Usage:
#   bash build.sh           # build with the versionCode stored in .version
#   bash build.sh --bump    # raise versionCode by 1, save it, then build
#
# The versionCode lives in .version (one integer next to this script) so every
# release is higher than the previous one and installs as an update. Before an
# APK is accepted it is checked against the certificate the app already has, so
# an accidental key change can never produce an un-installable update.
set -eu

PROJECT_DIR=$(cd "$(dirname "$0")" && pwd)
OUT_DIR="${OUT_DIR:-$PROJECT_DIR/build}"
SCRATCH="${HARNESS_SCRATCH:-/data/user/0/com.androidharness.app/files/.harness-scratch}"

ANDROID_JAR="${ANDROID_JAR:-$HOME/android-sdk/platforms/android-35/android.jar}"
[ -f "$ANDROID_JAR" ] || { echo "error: android.jar not found: $ANDROID_JAR" >&2; exit 1; }

MIN_SDK=26
TARGET_SDK=35
VERSION_FILE="$PROJECT_DIR/.version"
PACKAGE=com.konprostart.mininotes

KEYSTORE="$HOME/.android/debug.keystore"
KS_ALIAS=androiddebugkey
export KS_PASS=android

# --- versionCode -------------------------------------------------------------
# SHA-256 of the signing certificate the installed app already has. An update is
# only installable when the new APK carries exactly this certificate.
EXPECTED_CERT_SHA256=B129CBF34403D780B24B6583FFF6ED289B4D4D1DC497727B3083BE44201933C8

BUMP=0
for arg in "$@"; do
    case "$arg" in
        --bump) BUMP=1 ;;
        -h|--help) sed -n '2,11p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "unknown argument: $arg" >&2; exit 2 ;;
    esac
done

[ -f "$VERSION_FILE" ] || echo 1 > "$VERSION_FILE"
CURRENT_CODE=$(tr -dc '0-9' < "$VERSION_FILE")
[ -n "$CURRENT_CODE" ] || { echo "error: .version does not contain a number" >&2; exit 1; }

if [ "$BUMP" -eq 1 ]; then
    CURRENT_CODE=$((CURRENT_CODE + 1))
    echo "$CURRENT_CODE" > "$VERSION_FILE"
fi

VERSION_CODE=${VERSION_CODE:-$CURRENT_CODE}
VERSION_NAME=${VERSION_NAME:-1.$VERSION_CODE}

WORK="$SCRATCH/build-mininotes"
rm -rf "$WORK"
mkdir -p "$WORK/classes" "$WORK/dex" "$WORK/gen" "$OUT_DIR"

cd "$PROJECT_DIR"

# 1. compile resources
aapt2 compile --dir res -o "$WORK/res.zip"

# 2. link -> base apk with resources + manifest
aapt2 link -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    --java "$WORK/gen" \
    --min-sdk-version "$MIN_SDK" \
    --target-sdk-version "$TARGET_SDK" \
    --version-code "$VERSION_CODE" \
    --version-name "$VERSION_NAME" \
    -o "$WORK/base.apk" \
    "$WORK/res.zip"

# 3. compile java
find src "$WORK/gen" -name '*.java' > "$WORK/sources.txt"
javac -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -Xlint:-options \
    -d "$WORK/classes" @"$WORK/sources.txt"

# 4. dex
jar cf "$WORK/classes.jar" -C "$WORK/classes" .
d8 --min-api "$MIN_SDK" --lib "$ANDROID_JAR" --output "$WORK/dex" "$WORK/classes.jar"

# 5. merge dex into the apk (appending keeps resources.arsc stored + aligned)
cp "$WORK/base.apk" "$WORK/unsigned.apk"
for dex in "$WORK"/dex/classes*.dex; do
    jar --update --file "$WORK/unsigned.apk" -C "$WORK/dex" "$(basename "$dex")"
done

# 6. debug keystore
if [ ! -f "$KEYSTORE" ]; then
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KS_PASS" \
        -alias "$KS_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US"
fi

# 7. sign + verify
OUT="$OUT_DIR/MiniNotes.apk"
apksigner sign --ks "$KEYSTORE" --ks-key-alias "$KS_ALIAS" \
    --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "$OUT" "$WORK/unsigned.apk"
apksigner verify --verbose "$OUT"

# 8. certificate guard: refuse an APK that users could not install as an update
ACTUAL_CERT_SHA256=$(apksigner verify --print-certs "$OUT" \
    | sed -n 's/^.*certificate SHA-256 digest: //p' | head -n 1 | tr 'a-f' 'A-F')
if [ "$ACTUAL_CERT_SHA256" != "$EXPECTED_CERT_SHA256" ]; then
    echo "error: APK is signed with a DIFFERENT certificate" >&2
    echo "  expected: $EXPECTED_CERT_SHA256" >&2
    echo "  actual  : ${ACTUAL_CERT_SHA256:-<none>}" >&2
    echo "  This APK could not be installed over the existing app." >&2
    rm -f "$OUT"
    exit 1
fi

echo "APK: $OUT"
echo "Package: $PACKAGE"
echo "versionCode: $VERSION_CODE  versionName: $VERSION_NAME"
echo "Certificate: $ACTUAL_CERT_SHA256 (matches)"
