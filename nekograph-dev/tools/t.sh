#!/bin/bash
# tools/t.sh <do> [a] [n]: command to the test receiver, prints its answer
A="/c/Android/Sdk/platform-tools/adb.exe -s ${ANDROID_SERIAL:-emulator-5580}"; export MSYS_NO_PATHCONV=1
$A logcat -c; $A shell "am broadcast -n app.nekograph.beta/org.nekograph.TestReceiver -a org.nekograph.TEST --es do '$1' --es a '$2' --ei n ${3:-0}" >/dev/null </dev/null; sleep ${W:-1}
$A logcat -d -s NekoTest:V AndroidRuntime:E </dev/null | grep -v '^-----' | cut -c32- | head -40
