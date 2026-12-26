#!/bin/bash
# Builds launcher/build/mg-home.apk without Gradle. Needs a JDK (17 or newer), zip, and the Android SDK's
# build-tools and one platform. Set ANDROID_HOME, JAVA_HOME or FONT if yours live elsewhere.
set -euo pipefail; cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/opt/android-sdk}
[ -z "${JAVA_HOME:-}" ] || export PATH="$JAVA_HOME/bin:$PATH"
BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1); JAR=$(ls -d "$SDK"/platforms/*/android.jar | sort -V | tail -1)

# Fonts: JetBrains Mono, copied from this computer (not included in the repo)
FONT=${FONT:-/usr/share/fonts/TTF/JetBrainsMonoNerdFont}; mkdir -p assets
for w in Regular Bold; do
  [ -f "assets/${w,,}.ttf" ] || cp "$FONT-$w.ttf" "assets/${w,,}.ttf" || {
    echo "Put JetBrains Mono (or any font) at launcher/assets/${w,,}.ttf"; exit 1; }
done

# Your own signing key, made on the first build. Keep it: the TV refuses updates signed with another one.
PASS=${KEY_PASS:-mg-home}
[ -f signing.jks ] || keytool -genkeypair -keystore signing.jks -storepass "$PASS" -alias mg -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=MG Home" 2>/dev/null

rm -rf build/apk; mkdir -p build/apk/classes
"$BT/aapt2" compile --dir res -o build/apk/res.zip
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml -A assets -o build/apk/base.apk build/apk/res.zip
javac -nowarn -Xlint:-options -source 11 -target 11 -cp "$JAR" -d build/apk/classes src/tv/mg/home/*.java
"$BT/d8" --release --min-api 30 --lib "$JAR" --output build/apk build/apk/classes/tv/mg/home/*.class
(cd build/apk && zip -qj base.apk classes.dex)
"$BT/zipalign" -f 4 build/apk/base.apk build/apk/aligned.apk
"$BT/apksigner" sign --ks signing.jks --ks-pass "pass:$PASS" --out build/mg-home.apk build/apk/aligned.apk
"$BT/apksigner" verify build/mg-home.apk && ls -lh build/mg-home.apk
