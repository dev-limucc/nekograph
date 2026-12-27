# File Manager: tabs, filter, search, selection, choosing a chat. Pictures: shots/fm1..fm9.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 2
bash tools/t.sh media x 12; sleep 2.5; shot fm1; echo "tabs: $(texts 24)"; alive "media"
$ADB shell input swipe 900 1500 150 1500 200 </dev/null; sleep 1.2; shot fm2; alive "swipe to photos"
tap "Files"; sleep 0.6; shot fm3; alive "files"
hold '[^"]*Archive'; $ADB shell input tap 540 1500 </dev/null; sleep 1; shot fm4; echo "selected: $(texts 24)"; alive "selection"; back
tap "Links"; shot fm5; alive "links"
tap "Music"; tap "Search"; $ADB shell input text "Song%s13" </dev/null; sleep 1.5; shot fm6; echo "found: $(texts 12)"; alive "search"; back; back
tap "Filter"; shot fm7; tap "Show downloaded" 1.5; shot fm8; alive "filter"
tap "Filter"; tap "Show all" 1.5; tap "All Chats"; shot fm9; echo "chat: $(texts 6)"; alive "chat row"; back; echo "FILES DONE"
