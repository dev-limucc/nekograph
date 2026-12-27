# An opened GIF without and with the seek bar, its neighbour, back to the chat. Pictures: shots/gf1..gf6.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1
D=/sdcard/Android/data/$P/files; $ADB shell mkdir -p $D </dev/null
for f in clip.mp4 clip.jpg; do MSYS_NO_PATHCONV=1 $ADB push "test-media/$f" $D/ </dev/null | tail -1; done
bash tools/t.sh gif -990003 30; sleep 3; shot gf1; alive "gifs in a chat"
$ADB shell input tap 400 1950 </dev/null; sleep 1.5; shot gf2; echo "off: $(texts 12)"; back 1.2
bash tools/t.sh set media_gif_bar 1; $ADB shell input tap 400 1950 </dev/null; sleep 2; shot gf3; echo "on: $(texts 14)"; alive "gif with a bar"
$ADB shell input tap 700 2215 </dev/null; sleep .8; shot gf4; $ADB shell input swipe 200 1100 900 1100 200 </dev/null; sleep 1.5; shot gf5; echo "neighbour: $(texts 14)"; alive "neighbour"
back 1.5; shot gf6; alive "back in the chat"; echo "GIF DONE"
