#!/usr/bin/env bash
# Builds build/neocolorfix.apk with plain SDK tools (no Gradle). Works on macOS and Linux.
# Signs with KEYSTORE / KEYSTORE_PASSWORD (alias "release") if set, otherwise with the Android debug key.
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}
BT=${BUILD_TOOLS:-$(ls -d "$SDK"/build-tools/[0-9]* | sort -V | tail -1)}
PLATFORM=${PLATFORM:-$(ls -d "$SDK"/platforms/android-[0-9]* | sort -V | tail -1)}/android.jar
STUDIO="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
if [ -z "${JAVA_HOME:-}" ] && [ -d "$STUDIO" ]; then JAVA_HOME=$STUDIO; fi
if [ -n "${JAVA_HOME:-}" ]; then export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"; fi
OUT=build; rm -rf "$OUT"; mkdir -p "$OUT/classes"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -I "$PLATFORM" --manifest AndroidManifest.xml "$OUT/res.zip" -o "$OUT/app.apk"
find src -name '*.java' -print0 | xargs -0 javac -nowarn -source 11 -target 11 -classpath "$PLATFORM" -d "$OUT/classes"
find "$OUT/classes" -name '*.class' -print0 | xargs -0 "$BT/d8" --min-api 29 --lib "$PLATFORM" --output "$OUT"
(cd "$OUT" && zip -q app.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/app.apk" "$OUT/aligned.apk"
if [ -n "${KEYSTORE:-}" ]; then
  : "${KEYSTORE_PASSWORD:?set KEYSTORE_PASSWORD}"; export KEYSTORE_PASSWORD
  ALIAS=release; PASS=env:KEYSTORE_PASSWORD
else
  KEYSTORE=$HOME/.android/debug.keystore; ALIAS=androiddebugkey; PASS=pass:android
  if [ ! -f "$KEYSTORE" ]; then
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android -alias $ALIAS -keyalg RSA -validity 10000 -dname "CN=Android Debug"
  fi
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias $ALIAS --ks-pass "$PASS" --out "$OUT/neocolorfix.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/neocolorfix.apk" | grep "certificate DN"
echo "built $OUT/neocolorfix.apk"
