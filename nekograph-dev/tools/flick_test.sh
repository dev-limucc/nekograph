# Bottom tabs: a flick up is a hold, and what each opens; the top of the settings tab. Pictures: shots/fl*.png
. "$(dirname "$0")/home_lib.sh"
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home tabs; sleep 2; alive home
names() { ui | grep -oE '(text|content-desc)="[^"]+"' | cut -d'"' -f2 | cut -c1-30 | tail -${1:-12} | tr '\n' '|'; }
for n in Chats Contacts Settings Profile; do
  U=$(ui); p=$(at "$n" ); [ -n "$p" ] || { echo "NOT FOUND: $n"; continue; }; set -- $p
  $ADB shell input swipe $1 $2 $1 $(($2-500)) 90 </dev/null; sleep 1.8; shot fl$n; alive "flick $n"; echo "$n: $(names 14)"; back; sleep .8
done
tap 'Settings' 1.5; shot flset; alive settings; echo "top: $(ui | grep -oE 'text="[^"]+"' | cut -d'"' -f2 | head -12 | tr '\n' '|')"
tap 'Manage accounts' 1.5; shot flacc; alive accounts
$ADB shell cmd connectivity airplane-mode enable </dev/null; sleep 2; bash tools/t.sh accounts 3 3; sleep 1; bash tools/t.sh set accounts_active_max 2; bash tools/t.sh page accounts; sleep 1.2; shot flmax; echo "options: $(names 30)"; tap 'Manage accounts' 1.5; shot flrest; alive rest; echo "rest: $(names 24)"
bash tools/t.sh set accounts_active_max 10; $ADB shell cmd connectivity airplane-mode disable </dev/null
$ADB shell am start -W -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep Status; bash tools/t.sh home 24; sleep 1; tap 'More options"' 1; tap 'In-app browser' 3; shot flweb; alive browser; echo "browser: $(names 8)"
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "FLICK DONE"
