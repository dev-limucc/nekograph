# Chat menu: the jump dialog and instant delete on made-up messages. Pictures: shots/m1..m6.
. "$(dirname "$0")/home_lib.sh"
q() { $ADB shell input tap $1 $2 </dev/null; sleep ${3:-1.2}; }
fresh; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive chat
tap 'More options' 1; shot m1; echo "menu: $(texts 20)"
tap 'Jump to message' 1; shot m2; echo "jump: $(texts 8)"; tap 'Up' 1.5; shot m3; alive "up"
tap 'More options' 1; tap 'Instant delete' 1; shot m4; echo "instant: $(texts 8)"; $ADB shell input keyevent 4 </dev/null; sleep 1
tap 'More options' 1; tap 'Instant delete' 1; tap 'OK' 1; shot m5; alive "on"
q 540 1200 2; shot m6; q 540 1000 2; shot m7; q 540 1000 2; shot m8; alive "taps"; echo "MENU DONE"
