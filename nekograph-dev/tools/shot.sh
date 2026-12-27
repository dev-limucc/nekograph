#!/bin/bash
# tools/shot.sh <name>: picture of the test phone -> shots/<name>.png
/c/Android/Sdk/platform-tools/adb.exe -s ${ANDROID_SERIAL:-emulator-5580} exec-out screencap -p </dev/null > "$(dirname "$0")/../shots/$1.png"
