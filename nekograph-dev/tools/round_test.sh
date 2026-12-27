# Questions before sending and calling, the bell, round videos (1); ticks, fast sending, the last crash, bot accounts, the last chat (2).
# Nothing leaves the phone. round_test.sh 1 or 2 runs one half. Pictures: shots/rt1..rt8.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
# one proof inside the app with its claims, ok or FAIL; the faults it makes up are no crashes of the app
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 90); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 does not come to its end"; [ $1 = crash ] && $ADB logcat -b crash -c </dev/null; at=$(echo "$l" | grep -oE 'open at [0-9]+ [0-9]+' | cut -c9-); alive "$1"; }
chat() { bash tools/t.sh chat $1 12 >/dev/null; sleep 1.8; }
sees() { ui | grep -q "$1" && echo "ok: $2" || echo "FAIL $2"; }
icon() { $ADB shell am force-stop $P </dev/null; $ADB shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep Error; sleep 3.5; }
front() { bash tools/t.sh proof last 2 | grep -oE 'front .*' | tail -1; }
fresh; for p in RECORD_AUDIO CAMERA; do $ADB shell pm set-permission-flags $P android.permission.$p user-set user-fixed </dev/null; done; bash tools/t.sh home 24 >/dev/null; sleep 1.5
if [ ${1:-1} = 1 ]; then
  echo "- sending"; chat -990007; proof ask; shot rt1; back
  echo "- calling"; chat 880000001; proof call
  echo "- without sound"; bash tools/t.sh set send_silent 1 >/dev/null; chat -990008; proof bell
  echo "- the camera of round videos"; chat -990003; proof camera; shot rt2; $ADB shell input swipe $at $at 900 </dev/null; sleep 1
  has "$(texts 8)" 'camera and microphone access' 'the next hold on the button records although the menu is open'; shot rt3; back
  echo "- round videos load by themselves"; proof load
  echo "- a gallery video goes as a round one"; chat -990011; proof round; shot rt4
fi
if [ ${1:-2} = 2 ]; then
  # someone made up is logged in: without an owner a message on its way does not notice that it was sent
  keyed; offline; bash tools/t.sh signed x 1 >/dev/null
  echo "- ticks"; chat -990003; back; proof ticks; shot rt5; proof ticks 1; shot rt6
  echo "- fast sending"; proof fast
  echo "- the last crash"; proof crash; bash tools/t.sh proof crash 1 >/dev/null; sleep 2; start
  $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/last_crash" -p $P </dev/null >/dev/null 2>&1; sleep 2; tap 'Last crash\"' 1.5; shot rt7; sees 'made up end' 'a real crash is there after the next start'
  tap 'Delete\"' 1.5; hasnt "$(texts 40)" 'Last crash' 'Delete takes the row away'; has "$(bash tools/t.sh proof crash 2)" 'kept false false' 'and the file'; alive "last crash"
  echo "- bot accounts"; bash tools/t.sh accounts 2 2 >/dev/null; start; proof bot
  echo "- the last chat"; bash tools/t.sh home 24 >/dev/null; sleep 1.5; proof last; icon; has "$(front)" 'front -990007 of 2' 'a start from the icon opens the last chat'; shot rt8; back; has "$(front)" 'of 1' 'Back goes to the list'
  has "$(bash tools/t.sh proof last 1)" 'locked -990007' 'the last chat is locked now'; icon; has "$(front)" 'of 1' 'a locked one stays closed'; alive "last chat"
fi
echo "ROUND DONE"
