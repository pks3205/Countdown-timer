#!/usr/bin/env bash
# Builds TimerWidget.apk from this folder using a local Android toolchain.
# Toolchain paths are configurable via env vars (defaults point to /tmp/android-build).
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"

JDK="${JDK:-/tmp/android-build/jdk-17.0.20.1+1}"
BT="${BT:-/tmp/android-build/build-tools-tmp/android-14}"
PLATFORM_ANDROID_JAR="${ANDROID_JAR:-/tmp/android-build/platform-tmp/android-34/android.jar}"

OUT="$HERE/dist"
WORK="$HERE/.build"
mkdir -p "$OUT" "$WORK"

echo "==> 1/6 Compile resources (aapt2)"
rm -f "$WORK/res.zip"
"$BT/aapt2" compile --dir "$HERE/res" -o "$WORK/res.zip"

echo "==> 2/6 Link base APK (aapt2)"
rm -f "$WORK/base.apk"
"$BT/aapt2" link \
    -I "$PLATFORM_ANDROID_JAR" \
    --manifest "$HERE/AndroidManifest.xml" \
    -A "$HERE/assets" \
    -o "$WORK/base.apk" \
    "$WORK/res.zip"

echo "==> 3/6 Compile Java (javac)"
rm -rf "$WORK/classes"
mkdir -p "$WORK/classes"
"$JDK/bin/javac" -encoding UTF-8 -cp "$PLATFORM_ANDROID_JAR" -d "$WORK/classes" \
    "$HERE"/src/com/timerwidget/*.java

echo "==> 4/6 Convert to dex (d8)"
rm -f "$WORK/classes.dex"
"$JDK/bin/java" -Xmx1g -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
    --output "$WORK" --lib "$PLATFORM_ANDROID_JAR" \
    "$WORK"/classes/com/timerwidget/*.class

echo "==> 5/6 Add dex + zipalign"
rm -f "$WORK/unsigned.apk" "$WORK/aligned.apk"
cp "$WORK/base.apk" "$WORK/unsigned.apk"
( cd "$WORK" && zip -q -0 unsigned.apk classes.dex )
"$BT/zipalign" -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"

echo "==> 6/6 Sign (apksigner)"
KS="$WORK/debug.keystore"
if [ ! -f "$KS" ]; then
    "$JDK/bin/keytool" -genkeypair -v -keystore "$KS" \
        -alias timerwidget -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass android -keypass android \
        -dname "CN=Timer Widget, OU=Dev, O=Dev, L=Dev, ST=Dev, C=IN"
fi
"$JDK/bin/java" -jar "$BT/lib/apksigner.jar" \
    sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/TimerWidget.apk" "$WORK/aligned.apk"

"$JDK/bin/java" -jar "$BT/lib/apksigner.jar" \
    verify --print-certs "$OUT/TimerWidget.apk"

echo ""
echo "DONE: $OUT/TimerWidget.apk"
