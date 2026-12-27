# Three made-up accounts, the second one gets hidden: what the app, its settings, Android and the phone still tell of it. The steps are in HiddenAccountsTest.
# Without a login and without a network, nothing is sent. No pictures.
# LIMIT 300
. "$(dirname "$0")/home_lib.sh"
# the made-up accounts are gone before the network is back, so nothing of them is ever sent
trap '$ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
log() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r'; }
# does a step and waits for its end; what never gets right takes five seconds
step() {
  local i; W=.2 bash tools/t.sh hiding2 $1 >/dev/null
  for i in $(seq 150); do alive "$1"; log | grep -q "$1 is through" && break; sleep .3; done
  log | grep -oE '(ok:|FAIL|skip:).*'; [ $i -lt 150 ] || echo "FAIL $1 does not end"
}
# the launcher asks before it takes a shortcut
pin() {
  local p; W=.2 bash tools/t.sh "$@" >/dev/null; sleep 1.5
  p=$(ui | grep -E '(text|content-desc)="Add ' | grep -oE 'bounds="[^"]*"' | tail -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}')
  [ -n "$p" ] && $ADB shell input tap $p </dev/null; sleep 1
}
fresh; $ADB logcat -G 8M </dev/null; $ADB shell pm grant $P android.permission.WRITE_CONTACTS </dev/null
keyed; offline
W=.2 bash tools/t.sh away codes >/dev/null; bash tools/t.sh accounts 3 3 >/dev/null; start; bash tools/t.sh home 24 >/dev/null; sleep 1.5
# the last step opens the hidden account
for s in lists locations player notices android phone; do step $s; done
pin away shortcut:1; pin hiding2 pin; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null 2>&1; sleep 1
for s in home guard close logout outside; do step $s; done
alive "hidden accounts"; echo "HIDDEN6 DONE"
