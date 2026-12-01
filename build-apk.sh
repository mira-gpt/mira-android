#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"

platform_jar=${MIRA_ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
dex_builder=${MIRA_ANDROID_DX:-/usr/lib/android-sdk/build-tools/debian/dx}
debug_keystore=${MIRA_ANDROID_KEYSTORE:-"$HOME/.android/mira-android-debug.jks"}
umask 077
mkdir -p build "$(dirname -- "$debug_keystore")"
build_tmp=$(mktemp -d -- "$PWD/build/pilot.XXXXXX")
trap 'rm -r -- "$build_tmp"' EXIT

if [[ ! -e "$debug_keystore" ]]; then
    keytool -genkeypair -keystore "$debug_keystore" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Mira Android Debug'
fi

src=app/src/main
mkdir "$build_tmp/classes"
javac --release 8 -encoding UTF-8 -cp "$platform_jar" -d "$build_tmp/classes" \
    "$src"/java/org/miragpt/android/*.java
"$dex_builder" --dex --output="$build_tmp/classes.dex" "$build_tmp/classes"
aapt package -f -M "$src/AndroidManifest.xml" -I "$platform_jar" -F "$build_tmp/unsigned.apk"
zip -q -j "$build_tmp/unsigned.apk" "$build_tmp/classes.dex"
zipalign -f 4 "$build_tmp/unsigned.apk" "$build_tmp/aligned.apk"
apksigner sign --ks "$debug_keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --v4-signing-enabled false \
    --out "$build_tmp/Mira-debug.apk" "$build_tmp/aligned.apk"
apksigner verify "$build_tmp/Mira-debug.apk"
mv -f -- "$build_tmp/Mira-debug.apk" "$PWD/build/Mira-debug.apk"
printf '%s\n' "$PWD/build/Mira-debug.apk"
