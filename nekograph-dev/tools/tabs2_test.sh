# The open tab stays open when tabs come and go. Pictures: shots/tb1..tb4.
. "$(dirname "$0")/home_lib.sh"
sel() { ui | tr '>' '\n' | grep 'selected="true"' | grep -oE '(content-desc|bounds)="[^"]+"' | tr '\n' ' '; echo; }
fresh; bash tools/t.sh home 24; sleep 1.5; echo "start: $(sel)"
bash tools/t.sh set tabs_no_main 1; sleep 1.2; shot tb1; echo "all chats gone: $(sel) title $(texts 1)"
tap 'User' 1; bash tools/t.sh set tabs_no_main 0; sleep 1.2; shot tb2; echo "user, all chats back: $(sel) title $(texts 1)"
bash tools/t.sh set tabs_no_main 1; sleep 1.2; shot tb3; echo "user, all chats gone: $(sel) title $(texts 1)"
bash tools/t.sh set tabs_no_main 0; sleep .8; tap 'Unread' 1; bash tools/t.sh set tabs_invert 1; sleep 1.2; shot tb4; echo "other direction: $(sel) title $(texts 1)"; alive "tabs"; echo "TABS DONE"
