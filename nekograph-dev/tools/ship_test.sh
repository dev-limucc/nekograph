# Build the test app, install it, open the queue page and test it. Usage: [BUILD=0] tools/ship_test.sh <name>. BUILD=0 tests the APK that is there. Stops at a build error or a crash.
set -u; cd "$(dirname "$0")/.."; P=app.nekograph.beta; N=$1
ADB=${ADB:-/c/Android/Sdk/platform-tools/adb.exe}; export ADB
[ "$($ADB get-state 2>/dev/null | tr -d '\r')" = device ] || { echo "NO PHONE: $ADB"; exit 3; }
crash() { $ADB logcat -d -b crash </dev/null | grep -aE 'FATAL|Exception|at org\.' | cut -c1-170 | head -${1:-12}; }
alive() { [ -z "$(crash 1)" ] && [ -n "$($ADB shell pidof $P </dev/null)" ] || { echo "CRASHED: $1"; crash; exit 2; }; }
if [ "${BUILD:-1}" = 1 ]; then
bash tools/build.sh test > logs/build-test.log 2>&1
grep -nE 'error:' -A3 logs/build-test.log | head -40; grep -E '^BUILD' logs/build-test.log
grep -q 'BUILD SUCCESSFUL' logs/build-test.log || exit 1
cp app/TMessagesProj_AppStandalone/build/intermediates/apk/afat/debug/app.apk apk/$N.apk
fi
[ -f "apk/$N.apk" ] || { echo "NO APK: $N"; exit 1; }
timeout 90 $ADB install -r -t -g "C:/dev/tg-next/apk/$N.apk" </dev/null > logs/install.log 2>&1; tail -1 logs/install.log; grep -q Success logs/install.log || { echo "NOT INSTALLED"; exit 1; }; $ADB shell sync </dev/null
$ADB logcat -c -b all </dev/null; $ADB shell am force-stop $P </dev/null; $ADB shell am start -W -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep Status; sleep 4; alive start
bash tools/t.sh home; bash tools/t.sh files x 6; sleep 1; W=2.5 bash tools/t.sh page qpage; sleep 1; alive "queue page"
$ADB logcat -c -b main </dev/null; sleep 2; echo "rebuilds in 2 s: $($ADB logcat -d -b main </dev/null | grep -ac 'notify data set changed')"
bash tools/shot.sh x1
$ADB shell input swipe 420 1777 421 1777 800 </dev/null; sleep 1.2; bash tools/shot.sh x2; alive selecting
GAP=0.6 timeout 40 python tools/taps.py 30,1500,130,2160 700,1613 470,1613 470,1613 420,1777 420,1777 700,1960 560,1950 330,1950
bash tools/shot.sh x3; alive taps
ui() { $ADB shell uiautomator dump /sdcard/u.xml </dev/null >/dev/null 2>&1; $ADB shell cat /sdcard/u.xml </dev/null; }
bar() { ui | grep -oE 'text="(Click to start|[0-9] of [0-9])' | cut -c7-20; }
bash tools/t.sh page qpage >/dev/null; sleep 2
$ADB shell input swipe 420 1777 421 1777 800 </dev/null; sleep 1;
$ADB shell input tap 700 1613 </dev/null; sleep .4; $ADB shell input tap 700 1960 </dev/null; sleep .4; $ADB shell input tap 700 1777 </dev/null; sleep .8
$ADB shell input tap 657 210 </dev/null; sleep 1.2; bash tools/shot.sh x4; alive "select between"
$ADB shell input keyevent 4 </dev/null; sleep 1.2; a=$(bar); $ADB shell input tap 895 210 </dev/null; sleep 1.8; $ADB shell input keyevent 4 </dev/null; sleep 1.5
$ADB shell input tap 120 2230 </dev/null; sleep 1; b=$(bar); [ "$a" != "$b" ] && echo "first tap after coming back: ok" || echo "first tap after coming back: LOST ($a)"
$ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 2.5; bash tools/shot.sh x5; $ADB shell cmd uimode night no </dev/null >/dev/null; sleep 1; alive dark; echo ALIVE
