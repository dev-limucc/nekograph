# LIMIT 420
# The tabs above the chat list: "All chats", ours as icons, a quiet line, the folders of the account by name. Order, dragging, every setting that could take a folder away, the page of the folders, the sheet for forwarding.
# With made-up people and folders; one is called "Personal" and holds what our tab for persons holds. About 3 minutes. tabs15_test.sh <part> runs one part inside the app: 0 order, 1 settings.
# Pictures: shots/ta1 the bar, ta2 its settings, ta3 the page of the folders, ta4 the sheet for forwarding, ta5 the other direction, ta6 a drag; ta11 to ta15 the same in the dark, ta21 and ta22 the bar without Material glass.
. "$(dirname "$0")/home_lib.sh"
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; sleep 1.8; }
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
people() { bash tools/t.sh home 24 >/dev/null; sleep 2; alive "chat list"; }
# drag <first> <second>: from one tab to a little behind another; robot 1, Work 3, user 5, channel 7
drag() { local p; p=($($ADB logcat -d -s NekoTest </dev/null | tr -d '\r' | grep -o 'places .*' | tail -1)); [ ${#p[@]} = 9 ] || { echo "FAIL no tabs to drag: ${p[*]}"; return; }
  # "input draganddrop" moves just when the hold is recognised, and sometimes too early
  local x=${p[$1]} y=${p[$(($1 + 1))]} to=$((p[$2] + 30)) i m=; for i in 1 2 3 4 5 6 7 8 9 10 11 12; do m="$m input motionevent MOVE $((x + (to - x) * i / 12)) $y;"; done
  $ADB shell "input motionevent DOWN $x $y; sleep .8; $m sleep .3; input motionevent UP $to $y" </dev/null; sleep .7; }
# the same pages in both looks: pages <first number>
pages() { proof tabs15 2; shot ta$1; back; proof tabs15 4; sleep .6; shot ta$(($1 + 1)); back; proof tabs15 3; shot ta$(($1 + 2)); back
  bash tools/t.sh chat 880000001 12 >/dev/null; sleep 1.8; proof tabs15 5; shot ta$(($1 + 3)); back; back
  bash tools/t.sh set tabs_invert 1 >/dev/null; proof tabs15 2 >/dev/null; shot ta$(($1 + 4)); bash tools/t.sh set tabs_invert 0 >/dev/null; back; }
fresh; people
if [ $# -gt 0 ]; then proof tabs15 $1; echo "TABS15 DONE"; exit; fi
for p in 0 1; do echo "- $p"; proof tabs15 $p; done
echo "- light"; pages 1
echo "- a finger"; proof tabs15 6; sleep 1.2
proof tabs15 7; drag 1 3; shot ta6; proof tabs15 8; back; proof tabs15 6; sleep 1.2; proof tabs15 7; drag 5 7; proof tabs15 9; back; bash tools/t.sh set tabs_counter 1 >/dev/null
echo "- dark"; night yes; pages 11; night no
echo "- without Material glass"; bash tools/t.sh set material_glass 0 >/dev/null; sleep 1; start; people; proof tabs15 2; shot ta21; night yes; shot ta22; night no; alive "without glass"
bash tools/t.sh set material_glass 1 >/dev/null; echo "TABS15 DONE"
