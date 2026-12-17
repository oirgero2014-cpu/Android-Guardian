#!/bin/bash
set -euo pipefail
sdk="$ANDROID_HOME"
platform="$sdk/platforms/android-36/android.jar"
bt="$sdk/build-tools/36.0.0"
mkdir -p "$RUNNER_TEMP/player-dex"
classes="$RUNNER_TEMP/player-dex"
javac -source 8 -target 8 -classpath "$platform" -d "$classes" Player.java
"$bt/d8" --min-api 33 --lib "$platform" --output "$classes" "$classes"/org/androidguardian/fixture/*.class
"$bt/aapt2" link -I "$platform" --manifest AndroidManifest.xml -o "$classes/base.apk"
cd "$classes"
zip -q base.apk classes.dex
"$bt/zipalign" -f 4 base.apk player.apk
keytool -genkeypair -keystore test.jks -alias fixture -keyalg RSA -keysize 2048 -validity 2 -dname CN=Emulator -storepass android -keypass android
"$bt/apksigner" sign --ks test.jks --ks-pass pass:android player.apk
