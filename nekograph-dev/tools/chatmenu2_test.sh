# LIMIT 300
# The menu of a chat and what opens from it: every kind of chat, leaving with return, clearing, no writing, questions (1); bars, calls, favorites, draft texts (2); painting and stickers (3).
# Nothing leaves the phone. chatmenu2_test.sh 1, 2 or 3 runs one part, each below 90 seconds. Pictures: shots/cm1..cm13.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
# one proof inside the app with its claims, ok or FAIL; the same one can run again
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 90); do l=$($ADB logcat -d -s NekoTest </dev/null | tac | sed "/ proof $1 ${2:-0}/q" | tac); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 ${2:-0} does not come to its end"; alive "$1 ${2:-0}"; }
chat() { bash tools/t.sh chat $1 12 >/dev/null; sleep 1.8; }
opened() { fresh; $ADB shell pm grant $P android.permission.CAMERA </dev/null; bash tools/t.sh home 24 >/dev/null; sleep 1.5; }
if [ ${1:-1} = 1 ]; then
  opened
  echo "- our entries in every kind of chat"; proof menu
  echo "- leaving a group with return"; proof menu 1
  echo "- clearing the messages history"; chat -990003; proof menu 2
  echo "- no writing"; chat -990007; proof menu 3; proof menu 7
  echo "- questions, and draft texts that are searched"; proof menu 4
  tap 'More options\"'; shot cm1; back; back
fi
if [ ${1:-2} = 2 ]; then
  opened
  echo "- the bar of recent chats"; chat -990007; proof menu 5; shot cm2; back
  for h in 30 200; do bash tools/t.sh set chat_bars_height $h >/dev/null; chat -990003; tap 'Recent chats bar'; shot cm$([ $h = 30 ] && echo 3 || echo 4); back; done; bash tools/t.sh set chat_bars_height 80 >/dev/null; alive "heights"
  echo "- the voice changer of calls"; proof menu 6; shot cm5; back
  echo "- favorites of one chat"; chat -990003; for i in 1 2 3 4 5 6; do bash tools/t.sh stars x 3 | grep -q 'stars 3' && break; sleep .5; done; sleep .5; bash tools/t.sh page favorites >/dev/null; sleep 1.5
  hold 'Test group 3'; has "$(texts 20)" 'Delete the favorite messages of this chat' 'holding a chat asks for its own ones'; shot cm6
  tap 'Delete\"' 1.5; has "$(texts 20)" 'No favorite messages here yet' 'then they are gone'; back
  echo "- search among the draft texts"; bash tools/t.sh page drafts >/dev/null; sleep 1.5; tap 'Search\"'; $ADB shell input text nobody </dev/null; sleep 1
  has "$(texts 20)" 'No results' 'without a hit the page says so'; shot cm7; alive "pages"
fi
if [ ${1:-3} = 3 ]; then
  opened; chat -990003
  echo "- shapes, colors and stickers in numbers"; proof paint
  echo "- line, curve and oval, drawn and sent"; proof paint 1; shot cm8
  echo "- photos that go as stickers"; proof paint 2; shot cm9
  echo "- a video and a picture of colors"; proof paint 3
  echo "- the cell in the gallery and its sheet"; proof paint 4; shot cm10; proof paint 5; shot cm11; proof paint 6
  $ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 1.5
  echo "- the same in the dark"; proof paint 4; shot cm12; proof paint 5; shot cm13; proof paint 6
fi
echo "CHATMENU2 DONE"
