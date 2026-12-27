# A settings file opened from a chat, the file entry of the send menu. Pictures: shots/bu1..bu4.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1
echo '{"nekograph":1,"app":{"tabs_no_main":1,"tabs_invert":1},"account":{}}' > logs/bu.json; F=/sdcard/Android/data/$P/files/bu.json; MSYS_NO_PATHCONV=1 $ADB push logs/bu.json $F </dev/null >/dev/null 2>&1
bash tools/t.sh apk "$F" 1; sleep 1; shot bu1; echo "asks: $(texts 6)"; tap 'Restore"' 1.2; shot bu2; echo "asks once more: $(texts 6)"; tap 'Restore"' 1.5; tap 'OK"' 6; alive "restored"
for k in no_main invert; do bash tools/t.sh get tabs_$k | grep -q "=1 " && echo "ok: tabs_$k taken over" || echo "FAIL tabs_$k: $(bash tools/t.sh get tabs_$k)"; done
bash tools/t.sh chat 880000001 30; sleep 1.5; tap 'Message"' .8; $ADB shell input text https://example.com/a.pdf </dev/null; sleep 1; U=$(ui); set -- $(at 'Send"'); $ADB shell input swipe 1003 $2 1003 $2 900 </dev/null; sleep 1.2; shot bu3; echo "send menu: $(texts 12)"; alive "send menu"
tap 'Send the file' 2.5; shot bu4; echo "not logged in: $(texts 8)"; alive "link file"; echo "BACKUP DONE"
