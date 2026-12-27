# Menus that open like liquid, the round buttons of the list and the knobs. usage: pour_test.sh dark|light [slow]. Films: shots/po<d|l><s|n>1..4.mp4, pictures the same with a.
. "$(dirname "$0")/home_lib.sh"
M=${1:-dark}; V=${2:-}; N=po${M:0:1}$([ "$V" = slow ] && echo s || echo n)
speed() { $ADB shell settings put global animator_duration_scale $1 </dev/null; }
film() { $ADB shell "screenrecord --bit-rate 16000000 --time-limit $2 /sdcard/$1.mp4" </dev/null & sleep 1; }
got() { wait; $ADB pull /sdcard/$1.mp4 shots/$1.mp4 >/dev/null 2>&1; alive "$1"; }
L=$([ "$V" = slow ] && echo 3.2 || echo 1.3)
$ADB shell cmd uimode night $([ $M = dark ] && echo yes || echo no) </dev/null >/dev/null; $ADB shell settings put secure long_press_timeout 500 </dev/null
fresh; bash tools/t.sh home 24; sleep 1.5; [ "$V" = slow ] && { speed 4; $ADB shell am force-stop $P </dev/null; start; bash tools/t.sh home 24; sleep 1.5; }
shot ${N}a1; film ${N}1 9; $ADB shell input swipe 200 452 200 452 800 </dev/null; sleep $L; shot ${N}a2; back; sleep $L; tap 'New Message' .1; got ${N}1; back
bash tools/t.sh chat 880000001 30; sleep 2; U=$(ui); m=$(at 'More options'); film ${N}2 12; $ADB shell input tap $m </dev/null; sleep $L; shot ${N}a3; back; sleep $L; $ADB shell input tap 260 1235 </dev/null; sleep $L; shot ${N}a4; back; got ${N}2; back
bash tools/t.sh files; bash tools/t.sh page qpage; sleep 1.5; U=$(ui); m=$(at 'More options'); film ${N}3 7; $ADB shell input tap $m </dev/null; sleep $L; shot ${N}a5; back; got ${N}3
bash tools/t.sh glass; sleep 1.5; shot ${N}a6; film ${N}4 7; bash tools/t.sh toggle; sleep $L; bash tools/t.sh toggle; got ${N}4
speed 1; $ADB shell settings delete secure long_press_timeout </dev/null >/dev/null; $ADB shell cmd uimode night no </dev/null >/dev/null
echo "POUR DONE $M $V"
