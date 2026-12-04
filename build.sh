#!/bin/bash
# Build the Mini Notes APK on-device: aapt2 + javac + d8 + apksigner.
# Output: build/MiniNotes.apk (debug-signed)
set -eu

PROJECT_DIR=$(cd "$(dirname "$0")" && pwd)
OUT_DIR="${OUT_DIR:-$PROJECT_DIR/build}"
SCRATCH="${HARNESS_SCRATCH:-/data/user/0/com.androidharness.app/files/.harness-scratch}"

ANDROID_JAR="${ANDROID_JAR:-$HOME/android-sdk/platforms/android-35/android.jar}"
[ -f "$ANDROID_JAR" ] || { echo "error: android.jar not found: $ANDROID_JAR" >&2; exit 1; }

MIN_SDK=26
TARGET_SDK=35
VERSION_CODE=1
VERSION_NAME=1.0
PACKAGE=com.konprostart.mininotes

KEYSTORE="$HOME/.android/debug.keystore"
KS_ALIAS=androiddebugkey
export KS_PASS=android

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

echo "APK: $OUT"
echo "Package: $PACKAGE"
