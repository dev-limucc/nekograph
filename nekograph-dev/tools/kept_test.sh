# Ghost mode and kept messages: updates made up on the phone, nothing is sent. Pictures: shots/kp1..kp8.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1
echo "off:"; bash tools/t.sh ghost; bash tools/t.sh set ghost 1; echo "on:"; bash tools/t.sh ghost
bash tools/t.sh chat 880000001 30; sleep 1.5; bash tools/t.sh deleted; sleep 1.2; shot kp1; echo "keeping is off, one message less"; alive "off"
bash tools/t.sh set keep_deleted 1; bash tools/t.sh set keep_edits 1; bash tools/t.sh deleted; bash tools/t.sh edited; sleep 1.5; shot kp2; alive "kept"
back; bash tools/t.sh reopen 880000001; sleep 1.5; shot kp3
msg 'Short 30'; sleep 1; shot kp4; echo "menu: $(texts 20)"; tap 'Edit history' 1.5; shot kp5; echo "history: $(texts 8)"; alive "edit history"; back
bash tools/t.sh page ghost 0 >/dev/null; $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/keep_deleted" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; shot kp6; echo "settings: $(texts 24)"
$ADB shell input swipe 540 1900 540 900 200 </dev/null; sleep 1; shot kp8; echo "below: $(texts 24)"; $ADB shell input swipe 540 900 540 1900 200 </dev/null; sleep 1
for i in 1 2 3 4 5 6; do [ -n "$(U=$(ui); at 'Deleted messages"')" ] && break; $ADB shell input swipe 540 1900 540 900 200 </dev/null; sleep .8; done
tap 'Deleted messages"' 1.5; shot kp7; echo "list: $(texts 8)"; alive "deleted list"; back; back; echo "KEPT DONE"
