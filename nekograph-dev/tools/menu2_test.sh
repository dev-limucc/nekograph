# The official entries of the chat menu: order, hidden ones, our entries below a line; the Favorites page. Pictures: shots/hm1..hm6.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null; sleep 2; }
fresh; bash tools/t.sh home 24
bash tools/t.sh chat -990003 30; sleep 1.5; tap 'More options' 1; shot hm1; alive "group"; echo "group: $(texts 26)"; back; back
bash tools/t.sh chat 880000001 30; sleep 1.5; tap 'More options' 1; shot hm2; alive "person"; echo "person: $(texts 26)"; back; back
page favorite_messages; shot hm3; alive "favorites page"; echo "favorites: $(texts 12)"
page chat; for i in 1 2 3; do U=$(ui); [ -n "$(at 'Chat menu, Telegram')" ] && break; $ADB shell input swipe 540 1900 540 900 300 </dev/null; sleep 1; done
tap 'Chat menu, Telegram' 1.5; shot hm4; alive "editor"; tap 'Translate' .6; tap 'Report' .6; tap 'Search' .6; shot hm5; back; sleep .5
start; bash tools/t.sh home 24; bash tools/t.sh chat -990003 30; sleep 1.5; tap 'More options' 1; shot hm6; alive "changed"; echo "changed: $(texts 26)"; echo "MENU2 DONE"
