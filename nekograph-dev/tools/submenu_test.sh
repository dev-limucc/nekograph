# The second page of a menu looks like the first: three dots > Mute, message > AI Tools, with a held row, light and dark. Pictures: shots/su<menu><step><dark>; films: shots/su0.mp4, su1.mp4.
. "$(dirname "$0")/home_lib.sh"
hold_at() { $ADB shell "input motionevent DOWN $1 $2; sleep .5; screencap -p /sdcard/h.png; input motionevent CANCEL $1 $2" </dev/null; $ADB exec-out cat /sdcard/h.png </dev/null > shots/$3.png; sleep .6; }
fresh; bash tools/t.sh home 24; sleep 1.5
for dark in 0 1; do
  $ADB shell cmd uimode night $([ $dark = 1 ] && echo yes || echo no) </dev/null >/dev/null; sleep 1
  bash tools/t.sh chat -990003 30; sleep 1.5
  $ADB shell "screenrecord --bit-rate 16000000 --time-limit 9 /sdcard/su$dark.mp4" </dev/null & sleep 1
  $ADB shell input tap 1003 208 </dev/null; sleep 1.2; $ADB shell input tap 800 370 </dev/null; sleep 1.2; shot sud1$dark; hold_at 800 520 sud2$dark; $ADB shell input tap 800 370 </dev/null; sleep 1.2; wait
  $ADB pull /sdcard/su$dark.mp4 shots/su$dark.mp4 >/dev/null 2>&1; shot sud3$dark; back; alive "three dots $dark"
  bash tools/t.sh chat -990003 30; sleep 1.2; $ADB shell input tap 260 2125 </dev/null; sleep 1.5; tap 'AI Tools' 1.2; shot sum1$dark; hold_at 600 1400 sum2$dark; back; back; alive "message $dark"
done
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "SUBMENU DONE"
