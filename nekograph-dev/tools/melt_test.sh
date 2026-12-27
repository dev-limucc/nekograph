# Glass that melts, slowed down for the pictures (films shots/m1..m4.mp4) and at its own speed (shots/mm.mp4).
. "$(dirname "$0")/home_lib.sh"
speed() { $ADB shell settings put global animator_duration_scale $1 </dev/null; }
film() { $ADB shell "screenrecord --bit-rate 16000000 --time-limit $2 /sdcard/$1.mp4" </dev/null & sleep 1; }
got() { wait; $ADB pull /sdcard/$1.mp4 shots/$1.mp4 >/dev/null 2>&1; alive "$2"; }
up() { $ADB shell input swipe 540 900 540 1700 250 </dev/null; }
short() { $ADB shell input swipe 540 1700 540 1350 250 </dev/null; }
down() { $ADB shell input swipe 540 1700 540 900 250 </dev/null; }
fresh; bash tools/t.sh home 24; sleep 1.5; speed 4; $ADB shell am force-stop $P </dev/null; start; bash tools/t.sh home 24; sleep 1.5; shot me1
film m1 8; down; sleep 2.6; up; got m1 "list"
bash tools/t.sh chat 880000001 30; sleep 2; up; up; film m2 9; short; sleep 2.6; shot me2; down; down; got m2 "chat"
film m3 7; $ADB shell input tap 400 2215 </dev/null; sleep 1.5; $ADB shell input text Hello </dev/null; got m3 "send"; shot me3; back; back; back
bash tools/t.sh files; bash tools/t.sh page qpage; sleep 1.5; film m4 7; tap 'More options' 2.6; shot me4; back; got m4 "menu"

speed 1; $ADB shell am force-stop $P </dev/null; start; bash tools/t.sh chat 880000001 30; sleep 2
$ADB shell dumpsys gfxinfo $P reset </dev/null >/dev/null; up; up; film mm 12; short; sleep .9; down; down; sleep .8; tap 'More options' 1.2; shot me5; back; sleep .5; $ADB shell input tap 400 2215 </dev/null; sleep .8; $ADB shell input text Hello </dev/null; got mm "own speed"
$ADB shell dumpsys gfxinfo $P </dev/null | grep -E 'Total frames|Janky frames:|50th|90th|99th'
echo "MELT DONE"
