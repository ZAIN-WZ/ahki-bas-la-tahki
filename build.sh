#!/usr/bin/env bash
# Requires JDK 17+ and Android SDK 35 (build-tools 35.0.0).
# Signing passwords are never stored in the repo:
#   export AHKI_KS_PASS="your-keystore-password"
#   export AHKI_KEY_PASS="your-key-password"   # optional, defaults to AHKI_KS_PASS
set -e
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/mnt/Data/android-sdk}}"
BT="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
AJ="${ANDROID_JAR:-$SDK/platforms/android-35/android.jar}"
cd "$(dirname "$0")"
KS="${AHKI_KS:-.keystore/ahki.jks}"
: "${AHKI_KS_PASS:?Set AHKI_KS_PASS before building}"
: "${AHKI_KEY_PASS:=$AHKI_KS_PASS}"
VERSION_CODE="${VERSION_CODE:-1}"
VERSION_NAME="${VERSION_NAME:-1.0}"
OUT="${OUT:-../احكي-بس-لا-تحكي.apk}"
rm -rf build/res.zip build/base.apk build/classes build/dex build/app.apk build/aligned.apk
mkdir -p build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip \
  -A assets --java gen --min-sdk-version 26 --target-sdk-version 35 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" --auto-add-overlay
find src gen -name '*.java' > build/sources.txt
javac --release 17 -encoding UTF-8 -cp "$AJ" -d build/classes @build/sources.txt
find build/classes -name '*.class' > build/classes.txt
$BT/d8 --release --lib "$AJ" --min-api 26 --output build/dex $(cat build/classes.txt)
cp build/base.apk build/app.apk
(cd build/dex && zip -q -j ../app.apk classes.dex)
$BT/zipalign -f -p 4 build/app.apk build/aligned.apk
mkdir -p .keystore
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -alias ahki -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass "$AHKI_KS_PASS" -keypass "$AHKI_KEY_PASS" \
  -dname "CN=Ahki Bas La Tahki, O=Ahki, C=PS" >/dev/null 2>&1
$BT/apksigner sign --ks "$KS" --ks-pass pass:"$AHKI_KS_PASS" --key-pass pass:"$AHKI_KEY_PASS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/aligned.apk
echo "APK: $OUT ($(du -h "$OUT" | cut -f1))"
