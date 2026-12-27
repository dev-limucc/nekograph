# slow: slowed down. Click, and hold with letting go, of the glass buttons and controls. Films: shots/pc.mp4 (chat), pl.mp4 (list), pg.mp4 (controls); the same slowed down: pcs, pls, pgs.
. "$(dirname "$0")/home_lib.sh"
speed() { $ADB shell settings put global animator_duration_scale $1 </dev/null; }
film() { $ADB shell "screenrecord --bit-rate 16000000 --time-limit $2 /sdcard/$1.mp4" </dev/null & sleep 1; }
got() { wait; $ADB pull /sdcard/$1.mp4 shots/$1.mp4 >/dev/null 2>&1; alive "$1"; }
# lets go without a click, so nothing opens
press() { [ $# -ge 3 ] || { echo "NOT FOUND, press skipped"; return; }; $ADB shell "input motionevent DOWN $1 $2; sleep $3; input motionevent CANCEL $1 $2" </dev/null; sleep ${4:-.8}; }
click() { $ADB shell input tap $1 $2 </dev/null; sleep ${3:-.8}; }
round() {
  local s=$1 h=$2
  bash tools/t.sh chat 880000001 60; sleep 2; $ADB shell input swipe 540 800 540 1700 200 </dev/null; $ADB shell input swipe 540 800 540 1700 200 </dev/null; sleep .6; $ADB shell input swipe 540 1700 540 1300 900 </dev/null; sleep 1.5; U=$(ui); local d=$(at 'Go to bottom') m=$(at 'More options')
  film pc$s 14; press $d $h; press $m $h; press $(at 'Go back') $h; click $m 1.6; $ADB shell input keyevent 4 </dev/null; sleep 1.4; [ -n "$d" ] && click $d 1.5; got pc$s; $ADB shell input tap 400 2215 </dev/null; sleep 1; $ADB shell input text Hello </dev/null; sleep 1.5; U=$(ui); d=$(at 'Send'); d="1003 ${d#* }"; film ps$s 6; press $d $h; got ps$s; $ADB shell input keyevent 4 </dev/null; sleep .5; $ADB shell input keyevent 4 </dev/null; sleep .8
  bash tools/t.sh home 24; sleep 2; U=$(ui); film pl$s 8; press $(at 'Post Story') $h; press $(at 'New Message') $h; got pl$s
  bash tools/t.sh glass; sleep 1.5; film pg$s 14; press 540 1345 $h; press 540 1505 $h; bash tools/t.sh toggle; sleep 1.6; bash tools/t.sh toggle; got pg$s
}
$ADB shell settings put secure long_press_timeout 4000 </dev/null
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24; sleep 1.5; speed 1; if [ "${1:-}" = slow ]; then speed 4; $ADB shell am force-stop $P </dev/null; start; bash tools/t.sh home 24; sleep 1.5; round s 2; else round "" 1; fi; speed 1; shot pr1
$ADB shell settings delete secure long_press_timeout </dev/null >/dev/null
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "PRESS DONE"
