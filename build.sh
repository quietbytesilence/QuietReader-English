#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Specify the Android 35 SDK android.jar path}"
: "${BUILD_TOOLS:?Specify the Android SDK Build Tools directory (34+)}"
: "${KEYSTORE:=signing-key.jks}"
: "${KEY_ALIAS:=quietreader}"
: "${KEY_PASSWORD:=}"
if [[ -z "$KEY_PASSWORD" ]]; then
  read -r -s -p "Signing key password: " KEY_PASSWORD
  echo
fi
[[ -n "$KEY_PASSWORD" ]] || { echo "A signing password is required." >&2; exit 1; }
: "${OUTPUT:=../QuietReader-English.apk}"
rm -rf build/classes build/dex
mkdir -p build/classes build/dex
src=(src/app/quietreader/*.java)
if [[ -n "${ECJ_JAR:-}" ]];then
  java -jar "$ECJ_JAR" -source 1.8 -target 1.8 -encoding UTF-8 -proc:none -nowarn -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -d build/classes "${src[@]}"
else
  javac -source 8 -target 8 -encoding UTF-8 -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -d build/classes "${src[@]}"
fi
rm -f build/resources.zip build/unsigned.apk build/aligned.apk
"$BUILD_TOOLS/aapt2" compile --dir res -o build/resources.zip
"$BUILD_TOOLS/aapt2" link -o build/unsigned.apk -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets build/resources.zip
mapfile -t classes < <(find build/classes -name '*.class')
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/dex "${classes[@]}"
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KEY_PASSWORD" -keypass "$KEY_PASSWORD" -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=QuietReader English Local Build" -storetype JKS -noprompt
fi
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass pass:"$KEY_PASSWORD" --key-pass pass:"$KEY_PASSWORD" --out "$OUTPUT" build/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose "$OUTPUT"
