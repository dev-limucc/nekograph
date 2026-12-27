# Glass of the menus over a page: a folder tab (ours), a message, a row of our settings. Pictures shots/pu1..pu3, film shots/pu.mp4.
. "$(dirname "$0")/home_lib.sh"
hold_at() { $ADB shell input swipe $1 $2 $1 $2 800 </dev/null; sleep 1.2; }
fresh; bash tools/t.sh home 24; sleep 1.5
$ADB shell "screenrecord --bit-rate 16000000 --time-limit 6 /sdcard/pu.mp4" </dev/null & sleep 1
hold_at 200 452; shot pu1; back; wait; $ADB pull /sdcard/pu.mp4 shots/pu.mp4 >/dev/null 2>&1; alive "tab menu"
bash tools/t.sh chat 880000001 30; sleep 2; msg "Short 26"; shot pu2; back; alive "message menu"; back
bash tools/t.sh page; sleep 1.5; U=$(ui); hold_at 400 700; shot pu3; alive "settings menu"
echo "POPUP DONE"
