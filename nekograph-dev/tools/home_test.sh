# The chat list with made-up chats in the installed test app: tabs, counters, swipe, hold menu. Pictures: shots/h1..h6.
. "$(dirname "$0")/home_lib.sh"
fresh
bash tools/t.sh home; sleep 2; alive home; bash tools/t.sh tabs; strip "tabs"; bash tools/shot.sh h1
tap 'Group&#10;'; bash tools/shot.sh h2; alive "group tab"
tap 'More options\"' 1; echo "main menu, Contacts once: $(ui | grep -c 'text="Contacts"'), $(texts 16)"; bash tools/shot.sh h6b; tap "More" 1; bash tools/shot.sh h7; echo "more: $(texts 12)"; alive "main menu"; back; hold 'Unread'; bash tools/shot.sh h3; alive "tab menu"; tap 'Hide' 1; bash tools/shot.sh h4; tap 'Hide"' 1.2; strip "after hiding Unread"; alive hide
hold 'Group&#10;'; tap 'Reorder' 1; bash tools/shot.sh h5; $ADB shell input keyevent 4 </dev/null; sleep 1; alive reorder
tap 'All( Chats)?("|&#10;)' 1; $ADB shell input swipe 200 1500 950 1500 200 </dev/null; sleep 1.2; bash tools/shot.sh h6; alive "swipe back from the first tab"; echo "HOME DONE"
