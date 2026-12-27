# Photo beside messages, @username, floating date, reply by swipe. Pictures: shots/l1..l5.
. "$(dirname "$0")/home_lib.sh"
swipe() { $ADB shell input swipe 700 1500 350 1500 250 </dev/null; sleep 1.2; }
fresh; bash tools/t.sh set chat_contact_avatar 1; bash tools/t.sh set chat_username 1
bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive "photo"; shot l1
bash tools/t.sh set reply_swipe 0; bash tools/t.sh home; bash tools/t.sh chat -990003 30; sleep 1.5; alive username; swipe; shot l2; echo "off: $(texts 40 | grep -o 'Reply to[^,]*' | head -1)"
bash tools/t.sh set reply_swipe 1; swipe; shot l3; alive "swipe on"; echo "on: $(texts 40 | grep -o 'Reply to[^,]*' | head -1)"
bash tools/t.sh set chat_contact_avatar 0; bash tools/t.sh set chat_username 0; back; back
bash tools/t.sh home; bash tools/t.sh page neko; sleep 1.5; shot l4; alive root
bash tools/t.sh page chat; sleep 1.5; for i in 1 2 3; do $ADB shell input swipe 540 1900 540 500 200 </dev/null; sleep .5; done; shot l5; alive settings; echo "LOOK DONE"
