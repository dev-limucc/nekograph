# Locked and hidden chats with made-up chats. Pictures: shots/lk1..lk10.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }
code() { $ADB shell input text "$1" </dev/null; sleep ${2:-1.2}; }
rows() { ui | grep -oE '(text|content-desc)="[^"]*(Test|Locked chat|Hidden)[^"]*"' | cut -d'"' -f2 | cut -c1-70 | head -${1:-8} | tr '\n' '|'; echo; }
fresh; bash tools/t.sh home 24; sleep 1.5
page lock_chats; echo "off: $(texts 6)"; tap 'Enable Lock Chats' 1.5; shot lk1; code 1234; code 1234 1.5; shot lk2; echo "on: $(texts 9)"; alive "lock code"; bash tools/t.sh home 24; sleep 1.5
$ADB shell input swipe 500 988 500 988 800 </dev/null; sleep 1.2; tap 'More options\"' 1; echo "hold menu: $(texts 14)"; tap 'Chat settings' 1.5; tap 'Lock chat\"' 1; echo "first time: $(texts 4)"; tap 'Lock\"' 1; shot lk3; back; sleep 1; shot lk4; echo "list: $(rows)"
$ADB shell input tap 500 864 </dev/null; sleep 1.5; shot lk5; echo "asks: $(texts 6)"; pin 9999; echo "wrong: $(texts 4)"; pin 1234 2; shot lk6; echo "inside: $(texts 5)"; alive "locked chat"; back; sleep 1
leave; echo "saved: $($ADB shell su 0 cat /data/data/$P/shared_prefs/neko_locks.xml </dev/null | grep -oE 'name="[a-z_0-9]+"' | tr '\n' ' ')"
echo "LOCKS DONE"
