# Media tabs of a profile: Photos and Videos, swipes, order and hidden tabs. Pictures: shots/pt1..pt9.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null; sleep 2; }
up() { $ADB shell input swipe 540 1900 540 500 300 </dev/null; sleep 1; }
swipe() { $ADB shell input swipe $1 1700 $2 1700 250 </dev/null; sleep 1.2; }
fresh; bash tools/t.sh home 24; sleep 1.5; bash tools/t.sh profile x 12; sleep 2.5
tap 'More options\"' 1.2; shot pt10; echo "menu: $(ui | grep -oE 'text="[^"]+"' | cut -d'"' -f2 | head -18 | tr '\n' ',')"; tap 'Special items' 1; shot pt11; tap 'Add to folder' 1.2; shot pt12; alive "folder sheet"; back
tap 'More options\"' 1; tap 'Clear Cache' 1.2; shot pt13; alive "cache of a chat"
up; up; shot pt1; alive "profile"; echo "profile: $(texts 20)"
tap 'Photos"' 1.2; shot pt2; alive "photos"; tap 'Videos"' 1.2; shot pt3; alive "videos"
swipe 900 200; shot pt4; alive "swipe on"; swipe 200 900; shot pt5; swipe 200 900; shot pt6; swipe 200 900; shot pt7; alive "swipes back"; echo "after swipes: $(texts 20)"
back; back; page profile; echo "settings: $(texts 8)"; tap 'Shared media tabs' 1.2; shot pt8; alive "editor"; tap 'Media"' .6; tap 'Links"' .6; back; sleep .5
start; bash tools/t.sh home 24; sleep 1.5; bash tools/t.sh profile x 12; sleep 2.5; up; up; shot pt9; alive "hidden tabs"; echo "hidden: $(texts 20)"
start; bash tools/t.sh home 24 >/dev/null; sleep 1.5; bash tools/t.sh chat 880000001 12 >/dev/null; sleep 2; $ADB shell input tap 420 208 </dev/null; sleep 2.5; tap 'More options\"' 1.2; shot pt14
M=$(ui | grep -oE 'text="[^"]+"' | cut -d'"' -f2 | tr '\n' ','); case "$M" in *"Special items"*"Clear Cache"*"Report"*) echo "ok: our lines stand before Report, as in Telegraph";; *) echo "FAIL our lines do not stand before Report: $M";; esac
alive "menu of a person"; echo "PROFILE DONE"
