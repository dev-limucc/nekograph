# DARK=1: the dark half (keysdark). The round keys of a code, the folder bar and the answers of a dialog: at rest, held and filmed, in light and dark. Pictures: shots/ky*; films: shots/pk0.mp4 (light), pk1.mp4 (dark).
. "$(dirname "$0")/home_lib.sh"
film() { $ADB shell "screenrecord --bit-rate 16000000 --time-limit $2 /sdcard/$1.mp4" </dev/null & sleep 1; }
got() { wait; $ADB pull /sdcard/$1.mp4 shots/$1.mp4 >/dev/null 2>&1; alive "$1"; }
down() { $ADB shell "input motionevent DOWN $1 $2; sleep ${3:-.6}; screencap -p /sdcard/h.png; input motionevent CANCEL $1 $2" </dev/null; $ADB exec-out cat /sdcard/h.png </dev/null > shots/$4.png; sleep .8; }
key() { local d=$1; [ $d = 0 ] && echo 540 2069 || echo $((304 + (d - 1) % 3 * 236)) $((1360 + (d - 1) / 3 * 236)); }
code() { local d; for d in $(echo $1 | grep -o .); do $ADB shell input tap $(key $d) </dev/null; done; sleep 1.5; }
fresh; $ADB shell settings put secure long_press_timeout 4000 </dev/null
bash tools/t.sh home 24; sleep 1.5
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/hidden" -p $P </dev/null >/dev/null 2>&1; sleep 1.8
tap 'Enable Hidden Section' 1.5; $ADB shell input text 5678 </dev/null; sleep 1.2; $ADB shell input text 5678 </dev/null; sleep 1.5
# in the title bar it is the keyboard of the phone; our own keys are on the whole screen
bash tools/t.sh set hidden_full_page 1
for dark in ${DARK:-0}; do
  $ADB shell cmd uimode night $([ $dark = 1 ] && echo yes || echo no) </dev/null >/dev/null; $ADB shell am force-stop $P </dev/null; start; bash tools/t.sh home 24; sleep 2
  U=$(ui); down $(at 'New Message') .6 kyf$dark; shot kyl$dark
  U=$(ui); p=$(at 'All Chats'); [ -n "$p" ] || p="150 463"; down $p .6 kyb$dark
  film pf$dark 5; x=${p% *}; y=${p#* }; $ADB shell "input motionevent DOWN $x $y; sleep .2; for d in 40 80 120 160 200 240 280 320 360; do input motionevent MOVE \$(($x + d)) $y; done; sleep .5; input motionevent UP $((x + 360)) $y" </dev/null; got pf$dark; shot kyt$dark; echo "slid $dark: $(ui | grep -oE 'text="Message number [0-9]+"' | head -3 | tr -d '\n')"; $ADB shell input tap $((x + 260)) $y </dev/null; sleep 1; shot kyu$dark; bash tools/t.sh home 24; sleep 1
  $ADB shell settings delete secure long_press_timeout </dev/null >/dev/null; hold 'New Message'; $ADB shell settings put secure long_press_timeout 4000 </dev/null; sleep .8; shot kya$dark; alive "keys $dark"
  down $(key 5) .6 kyh$dark; down $(key 5) .09 kym$dark
  film pk$dark 9; for d in 5 8 6; do $ADB shell "input motionevent DOWN $(key $d); sleep .7; input motionevent CANCEL $(key $d)" </dev/null; sleep .7; done; $ADB shell input tap $(key 1) </dev/null; $ADB shell input tap $(key 2) </dev/null; sleep .3; got pk$dark; shot kyd$dark
  $ADB shell input tap 304 2069 </dev/null; $ADB shell input tap 304 2069 </dev/null; sleep .5; code 1111; shot kyw$dark; hasnt "$(texts 60)" 'No hidden chats' "a wrong code opens nothing"
  code 5678; shot kyo$dark; has "$(texts 60)" 'No hidden chats' "the right code opens"; alive "opened $dark"
done
$ADB shell settings delete secure long_press_timeout </dev/null >/dev/null; $ADB shell cmd uimode night no </dev/null >/dev/null; echo "KEYS DONE"
