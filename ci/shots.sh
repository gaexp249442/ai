#!/usr/bin/env bash
# Installs the APK on an emulator and walks the main screens, saving screenshots to out/shots.
set -x
S=out/shots; mkdir -p $S
export ANDROID_AVD_HOME="$HOME/avd"; mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
IMG="system-images;android-34;google_apis;x86_64"
yes | sdkmanager --install "$IMG" emulator platform-tools >/dev/null 2>&1
echo no | avdmanager create avd -n t -k "$IMG" -d pixel_6 --force
emulator -avd t -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot -camera-back none >out/emulator.log 2>&1 &
timeout 180 adb wait-for-device || { tail -40 out/emulator.log; exit 1; }
for i in $(seq 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 3; done
timeout 20 adb root; sleep 4; timeout 60 adb wait-for-device
adb shell "setprop persist.sys.locale zh-Hant-TW; stop; start"; sleep 25
for i in $(seq 40); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 3; done
keytool -genkeypair -keystore /tmp/k.jks -storepass android -keypass android -alias a -dname CN=ci -keyalg RSA -validity 100
APK=$(ls apk/*.apk out/*.apk 2>/dev/null | head -1)
"$ANDROID_HOME/build-tools/35.0.0/apksigner" sign --ks /tmp/k.jks --ks-pass pass:android --out /tmp/t.apk "$APK"
adb shell settings put global hide_error_dialogs 1
timeout 120 adb install -r /tmp/t.apk
PKG=$("$ANDROID_HOME/build-tools/35.0.0/aapt2" dump packagename /tmp/t.apk)
timeout 540 python3 -u ci/walk.py "$PKG" "$S"
adb logcat -d | grep -E "AndroidRuntime|FATAL|$PKG" | tail -200 > out/logcat.txt
