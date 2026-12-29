#!/usr/bin/env bash
# Builds build/RexsAdventure.apk (debug-signed unless KEYSTORE is set).
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/usr/lib/android-sdk}
JAR=${ANDROID_JAR:-$(find "$SDK/platforms" -name android.jar | sort -V | head -1)}
M=app/src/main; rm -rf build; mkdir -p build/obj
javac --release 8 -encoding utf8 -cp "$JAR" -d build/obj $M/java/com/mirex/rex/Main.java
if command -v dalvik-exchange >/dev/null; then dalvik-exchange --dex --output=build/classes.dex build/obj
else d8 --lib "$JAR" --min-api 21 --output build $(find build/obj -name '*.class'); fi
aapt package -f -M $M/AndroidManifest.xml -S $M/res -I "$JAR" --min-sdk-version 21 --target-sdk-version 34 -0 arsc -0 wav -F build/unsigned.apk
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
if [ -z "${KEYSTORE:-}" ]; then
  KEYSTORE=debug.keystore; export KS_PASS=android; ALIAS=debug
  [ -f $KEYSTORE ] || keytool -genkeypair -keystore $KEYSTORE -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Debug
fi
: "${KS_PASS:?set KS_PASS for your keystore}"
apksigner sign --ks "$KEYSTORE" --ks-key-alias "${ALIAS:-release}" --ks-pass env:KS_PASS --out build/RexsAdventure.apk build/aligned.apk
apksigner verify build/RexsAdventure.apk && echo "Built build/RexsAdventure.apk"
