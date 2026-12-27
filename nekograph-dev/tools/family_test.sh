# The menus of a chat side by side: three dots, empty space, a message, the small icon beside it, the dots of a file; and a held folder. usage: family_test.sh dark|light. Pictures: shots/fa<d|l>1..6.
. "$(dirname "$0")/home_lib.sh"
M=${1:-dark}; N=fa${M:0:1}
$ADB shell cmd uimode night $([ $M = dark ] && echo yes || echo no) </dev/null >/dev/null
fresh; for k in favorite share save; do bash tools/t.sh set side_${k}_kinds 31; done
bash tools/t.sh home 24; sleep 3.5; $ADB shell input swipe 200 452 200 452 800 </dev/null; sleep 1.3; shot ${N}6; back
bash tools/t.sh chat -990003 30; sleep 3; i=0
for p in "1003 208" "850 2112" "260 2125" "643 2112" "825 1636"; do i=$((i + 1)); $ADB shell input tap $p </dev/null; sleep $((i == 1 ? 3 : 2)); shot $N$i; back; done
alive "$M menus"; $ADB shell cmd uimode night no </dev/null >/dev/null; echo "FAMILY DONE $M"
