# AI tools against the made-up server on this computer: no real key, nothing leaves it. Pictures: shots/ai1..ai12.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }
asked() { echo "server, $1: $(grep -c POST logs/fake_claude.log)"; }
python -u wip/f19/test/fake_claude.py 18800 > logs/fake_claude.log 2>&1 & S=$!; trap 'kill $S 2>/dev/null' EXIT
$ADB reverse tcp:18800 tcp:18800 </dev/null >/dev/null
fresh; bash tools/t.sh home 24; bash tools/t.sh claude none 18800; page ai_tools; shot ai1; echo "no key: $(texts 14)"; alive "settings"
bash tools/t.sh claude sk-ant-test-test-test-test-0000 18800; back; page ai_tools; tap 'Check' 1.2; shot ai2; echo "checked: $(texts 16)"
$ADB shell input tap 300 2130 </dev/null; sleep 1.5; shot ai3; alive "empty chat"; tap 'Message"' .8; $ADB shell input text markdown </dev/null; sleep .5; tap 'Send"' 2.5; shot ai4; echo "chat: $(texts 8)"; alive "answer"; asked "one question"
$ADB shell input text refusal </dev/null; sleep .5; tap 'Send"' 2; $ADB shell input text again </dev/null; sleep .5; tap 'Send"' 2; shot ai5; echo "after a refusal: $(texts 8)"; alive "refusal"; back; back; back
bash tools/t.sh chat 880000001 30; sleep 1.5; $ADB shell input tap 300 1430 </dev/null; sleep 1.2; shot ai6; tap 'AI Tools' 1; shot ai7; echo "tools: $(texts 10)"; tap 'Summarize' 2; shot ai8; alive "answer in the bubble"; asked "a tool"
tap 'Message"' .6; $ADB shell input text goodmorning </dev/null; sleep .8; U=$(ui); set -- $(at 'Send"'); $ADB shell input swipe 1003 $2 1003 $2 900 </dev/null; sleep 1; tap 'AI Tools' 1; shot ai9; tap 'Rewrite' 2; shot ai10; echo "sheet: $(texts 8)"; alive "sheet"; tap 'Replace message' 1; shot ai11; asked "the send menu"
start; bash tools/t.sh claude sk-ant-test-test-test-test-0000 18800; bash tools/t.sh chat 880000001 30; sleep 1.5; $ADB shell input tap 300 1430 </dev/null; sleep 1.2; shot ai12; tap 'Ask AI' 2.2; shot ai13; has "$(ui)" 'Ask about this message' "the message stands over the field"
$ADB shell input text isthistrue </dev/null; sleep .6; tap 'Send"' 2.5; shot ai14; echo "asked: $(texts 12)"; U=$(ui); hasnt "$U" 'Ask about this message' "sent, it is gone from there"; has "$U" 'You wrote: isthistrue' "the answer is to the question"; has "$(cat logs/fake_claude.log)" 'with a message' "the message went with it"; alive "ask AI"; asked "a question about a message"
$ADB shell input text andwhy </dev/null; sleep .6; tap 'Send"' 2.5; shot ai15; has "$(ui)" 'turn 3 of the chat' "the next question is in the same chat"; asked "one more"
start; bash tools/t.sh claude '' 18800; echo "key in the files: $($ADB shell "su 0 grep -rl sk-ant /data/data/$P" </dev/null 2>/dev/null | wc -l), in the log: $($ADB logcat -d </dev/null | grep -v NekoTest | grep -c 'sk-ant-test')"
grep -E ' (400|500) ' logs/fake_claude.log | head -3; echo "AI DONE"
