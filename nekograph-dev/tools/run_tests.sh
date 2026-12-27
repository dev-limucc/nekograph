# tools/run_tests.sh <apk name> <test>...: runs the tests one after another on the one phone.
# LOGS=1: also what the app caught and kept to itself, even in the phone build; read it with tools/hidden_errors.py.
# NET=1: after each test, how many packets of the app went to others than Telegram; see tools/net_test.sh.
# A test is stopped after 240 s (three phones at once are slow), or after the n seconds of a line "# LIMIT n" in it.
# PHONE=2, PHONE=3: on the second or third phone. TAKEN=<folder>: another run has the same list, a test belongs to the run that comes to it first; see tools/run_two.sh.
# a+b: these two on the same phone, one after the other.
# If the phone dies, it is started again, the APK is installed again (an unflushed install is lost) and the test is repeated once.
cd "$(dirname "$0")/..";
[ -d logs/.lock ] && { echo "a build is running, no test started"; exit 9; }
export PHONE=${PHONE:-1}; ANDROID_SERIAL=emulator-$(case $PHONE in 2) echo 5582;; 3) echo 5586;; *) echo 5580;; esac); export ANDROID_SERIAL; L=logs/.tests$PHONE
kill -0 "$(cat $L/pid 2>/dev/null)" 2>/dev/null && { echo "tests are running already (bash tools/stop_tests.sh stops them)"; exit 9; }
mkdir -p $L; echo $$ > $L/pid; trap 'rm -rf $L' EXIT
export ADB=/c/Android/Sdk/platform-tools/adb.exe; apk=$1; shift; fresh=
up() { local i; for i in 1 2 3; do [ "$(timeout 5 $ADB get-state 2>/dev/null | tr -d '\r')" = device ] && return 0; sleep 1; done; return 1; }
# a fresh app opens and is still there after some seconds
opens() { local p=app.nekograph.beta; $ADB shell pm clear $p </dev/null >/dev/null; $ADB shell monkey -p $p -c android.intent.category.LAUNCHER 1 </dev/null >/dev/null 2>&1; sleep 6; [ -n "$($ADB shell pidof $p </dev/null | tr -d '\r')" ]; }
phone() {
  up || { fresh=; timeout 230 bash tools/emu.sh start 2>&1 | tail -1; }
  [ -n "$fresh" ] && return
  timeout 60 $ADB install -r -t apk/$apk.apk 2>&1 | tail -1; $ADB shell sync </dev/null; fresh=1
  [ -z "${LOGS:-}" ] || { $ADB root </dev/null >/dev/null 2>&1; sleep 2; timeout 20 $ADB wait-for-device </dev/null; }
  opens || { echo "THE APP DOES NOT START"; $ADB shell dumpsys dropbox --print data_app_crash </dev/null 2>/dev/null | tr -d '\r' | grep -v api_ | grep -A12 '^Process: app.nekograph' | tail -13 | cut -c1-200; exit 8; }
  [ -z "${NET:-}" ] || bash tools/net_test.sh on
}
one() {
  local t=$1 try pid died s limit reader
  for try in 1 2; do
    phone
    [ -z "${LOGS:-}" ] || { rm -f logs/err-$t.txt; (while :; do timeout 125 $ADB logcat -v brief -s System.err:V </dev/null; sleep .3; done >> logs/err-$t.txt 2>/dev/null) & reader=$!; }
    bash tools/${t}_test.sh > logs/t-$t.log 2>&1 & pid=$!; died=; s=$SECONDS
    limit=$(grep -oE '^# LIMIT [0-9]+' tools/${t}_test.sh | cut -d' ' -f3)
    while kill -0 $pid 2>/dev/null; do sleep 2; up || { died=1; kill $pid; break; }; [ $((SECONDS - s)) -gt ${limit:-240} ] && { echo "TOO SLOW"; kill $pid; break; }; done
    [ -z "${LOGS:-}" ] || kill $reader 2>/dev/null
    [ -z "${NET:-}" ] || [ -n "$died" ] || bash tools/net_test.sh read >> logs/t-$t.log
    [ -z "$died" ] && break; echo "phone died in $t, try $try"
  done
  echo "== $t ($((SECONDS - s))s, phone $PHONE, $(date +%T))${died:+ NOT VALID}"; cut -c1-600 logs/t-$t.log
}
[ -n "${TAKEN:-}" ] || for t in $(echo "$@" | tr + ' '); do rm -f logs/t-$t.log; done
for group in "$@"; do
  [ -z "${TAKEN:-}" ] || mkdir "$TAKEN/$group" 2>/dev/null || continue
  for t in ${group//+/ }; do one $t; done
done
