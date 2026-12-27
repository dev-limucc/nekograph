# Timeline and Hashtags+ in the chat list, archive in tabs, extra icon, layout wheel, storage texts. Pictures: shots/pr1..pr9.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null; sleep 2; }
fresh; bash tools/t.sh home 24; bash tools/t.sh posts x 6
page general; shot pr1; page storage; shot pr2; page timeline; shot pr3; echo "timeline page: $(texts 14)"; alive "settings"
tap 'Add To List' 1; back; back; back; sleep 1; shot pr4; strip "list"; alive "row in the list"
tap 'Timeline' 2.5; shot pr5; alive "timeline"; back
bash tools/t.sh set timeline_direction 1; bash tools/t.sh set hashtags_in_list 1; tap 'Timeline' 2.5; shot pr6; alive "timeline from the top"
$ADB shell input swipe 540 1700 540 600 300 </dev/null; sleep 1; shot pr7; back; alive "timeline scrolled"
bash tools/t.sh set chat_extra_icon 1; bash tools/t.sh chat -990003 30; sleep 2; tap 'Nekograph menu' 1; shot pr8; back; alive "own menu"; back
bash tools/t.sh set chat_extra_icon 3; bash tools/t.sh chat -990003 30; sleep 2; shot pr9; alive "proxy button"
$ADB shell am start -n $P/org.telegram.ui.LaunchActivity -a app.nekograph.PAGE --es neko_page HASHTAGS </dev/null >/dev/null; sleep 2; shot pr10; alive "from the home screen"; echo "ROWS DONE"
