#!/usr/bin/env bash
# Builds Track.apk. Run from anywhere: bash path/to/track/build.sh
set -euo pipefail
cd "$(dirname "$0")"
KEYSTORE="${KEYSTORE:-$HOME/oslock/debug.keystore}"

ANDROID_JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
DX_JAR=$(find /usr/share/java /usr/lib/android-sdk -name dx.jar 2>/dev/null | head -n1 || true)

[ -f "$ANDROID_JAR" ] || { echo "!! Missing $ANDROID_JAR -> sudo apt install android-sdk-platform-23"; exit 1; }
[ -n "$DX_JAR" ]      || { echo "!! dx.jar not found -> sudo apt install dalvik-exchange"; exit 1; }

rm -rf obj bin gen && mkdir -p obj bin gen

echo "== 1/6 aapt (R.java)"
aapt package -f -m -J gen -M AndroidManifest.xml -S res -I "$ANDROID_JAR"

echo "== 2/6 javac"
if ! javac -nowarn -source 1.8 -target 1.8 -bootclasspath "$ANDROID_JAR" -d obj \
  $(find src gen -name '*.java') 2> bin/javac.log; then
  grep -v "warning: \[options\]\|^Picked up" bin/javac.log; echo "!! compile failed"; exit 1
fi
ls obj/com/local/track/*.class >/dev/null

echo "== 3/6 dex"
java -jar "$DX_JAR" --dex --output=bin/classes.dex obj
ls -lh bin/classes.dex

echo "== 4/6 package"
aapt package -f -M AndroidManifest.xml -S res -I "$ANDROID_JAR" -F bin/unsigned.apk
( cd bin && aapt add unsigned.apk classes.dex >/dev/null )

echo "== 5/6 align"
zipalign -f 4 bin/unsigned.apk bin/aligned.apk

echo "== 6/6 sign"
if [ ! -f "$KEYSTORE" ]; then
  KEYSTORE="$(pwd)/debug.keystore"
  [ -f "$KEYSTORE" ] || keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi
apksigner sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out Track.apk bin/aligned.apk
apksigner verify Track.apk
ls -lh Track.apk
echo "OK: Track.apk built"
