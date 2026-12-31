# Shared by the tests of the chat list. Source it.
set -u; cd "$(dirname "$0")/.."; P=app.nekograph.beta
# a phone that is asked for wins over the one in ADB
ADB=${ADB:-/c/Android/Sdk/platform-tools/adb.exe}; [ -n "${ANDROID_SERIAL:-}" ] && ADB=${ADB%% -s *}; export ADB ANDROID_SERIAL=${ANDROID_SERIAL:-emulator-5580}
[ "$($ADB get-state 2>/dev/null | tr -d '\r')" = device ] || { echo "NO PHONE"; exit 3; }
# only crashes of our app; uiautomator can fall over by itself
crash() { local c; c=$($ADB logcat -d -b crash </dev/null); echo "$c" | grep -qE "Process: $P|>>> $P" || return 0; echo "$c" | grep -aE 'FATAL|Exception|at org\.' | cut -c1-170 | head -${1:-12}; }
alive() { [ -n "$(crash 1)" ] && { echo "CRASHED: $1"; crash; exit 2; }; [ -n "$($ADB shell pidof $P </dev/null)" ] || { sleep 1; [ -n "$($ADB shell pidof $P </dev/null)" ]; } || { echo "NOT RUNNING: $1"; exit 2; }; }
# gives up when the screen never comes to rest; an old answer is not taken for a new one
ui() { local i r=; for i in 1 2 3; do r=$($ADB shell 'rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml >/dev/null 2>&1; cat /sdcard/u.xml 2>/dev/null' </dev/null); [ -n "$r" ] && break; echo "NOT AT REST, try $i" >&2; done; echo "$r" | tr '>' '\n'; }
at() { echo "$U" | grep -E "(text|content-desc)=\"$1" | grep -oE 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
tap() { local p; U=$(ui); p=$(at "$1"); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "NOT FOUND: $1"; sleep ${2:-1}; }
hold() { local p; U=$(ui); p=$(at "$1"); [ -n "$p" ] && $ADB shell input swipe $p $p 800 </dev/null || echo "NOT FOUND: $1"; sleep 1.2; }
strip() { echo "$1: $(ui | grep -oE '(text|content-desc)="(All Chats|Unread|Favorite|User|Group|Channel|Robot|Work|Secret|Admin)[^"]*"' | cut -d'"' -f2 | sed 's/&#10;/ /g' | tr '\n' ',')"; }
start() { $ADB logcat -c -b all </dev/null; $ADB shell am force-stop $P </dev/null; $ADB shell am start -W -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep -E "Status|Error"; sleep 3; }
fresh() { $ADB shell pm clear $P </dev/null >/dev/null; $ADB shell pm clear com.google.android.inputmethod.latin </dev/null >/dev/null 2>&1; for g in POST_NOTIFICATIONS READ_MEDIA_IMAGES READ_MEDIA_VIDEO READ_MEDIA_VISUAL_USER_SELECTED READ_CONTACTS; do $ADB shell pm grant $P android.permission.$g </dev/null 2>/dev/null; done; start; }
# taps the text of an incoming message, not the middle of its row, where the side buttons are
msg() { local p; U=$(ui); p=$(echo "$U" | grep -E "(text|content-desc)=\"$1" | grep -oE 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' ' | awk '{print $1+200, int(($2+$4)/2)}'); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "NOT FOUND: $1"; sleep ${2:-1}; }
shot() { bash tools/shot.sh $1; }
# has <texts> <text> <what>: ok when it is among them; hasnt: when it is not
has() { case ",$1," in *"$2"*) echo "ok: $3";; *) echo "FAIL $3: $1";; esac; }
hasnt() { case ",$1," in *"$2"*) echo "FAIL $3: $1";; *) echo "ok: $3";; esac; }
back() { $ADB shell input keyevent 4 </dev/null; sleep 1; }
texts() { ui | grep -oE '(text|content-desc)="[^"]+"' | cut -d'"' -f2 | tail -${1:-14} | cut -c1-60 | tr '\n' ','; }
# runs one part of a test inside the app (Proof) and shows its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq ${3:-30}); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 ${2:-0} does not come to its end"; alive "$1 ${2:-0}"; }
# airplane mode, until Android has no network left: on a busy phone that takes more than a moment
# to the home screen. A busy phone stops the app only after a while, and only then it was left
leave() { local i; $ADB shell input keyevent 3 </dev/null; for i in $(seq 20); do $ADB shell dumpsys activity activities </dev/null | tr -d '\r' | sed -n "/Hist .*$P\//,/state=/p" | grep -q 'state=STOPPED' && return; sleep .3; done; echo "NOT LEFT: Android has not stopped the app"; }
# waits until Telegram has its server key: without it the app logs made-up accounts out at the next start
keyed() { local i; for i in $(seq 40); do [ "$($ADB shell su 0 stat -c %s /data/data/$P/files/tgnet_engine.dat </dev/null 2>/dev/null | tr -d '\r')" -ge 500 ] 2>/dev/null && return; sleep 1; done; echo "no server key after 40 s"; }
offline() { local i; $ADB shell cmd connectivity airplane-mode enable </dev/null; for i in $(seq 24); do $ADB shell dumpsys connectivity </dev/null | grep -q "^Active default network: none" && break; sleep .5; done; sleep 1; }
# opens a link the way another app does
link() { $ADB shell "am start -a android.intent.action.VIEW -d '$1' -p $P" </dev/null >/dev/null 2>&1; sleep 2; }
# taps a PIN on the round keys of the code screen, which takes no typed text: pin <digits> [wait] [how high the first row is: 1296 on Telegram's own page]
pin() { local d x y top=${3:-1360}; for d in $(echo "$1" | grep -o .); do if [ $d = 0 ]; then x=540 y=$((top + 708)); else x=$((304 + (d - 1) % 3 * 236)) y=$((top + (d - 1) / 3 * 236)); fi; $ADB shell input tap $x $y </dev/null; sleep .15; done; sleep ${2:-1.5}; }
