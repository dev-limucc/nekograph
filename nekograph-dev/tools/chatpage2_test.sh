# LIMIT 300
# The page of a chat around its messages: a group that was a small one before, and the bars (1); the bottom of a chat, what loads by itself, own wallpaper, the date while scrolling (2).
# Nothing leaves the phone. chatpage2_test.sh 1 or 2 runs one part, each below 90 seconds. Pictures: shots/cp1..cp3.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
# one proof inside the app with its claims, ok or FAIL; the same one can run again
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null | tac | sed "/ proof $1 ${2:-0}/q" | tac); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 ${2:-0} does not come to its end"; alive "$1 ${2:-0}"; }
chat() { bash tools/t.sh chat $1 12 >/dev/null; sleep 1.8; }
opened() { fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; }
if [ ${1:-1} = 1 ]; then
  opened
  echo "- a group that was a small one before: own messages, first message, saving, bookmark, one member, a found message, clearing"; chat -990003; proof chatpage
  echo "- the bars: pinned chats, a tap, holding a member"; chat -990007; back; proof chatpage 1; shot cp1
fi
if [ ${1:-2} = 2 ]; then
  opened; chat -990007; back
  echo "- the bottom of a chat, the next channel, what loads by itself, the keyboard of a bot"; proof chatpage 2; shot cp2
  echo "- own wallpaper of one chat"; proof chatpage 3
  $ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 1.5
  echo "- the same in the dark"; proof chatpage 3; shot cp3
  echo "- the date while scrolling"; proof chatpage 4
fi
echo "CHATPAGE2 DONE"
