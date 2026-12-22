#!/bin/bash
# Starts the app on an emulator, searches once, and fails if the app crashed.
set -e
mkdir -p screens
adb install android/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n ru.openru.search/.MainActivity
sleep 8
adb exec-out screencap -p > screens/1-home.png
# open a page from an outside link
adb shell am start -W -a android.intent.action.VIEW -d https://example.com ru.openru.search
sleep 8
adb exec-out screencap -p > screens/2-page.png
adb logcat -d -b crash > screens/crash.txt
cat screens/crash.txt
test ! -s screens/crash.txt
adb shell uiautomator dump /sdcard/ui.xml
adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -o 'text="[^"]\+"' | head -30
