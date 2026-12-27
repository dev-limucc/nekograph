# The second half of hidden6_test.sh: the gallery, the other two ways to log in, calls, wrong codes, the page for a new code and a chat bubble. The steps are in HiddenAccountsTest, CallerTest and CodesTest.
# Without a login and without a network, nothing is sent and nobody is called. No pictures.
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
fresh; $ADB logcat -G 8M </dev/null
keyed; offline
W=.2 bash tools/t.sh away codes >/dev/null; bash tools/t.sh accounts 3 3 >/dev/null; start; bash tools/t.sh home 24 >/dev/null; sleep 1.5
# the bubble closes the main window, so it comes last
for s in gallery logins callers rings voice left tries fresh bubble; do step $s; done
alive "calls and codes"; echo "HIDDEN6B DONE"
