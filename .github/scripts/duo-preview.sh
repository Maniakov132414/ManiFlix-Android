#!/usr/bin/env bash
set -eu
mkdir -p previews
app=bond.maniakov.maniflix
adb install -r "$(find app/build/outputs/apk/mobile/debug -name '*x86_64*.apk' | head -1)"
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0
adb shell wm density 400
adb shell input keyevent 82
capture() {
  sleep "$2"
  adb exec-out screencap -p > "previews/$1.png"
  adb shell pidof "$app" || { adb logcat -d -s AndroidRuntime:E; exit 1; }
  adb shell uiautomator dump /sdcard/tree.xml && adb pull /sdcard/tree.xml "previews/$1.xml" || true
}
adb shell wm size 2784x1800
adb shell am start -S -W -n "$app/.MainActivity" --ez previewFold true -a android.intent.action.VIEW -d maniflix://movie/dam-cuoi-dom-dom
capture Duo 20
adb shell wm size 1800x2784
capture Tabletop 10
adb shell wm size 1350x1800
capture Phone 8

adb shell am force-stop "$app"
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p "$app" --ez previewFold true --ez previewMusic true
capture Music 14

adb logcat -d -s chromium:E | tail -n 12
grep -q 'android.webkit.WebView' previews/Music.xml
