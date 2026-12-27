# Hold a chat's picture: our sheet with a live chat and its icons; mute and favorite from it; back; the other two choices. Pictures: shots/v1..v4.
. "$(dirname "$0")/home_lib.sh"
# the rows tell no names; the number at the end is the place in the list
row() { echo "95 $((432 + 185 * ${1##* }))"; }
peek() { local p; p=$(row "$1"); [ -n "$p" ] && $ADB shell input swipe $p $p 800 </dev/null || echo "NOT FOUND: $1"; sleep 1.6; }
icons() { echo "$1: $(ui | grep -oE 'content-desc="(Open|Pin|Unpin|Mark as read|Clear|Leave|Delete|Mute|Unmute|Add to|Remove)[^"]*"' | cut -d'"' -f2 | tr '\n' ',')"; }
fresh; bash tools/t.sh home; sleep 2; alive home
peek 'Person 1'; bash tools/shot.sh v1; alive "sheet of a person"; icons person
tap 'Mute' 1.5; alive mute; tap 'Disable' 1.5; peek 'Person 1'; icons "person after mute"; tap 'Unmute' 1.2
peek 'Test channel 4'; bash tools/shot.sh v2; alive "sheet of a channel"; icons channel
tap 'Leave' 1.5; bash tools/shot.sh v3; alive "leave question"; $ADB shell input keyevent 4 </dev/null; sleep 1
peek 'Test group 3'; $ADB shell input keyevent 4 </dev/null; sleep 1; alive "back closes"; echo "after back: $(ui | grep -c 'content-desc="Open"') sheets"
bash tools/t.sh set chat_preview 1; peek 'Person 2'; bash tools/shot.sh v4; alive "telegram preview"; $ADB shell input keyevent 4 </dev/null; sleep 1
bash tools/t.sh set chat_preview 0; peek 'Person 2'; echo "off: $(ui | grep -c 'content-desc="Open"') sheets"; bash tools/t.sh set chat_preview 2; alive end; echo "PREVIEW DONE"
