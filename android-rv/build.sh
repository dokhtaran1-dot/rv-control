#!/usr/bin/env bash
set -euo pipefail
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" ]]; then echo "Android SDK unavailable"; exit 1; fi
API=35; BT=35.0.0
if [[ ! -x "$SDK/build-tools/$BT/aapt2" || ! -f "$SDK/platforms/android-$API/android.jar" ]]; then
  sdkmanager --install "platforms;android-$API" "build-tools;$BT"
fi
BIN="$SDK/build-tools/$BT"; JAR="$SDK/platforms/android-$API/android.jar"
BUILD="$(mktemp -d)"; trap 'rm -rf "$BUILD"' EXIT
mkdir -p "$BUILD/assets" "$BUILD/classes" "$BUILD/dex" dist
cp index.html rv-modules.js mall-payroll.js mall-performance.js combined-payroll.js hr-control.js rollout.js rv-performance.js staff-private.js "$BUILD/assets/"
# Bundle the exact version of the existing QR dependency where available.
if curl -fsSL --connect-timeout 10 --max-time 30 https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js -o "$BUILD/assets/qrcode.min.js"; then
  sed -i 's#https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js#./qrcode.min.js#g' "$BUILD/assets/index.html"
else
  rm -f "$BUILD/assets/qrcode.min.js"
fi
"$BIN/aapt2" compile --dir android-rv/res -o "$BUILD/resources.zip"
"$BIN/aapt2" link -I "$JAR" --manifest android-rv/AndroidManifest.xml -A "$BUILD/assets" -o "$BUILD/unsigned.apk" "$BUILD/resources.zip"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$JAR" -d "$BUILD/classes" android-rv/src/com/sahand/rvcontrol2027/MainActivity.java
jar cf "$BUILD/classes.jar" -C "$BUILD/classes" .
"$BIN/d8" --lib "$JAR" --min-api 23 --output "$BUILD/dex" "$BUILD/classes.jar"
zip -q -j "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex"
"$BIN/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# Separate package, temporary test signing. No signing key is uploaded or committed.
keytool -genkeypair -keystore "$BUILD/test.jks" -storepass android -keypass android -alias rvtest -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=RV Control Test" -storetype JKS
"$BIN/apksigner" sign --ks "$BUILD/test.jks" --ks-key-alias rvtest --ks-pass pass:android --key-pass pass:android --out dist/RV-Control-2027.apk "$BUILD/aligned.apk"
"$BIN/apksigner" verify --verbose dist/RV-Control-2027.apk
"$BIN/aapt2" dump badging dist/RV-Control-2027.apk | grep -E 'package:|sdkVersion:|targetSdkVersion:|application-label:'
unzip -tq dist/RV-Control-2027.apk
sha256sum dist/RV-Control-2027.apk
