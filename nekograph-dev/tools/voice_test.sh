# The voice changer: its page, and the choice while a recording is locked. Pictures: shots/s4..s9.
. "$(dirname "$0")/home_lib.sh"
bubble() { ui | grep -oE "(text|content-desc)=\"[^\"]*$1[^\"]*\"" | tail -1 | cut -c1-90; }
fresh; $ADB shell pm grant $P android.permission.RECORD_AUDIO </dev/null; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive chat
tap 'More options' 1.2; tap 'Voice changer' 1.5; shot s8; alive "voice page"; echo "voices: $(texts 20)"; tap '[^"]*Echo' 1.2; tap 'Set' 1; tap 'Set' 1; echo "echo: $(bubble 'seconds')"
tap 'Voice call' 1; shot s9; echo "calls: $(texts 8)"; back; sleep .8
$ADB shell input keycombination 113 29 </dev/null; $ADB shell input keyevent 67 </dev/null; sleep 1
U=$(ui); p=$(at 'Record voice message'); echo "mic at $p"; [ -n "$p" ] || exit 1; set -- $p
$ADB shell input swipe $1 $2 $1 $(($2-500)) 1500 </dev/null; sleep 1; shot s4; alive "recording, locked"
$ADB shell input tap $1 $(($2-500)) </dev/null; echo "above the lock: $(texts 6)"; sleep 1; shot s5; alive "tap on the voice button"
tap '[^"]*Alien' 1.2; shot s6; alive "voice chosen"; back
tap 'Pause' 1.2; shot s7; alive paused; echo "VOICE DONE"
