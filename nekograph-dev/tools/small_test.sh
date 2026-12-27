# Double tap, question before a call, no "All chats" tab. Pictures: shots/sm1..sm5.
. "$(dirname "$0")/home_lib.sh"
twice() { $ADB shell "input tap $1 $2; input tap $1 $2" </dev/null; sleep 1.2; }
fresh; bash tools/t.sh home 24; bash tools/t.sh set double_tap_in 2; bash tools/t.sh set double_tap_out 5
bash tools/t.sh chat 880000001 30; sleep 1.5
U=$(ui); echo "$U" | grep -oE 'content-desc="[^"]*Message[^"]*".*bounds="[^"]*"' | tail -3 | cut -c1-200
twice 300 1500; shot sm1; echo "after a double tap: $(texts 9)"; alive "double tap"
bash tools/t.sh set double_tap_in 1; back; sleep .5; twice 300 1300;  shot sm2; echo "nothing: $(texts 6)"; alive "double tap, nothing"
back; back; sleep 1; bash tools/t.sh set tabs_no_main 1; sleep 1.5; shot sm3; strip "without all chats"; alive "no main tab"
tap 'Group&#10;' 1; back; sleep 1; shot sm4; strip "after back"; alive "back in tabs"
start; bash tools/t.sh home 24; sleep 1; shot sm5; strip "after a restart"; alive restart; bash tools/t.sh set tabs_no_main 0; sleep 1.5; strip "with all chats again"; alive "main tab back"; bash tools/t.sh chat 880000002 30; sleep 1.5; $ADB shell input tap 300 1430 </dev/null; sleep 1.2; tap 'Message details' 1.2; $ADB shell input swipe 540 1900 540 700 300 </dev/null; sleep 1; tap 'JSON' .6; shot sm6; echo "details: $(texts 8)"; alive "json"; echo "SMALL DONE"
