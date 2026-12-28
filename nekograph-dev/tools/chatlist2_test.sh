# LIMIT 200
# The chat list and its lists, with made-up people: tabs above the archive, icons of folders, the editors of icons and menus, quick links, categories, Timeline, the preview of a chat, the order of topics.
# About 80 seconds. chatlist2_test.sh <part> runs one part: logic, tabs, pages, list or fingers. Pictures: shots/cl1..cl4.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
people() { fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; }
# one part inside the app with its claims, ok or FAIL
part() { local l i; bash tools/t.sh chatlist $1 >/dev/null; for i in $(seq 30); do l=$($ADB logcat -d -s NekoTest </dev/null); echo "$l" | grep -q "chatlist $1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "chatlist $1 finished" || echo "FAIL $1 does not come to its end"; }
fingers() { local x; people; bash tools/t.sh archive >/dev/null; sleep 1.5; strip "above the archive"; hold 'User'; shot cl1; x=$(texts 30)
  has "$x" 'Mark all as read' 'a held tab above the archive has a menu'; hasnt "$x" 'Reorder' 'without an order that nobody could end there'
  tap 'Edit folders' 1.5; shot cl2; $ADB shell input swipe 540 1900 540 500 500 </dev/null; sleep 1; tap 'Work' 1.5; tap 'Folder icon' 1.2; shot cl3; $ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 1.5; shot cl4; }
people; bash tools/t.sh posts x 6 >/dev/null; alive "chat list"
for p in ${1:-logic tabs pages list fingers}; do echo "- $p"; if [ $p = fingers ]; then fingers; else part $p; fi; alive "$p"; done
echo "CHATLIST2 DONE"
