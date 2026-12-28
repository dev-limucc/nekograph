# The finished phone build: what is in the file, then its first pages on the test phone, without a network. usage: final_test.sh <apk name>. Pictures: shots/final1..final4.
set -u; cd "$(dirname "$0")/.."; F=apk/$1.apk; P=app.nekograph; T=/c/Android/Sdk/build-tools/36.0.0
ADB=${ADB:-/c/Android/Sdk/platform-tools/adb.exe}; bad=0
ok() { if [ "$2" = "$3" ]; then echo "ok: $1"; else echo "FAIL $1: $2 instead of $3"; bad=1; fi; }
B=$($T/aapt2.exe dump badging $F 2>/dev/null)
ok "package" "$(echo "$B" | grep -oE "^package: name='[^']+'" | cut -d"'" -f2)" $P
ok "name" "$(echo "$B" | grep -oE "^application-label:'[^']+'" | cut -d"'" -f2)" Nekograph
prop() { grep "^$1=" app/gradle.properties | cut -d= -f2 | tr -d '\r '; }; N=$(grep -oE '^BUILD = [0-9]+' tools/patches/p171_start.py | cut -d' ' -f3)
ok "version" "$(echo "$B" | grep -oE "versionCode='[0-9]+' versionName='[^']+'")" "versionCode='$(($(prop APP_VERSION_CODE) * 1000 + N))' versionName='$(prop APP_VERSION_NAME)-$N'"
ok "processor" "$(echo "$B" | grep '^native-code' | tr -d "'" | cut -d' ' -f2-)" arm64-v8a
ok "not debuggable" "$(echo "$B" | grep -c debuggable)" 0
ok "no app for tests only, which a phone refuses" "$(echo "$B" | grep -c testOnly)" 0
ok "no test commands in the manifest" "$($T/aapt2.exe dump xmltree --file AndroidManifest.xml $F | grep -c 'nekograph.TestReceiver')" 0
ok "no test commands in the code" "$(python -c "import sys, zipfile; z = zipfile.ZipFile(sys.argv[1]); print(sum(b'org/nekograph/TestReceiver' in z.read(n) for n in z.namelist() if n.endswith('.dex')))" $F)" 0
echo "$B" | grep -oE "versionCode='[0-9]+' versionName='[^']+'|^(sdkVersion|minSdkVersion|targetSdkVersion):'[0-9]+'" | tr '\n' ' '; stat -c %s $F | awk '{printf "%.1f MB\n", $1/1048576}'
java -jar C:/Android/Sdk/build-tools/36.0.0/lib/apksigner.jar verify --print-certs $F 2>/dev/null | grep -iE 'DN:|SHA-256 digest' | head -2 | cut -c1-140
python tools/check_clean.py $F | tail -1
[ "$($ADB get-state 2>/dev/null | tr -d '\r')" = device ] || { echo "NO PHONE for the second half"; exit 3; }
shell() { $ADB shell "$@" </dev/null; }
finish() { shell "cmd statusbar disable-for-setup false; cmd uimode night no; pkill -9 -f commands.monkey; am force-stop $P; cmd connectivity airplane-mode disable" >/dev/null 2>&1; }
trap finish EXIT
timeout 90 $ADB install -r $F </dev/null 2>&1 | tail -1; shell pm clear $P >/dev/null; shell cmd connectivity airplane-mode enable; $ADB logcat -c -b all </dev/null
up() { shell am start -W -n $P/org.telegram.messenger.DefaultIcon | grep -E 'Status|TotalTime' | tr '\n' ' '; sleep 3; bash tools/shot.sh $1; }
alive() { [ -n "$(shell pidof $P)" ] && ! $ADB logcat -d -b crash </dev/null | grep -q "Process: $P" && echo "ok: $1" || { echo "FAIL $1"; $ADB logcat -d -b crash </dev/null | grep -aE 'FATAL|Exception|at ' | cut -c1-170 | head -14; bad=1; }; }
up final1; alive "starts"; shell input tap 540 2040; sleep 2.5; bash tools/shot.sh final2; alive "login page"
shell cmd uimode night yes; sleep 1; shell am force-stop $P; up final3; alive "starts, dark"; shell input tap 540 2040; sleep 2.5; bash tools/shot.sh final4; alive "login page, dark"
shell cmd statusbar disable-for-setup true; shell "timeout 30 monkey -p $P -s 11 --throttle 60 --pct-syskeys 0 --pct-appswitch 2 -v 2000" 2>/dev/null | grep -cE 'CRASH|NOT RESPONDING' | sed 's/^0$/ok: random fingers on the first pages/; t; s/^/FAIL crashes: /'; alive "after random fingers"
[ $bad = 0 ] && echo "FINAL OK" || echo "FINAL NOT OK"
