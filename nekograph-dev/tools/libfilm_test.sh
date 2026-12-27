# Click and hold on the MaterialGlass sample, page Controls: shots/lf.mp4, slowed down: shots/lfs.mp4
. "$(dirname "$0")/home_lib.sh"
L=dev.supergooey.materialglass
speed() { $ADB shell settings put global animator_duration_scale $1 </dev/null; }
hold() { $ADB shell "input motionevent DOWN $1 $2; sleep $3; input motionevent UP $1 $2" </dev/null; sleep ${4:-.8}; }
click() { $ADB shell input tap $1 $2 </dev/null; sleep ${3:-.8}; }
go() {
  $ADB shell am force-stop $L </dev/null; $ADB shell am start -W -n $L/.MainActivity --es scene Controls </dev/null >/dev/null; sleep 1.5
  $ADB shell "screenrecord --bit-rate 16000000 --time-limit $2 /sdcard/$1.mp4" </dev/null & sleep 1
  hold 346 573 $3; hold 586 573 $3; click 737 742 $4; click 288 910 $4; click 693 1078 $4; click 693 1203 $4; $ADB shell input swipe 453 1497 800 1497 900 </dev/null; sleep $4; hold 604 1842 .4; click 772 1842 $4; wait
  $ADB pull /sdcard/$1.mp4 shots/$1.mp4 >/dev/null 2>&1; [ -n "$($ADB shell pidof $L </dev/null)" ] || echo "NOT RUNNING"
}
$ADB logcat -c -b all </dev/null; speed 1; go lf 16 .8 .7; speed 4; go lfs 26 1.6 1.7; speed 1; bash tools/shot.sh lf1; crash 6; echo "FILM DONE"
