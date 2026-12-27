# The three dots with the keyboard open: the menu stays under the header and scrolls. Pictures: shots/kb0, kb1, film kb.mp4.
. "$(dirname "$0")/home_lib.sh"; fresh; bash tools/t.sh home 24
bash tools/t.sh chat 880000001 30 >/dev/null; sleep 1.5; tap 'Message"' 1; shot kb0
$ADB shell screenrecord --time-limit 5 /sdcard/kb.mp4 </dev/null & sleep 1
$ADB shell input tap 1004 209 </dev/null; sleep 1.5; $ADB exec-out screencap -p </dev/null > shots/kb1.png; wait
echo "menu seen: $(texts 24)"; $ADB pull /sdcard/kb.mp4 shots/kb.mp4 >/dev/null 2>&1; back; back; back; alive "menu over the keyboard"; echo "KB DONE"
