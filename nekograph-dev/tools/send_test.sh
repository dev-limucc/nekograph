# Ask before sending, the beautifier, the voice changer. Not logged in, so nothing leaves the phone. Pictures: shots/s1..s9.
. "$(dirname "$0")/home_lib.sh"
field() { ui | grep 'EditText' | grep -oE ' text="[^"]*"' | tail -1 | cut -c1-80; }
write() { tap 'Message"' .6; $ADB shell input text "$1" </dev/null; sleep .8; }
# the button reports a wide area, only the circle at its right end reacts
send() { U=$(ui); set -- $(at 'Send"'); $ADB shell input tap 1003 $2 </dev/null; sleep 1.2; }
bubble() { ui | grep -oE "(text|content-desc)=\"[^\"]*$1[^\"]*\"" | tail -1 | cut -c1-90; }
fresh; $ADB shell pm grant $P android.permission.RECORD_AUDIO </dev/null; bash tools/t.sh home; bash tools/t.sh set send_confirm 31
bash tools/t.sh chat 880000001 30; sleep 1.5; alive chat
write askfirst; send; shot s1; alive "question"; echo "asks: $(texts 5)"
tap 'Cancel' .8; echo "kept after cancel: $(field)"; send; tap 'Send"' 1.2; echo "sent after yes: $(bubble askfirst) field: $(field)"
bash tools/t.sh set send_confirm 0; bash tools/t.sh set beautifier 1; write boldtext; send; shot s2; alive bold; echo "bold: $(bubble boldtext)"
bash tools/t.sh set beautifier 0; back; tap 'More options' 1.2; echo "menu: $(texts 14)"; tap 'Message beautifier' 1.2; shot s3; alive looks; back
echo "SEND DONE"
