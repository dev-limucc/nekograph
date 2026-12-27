# Videos in a chat, small window, pinched text, media and emoji options. Pictures: shots/hb1..hb8.
. "$(dirname "$0")/home_lib.sh"
D=/sdcard/Android/data/$P/files
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null; sleep 2; }
fresh; bash tools/t.sh home 24; $ADB shell mkdir -p $D </dev/null
for f in clip.mp4 clip.jpg; do MSYS_NO_PATHCONV=1 $ADB push "test-media/$f" $D/ </dev/null | tail -1; done
bash tools/t.sh clip -990003 30; sleep 3; shot hb1; alive "videos in a chat"
bash tools/t.sh pinch 330,620 150; shot hb2; sleep 4; shot hb3; $ADB logcat -d -s NekoTest:V </dev/null | tail -2 | cut -c32-; alive "pinched"
bash tools/t.sh set video_window_button 1; $ADB shell input tap ${WINDOW:-240 2085} </dev/null; sleep 3; shot hb4; echo "windows: $($ADB shell dumpsys window windows </dev/null | grep -E 'Window #.*nekograph' | cut -c1-110 | tr '\n' ';')"; alive "small window"
back; page chat; $ADB shell input swipe 540 1900 540 700 300 </dev/null; sleep 1; shot hb5; alive "media options"
echo "options: $(texts 22)"; page general; shot hb6; $ADB shell input swipe 540 1900 540 900 300 </dev/null; sleep 1; shot hb7; alive "general"
bash tools/t.sh set screen_layout 2; start; bash tools/t.sh home 24; sleep 2; shot hb8; alive "right to left"; bash tools/t.sh set screen_layout 1; echo "HABITS DONE"
