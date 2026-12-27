# The library's own sample, filmed while a finger holds its buttons: what ours has to look like. Films: shots/lf_<scene>.mp4, pictures lh_<scene>. $1: yes for dark; then scenes with the point to hold, as Name:x,y
. "$(dirname "$0")/home_lib.sh"; L=dev.supergooey.materialglass; dark=$1; shift
for s in "$@"; do
  n=${s%%:*}; p=${s#*:}; x=${p%,*}; y=${p#*,}
  $ADB shell am force-stop $L </dev/null; $ADB shell am start -W -n $L/.MainActivity --es scene $n --ez dark $([ $dark = yes ] && echo true || echo false) </dev/null >/dev/null; sleep 1.5
  if [ "$p" = "$s" ]; then $ADB exec-out screencap -p </dev/null > shots/lh_$n.png; continue; fi
  $ADB shell "screenrecord --bit-rate 16000000 --time-limit 4 /sdcard/lf.mp4" </dev/null & sleep 1
  $ADB shell "input motionevent DOWN $x $y; sleep .8; screencap -p /sdcard/h.png; input motionevent UP $x $y" </dev/null; wait
  $ADB pull /sdcard/lf.mp4 shots/lf_$n.mp4 >/dev/null 2>&1; $ADB pull /sdcard/h.png shots/lh_$n.png >/dev/null 2>&1
done; echo "LIB DONE"
