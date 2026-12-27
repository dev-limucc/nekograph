# LIMIT 300
# The rest of people and accounts: special contacts and tracked people of an account that is not open, members, blocked channels, the finder, ghost mode, a second call, an answer from a notification, a full disk (1); logging out of another account, the theme of an account at night (2).
# Three made-up accounts without a network, nothing leaves the phone. people4_test.sh 1 or 2 runs one half.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
# a test inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh $1 >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -v raw -s NekoTest </dev/null | tr -d '\r'); echo "$l" | grep -q "^$1 finished" && break; sleep 1; done
  echo "$l" | grep -aE '^(ok: |FAIL )'; echo "$l" | grep -q "^$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"; }
# without a key from the server Telegram logs a made-up account out, so the first start has a network
people() { $ADB shell cmd connectivity airplane-mode disable </dev/null; sleep 3; fresh; $ADB shell cmd uimode night no </dev/null >/dev/null; keyed; offline; bash tools/t.sh accounts 3 3 >/dev/null; start; }
# the "Reply" button of a notification after Android has ended the app; the messages were left by the test before
reply() { local t; $ADB shell am force-stop $P </dev/null; $ADB shell su 0 am start -W -n $P/org.telegram.ui.PopupNotificationActivity --ez force true --ei currentAccount 1 </dev/null >/dev/null; sleep 4
  t=$(texts 40); has "$t" "Are you there" "it is there too when the window is what starts the app"; hasnt "$t" "Only for you" "and that of the locked chat is not"; alive reply; }
[ ${1:-1} = 1 ] && { people; proof people4; reply; }
[ ${1:-2} = 2 ] && { people; proof accounts4; }
echo "PEOPLE4 DONE"
