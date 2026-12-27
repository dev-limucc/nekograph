#!/bin/bash
# Fast build. Usage: tools/build.sh [test|phone|lean]   test = x86_64 debug for the emulator, phone = arm64 minified build, lean = the phone build for the emulator with the test commands
# One build at a time (lock). Warm daemon + build cache; the native part is rebuilt only when jni changes.
unset MSYS_NO_PATHCONV  # gradlew needs Git Bash path conversion
cd /c/dev/tg-next/app || exit 1
export JAVA_HOME="/c/Program Files/Microsoft/jdk-17.0.19.10-hotspot"
# the helper of the builds keeps 5 GB that the phones need
[ "$1" = stop ] && { ./gradlew --stop 2>&1 | tail -1; exit; }
mkdir ../logs/.lock 2>/dev/null || { echo "another build is running (logs/.lock)"; exit 9; }
trap 'rmdir /c/dev/tg-next/logs/.lock' EXIT
[ "$1" = lean ] && (cd .. && python tools/lean_rules.py)
case "${1:-test}" in
  test)  abi=x86_64;    task=:TMessagesProj_AppStandalone:assembleAfatDebug;;
  phone) abi=arm64-v8a; task=:TMessagesProj_AppStandalone:assembleAfatStandalone;;
  lean)  abi=x86_64;    task=":TMessagesProj_AppStandalone:assembleAfatStandalone -PnekoLean";;
  *) echo "test, phone or lean"; exit 2;;
esac
# The compiler and the emulator together need about 12 GB; with less, Windows kills the emulator and javac fails half way.
free=$(powershell -NoProfile -Command "[int]((Get-CimInstance Win32_OperatingSystem).FreeVirtualMemory/1MB)" | tr -d '\r')
echo "memory that can still be used: $free GB"; [ "${free:-0}" -ge "${NEED:-6}" ] || { echo "NOT ENOUGH MEMORY for a build"; exit 8; }
log=../logs/build-${1:-test}.log; s=$(date +%s)
# naming the processor makes it an app for tests, which a phone refuses when the file is tapped
./gradlew $task -Pandroid.injected.build.abi=$abi -Pandroid.injected.testOnly=false --build-cache --console=plain > $log 2>&1; rc=$?
echo "exit $rc in $(( $(date +%s)-s ))s"
if [ $rc -ne 0 ]; then grep -nE 'error:|FAILED|went wrong|ninja: error|undefined' $log | head -25; fi
find TMessagesProj_AppStandalone/build -name '*.apk' -newermt "@$s" -printf '%TH:%TM %s %p\n'
exit $rc
