# Selecting made-up members and contacts in the installed test app. Pictures: shots/p1..p6. Nothing is sent: every question is cancelled.
. "$(dirname "$0")/home_lib.sh"
icons() { echo "$1: $(ui | grep -oE 'content-desc="(Select between|Select all|Edit|Block user|Unblock|Delete|More options|Add to group or channel)"' | cut -d'"' -f2 | tr '\n' ',')"; }
fresh
bash tools/t.sh people members 12; sleep 2; alive members; bash tools/shot.sh p1
hold 'Person 4"'; icons "one member"; tap 'Person 7"' .8; icons "two members"; tap 'Select between'; bash tools/shot.sh p2; tap 'Select all'; bash tools/shot.sh p3; alive "select all members"
tap 'Delete'; bash tools/shot.sh p4; tap 'CANCEL|Cancel'; $ADB shell input keyevent 4 </dev/null; sleep 1; icons "after back"; alive "members back"
bash tools/t.sh people contacts 12; sleep 2; alive contacts
hold 'Person 4"'; icons "one contact"; bash tools/shot.sh p5; tap 'Select all'; icons "all contacts"; tap 'More options'; bash tools/shot.sh p6; alive "contacts dots"; echo "PEOPLE DONE"
