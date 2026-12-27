# LIMIT 260
# Accounts, their lists and marks, what a logout takes, their themes (1); chats of a bot, silent sending, auto answer, lines over the app, no calls, what stands before the locks (2).
# Nothing leaves the phone. accounts2_test.sh 1 or 2 runs one half. Pictures: shots/ac1..ac7.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
# one proof inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"; }
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; sleep ${2:-1}; }
# made-up accounts, without a network. At first there is one: Telegram logs out an account that has no key from the server
people() { $ADB shell cmd connectivity airplane-mode disable </dev/null; sleep 3; fresh; sleep 4; night no 0; offline
  for i in $(seq 8); do bash tools/t.sh accounts $1 $1 | grep -q "accounts $1 selected" && break; sleep 1; done
  # Telegram writes them down when nothing moves on the screen
  for i in $(seq 8); do $ADB shell su 0 grep -q 'name=.user.' /data/data/$P/shared_prefs/userconfig$(($1-1)).xml </dev/null && break; sleep 1; done; start; }
if [ ${1:-1} = 1 ]; then
  people 3
  echo "- the lists of accounts, one that is turned off"; proof accounts; shot ac1; night yes 1.5; shot ac2; night no; back
  echo "- a hidden account"; bash tools/t.sh away codes,hide:2,open:1 >/dev/null; sleep 1; proof accounts 1; bash tools/t.sh away hide:2 >/dev/null; sleep 1
  echo "- logging out, the theme of an account"; proof accounts 2; shot ac3
fi
if [ ${1:-2} = 2 ]; then
  people 2
  echo "- the chats of a bot"; proof bots; shot ac4; back
  echo "- without sound, auto answer, lines, no calls"; bash tools/t.sh home tabs 24 >/dev/null; sleep 1.5; bash tools/t.sh set send_silent 1 >/dev/null; bash tools/t.sh chat -990007 12 >/dev/null; sleep 1.8; shot ac5; proof notices
  echo "- before the locks"; proof guards
  $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/hidden" -p $P </dev/null >/dev/null 2>&1; sleep 2; shot ac6; night yes 1.5; shot ac7; night no; alive "the code screen"
fi
echo "ACCOUNTS2 DONE"
