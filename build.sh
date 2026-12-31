#!/usr/bin/env bash
# Builds aio.kiosk.demo without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Usage: ./build.sh [versionName] [versionCode]
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/android_sdk}"
BT="$SDK/build-tools/${BUILD_TOOLS:-35.0.0}"
JAR="$SDK/platforms/android-${PLATFORM:-35}/android.jar"
D8="$BT/d8"; [ -x "$D8" ] || D8="$SDK/cmdline-tools/latest/bin/d8"
VN="${1:-1.0.0}"; VC="${2:-1}"
KS="${KEYSTORE:-demo.keystore}"; KP="${KEYSTORE_PASS:-android}"

rm -rf build && mkdir -p build/gen build/classes build/dex build/assets
cp -r www build/assets/www

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$JAR" --manifest AndroidManifest.xml \
  -A build/assets --java build/gen --min-sdk-version 26 --target-sdk-version 35 \
  --version-code "$VC" --version-name "$VN" build/res.zip
javac -nowarn --release 11 -cp "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$D8" --lib "$JAR" --min-api 26 --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q -j ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass "$KP" -keypass "$KP" -alias demo \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=AIO Kiosk Demo" >/dev/null
fi
OUT="build/aio-kiosk-demo-$VN.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KP" --out "$OUT" build/aligned.apk
"$BT/apksigner" verify "$OUT"
echo "built $OUT"
