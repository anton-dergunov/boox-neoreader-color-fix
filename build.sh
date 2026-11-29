#!/bin/zsh
# Builds neocolorfix.apk with plain SDK tools. Usage: ./build.sh
set -e
cd "${0:A:h}"
SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}
BT=$(ls -d $SDK/build-tools/* | sort -V | tail -1)
PLATFORM=$(ls -d $SDK/platforms/* | sort -V | tail -1)/android.jar
JAVAC=/Applications/Android\ Studio.app/Contents/jbr/Contents/Home/bin/javac
OUT=build; rm -rf $OUT; mkdir -p $OUT/classes
"$BT/aapt2" compile --dir res -o $OUT/res.zip
"$BT/aapt2" link -I $PLATFORM --manifest AndroidManifest.xml $OUT/res.zip -o $OUT/app.apk
"$JAVAC" -nowarn -source 11 -target 11 -classpath $PLATFORM -d $OUT/classes src/com/anton/neocolorfix/*.java
"$BT/d8" --min-api 28 --lib $PLATFORM --output $OUT $OUT/classes/com/anton/neocolorfix/*.class
(cd $OUT && zip -q app.apk classes.dex)
"$BT/zipalign" -f 4 $OUT/app.apk $OUT/aligned.apk
KEY=$HOME/.android/debug.keystore
[ -f $KEY ] || keytool -genkeypair -keystore $KEY -storepass android -keypass android -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug"
"$BT/apksigner" sign --ks $KEY --ks-pass pass:android --key-pass pass:android --out $OUT/neocolorfix.apk $OUT/aligned.apk
"$BT/apksigner" verify $OUT/neocolorfix.apk && ls -la $OUT/neocolorfix.apk
