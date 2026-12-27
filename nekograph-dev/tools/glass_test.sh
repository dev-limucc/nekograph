# The controls of the skin next to Telegram's own, light and dark, and how they move. Pictures: shots/gl1..gl8, film: shots/gl.mp4.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; bash tools/t.sh glass; sleep 1.2; shot gl1; alive "glass"
$ADB shell "screenrecord --time-limit 4 /sdcard/gl.mp4" </dev/null & sleep 1.2; bash tools/t.sh toggle; sleep .8; bash tools/t.sh toggle; wait; $ADB pull /sdcard/gl.mp4 shots/gl.mp4 >/dev/null
$ADB shell input swipe 480 990 700 990 1500 </dev/null & sleep .9; shot gl2; wait; alive "slider"
$ADB shell input swipe 540 1345 540 1345 1500 </dev/null & sleep .8; shot gl3; wait; alive "press"
$ADB shell dumpsys gfxinfo $P reset </dev/null >/dev/null; for i in 1 2 3 4; do bash tools/t.sh toggle >/dev/null; sleep .6; done; $ADB shell dumpsys gfxinfo $P </dev/null | grep -E 'Total frames|Janky frames:|50th|90th|99th'
$ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 2.5; bash tools/t.sh glass; sleep 1.2; shot gl4; $ADB shell cmd uimode night no </dev/null >/dev/null; sleep 2; alive "dark"
bash tools/t.sh set skin 0; start; bash tools/t.sh glass; sleep 1.2; shot gl5; $ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 2.5; bash tools/t.sh glass; sleep 1.2; shot gl9; $ADB shell cmd uimode night no </dev/null >/dev/null; sleep 2; alive "Telegram's own"
$ADB shell cmd connectivity airplane-mode enable </dev/null; sleep 2; bash tools/t.sh accounts 3 3; bash tools/t.sh set skin 1; start; sleep 3; shot gl6
$ADB shell "screenrecord --time-limit 4 /sdcard/gt.mp4" </dev/null & sleep 1.2; $ADB shell input tap 660 2215 </dev/null; sleep .9; $ADB shell input tap 160 2215 </dev/null; sleep .7; wait; $ADB pull /sdcard/gt.mp4 shots/gt.mp4 >/dev/null; shot gl7; alive "tabs"; $ADB shell cmd connectivity airplane-mode disable </dev/null; fresh
bash tools/t.sh home 24; sleep 1.5; bash tools/t.sh chat 880000001 30; sleep 1.5; msg 'Short 30'; shot gl8; alive "menu"; echo "GLASS DONE"
