# The structure against Telegraph: settings page, main menu, bar of held chats, and the new glass of attach, emoji, notice, date. Dark. Pictures: shots/or1..or8.
. "$(dirname "$0")/home_lib.sh"
all() { ui | grep -oE 'text="[^"]+"' | cut -d'"' -f2 | cut -c1-34 | tr '\n' '|'; }
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24; sleep 1; bash tools/t.sh page neko; sleep 1.2; shot or1; alive "settings"; echo "settings: $(all)"
$ADB shell input swipe 540 2000 540 500 250 </dev/null; sleep 1; shot or2; echo "settings, below: $(all)"
bash tools/t.sh page contacts; sleep 1; shot or3; alive "contacts settings"; echo "contacts: $(all)"; back; back
bash tools/t.sh home 24; sleep 1; tap 'More options"' 1; shot or4; echo "main menu: $(all)"; back
$ADB shell input swipe 500 988 500 988 800 </dev/null; sleep 1.2; tap 'More options"' 1; shot or5; alive "held chat"; echo "held: $(all)"; tap 'Clear Cache' 1.5; echo "clear cache: $(all | cut -c1-200)"; shot or6; back; back
bash tools/t.sh chat 880000001 30; sleep 1.5; $ADB shell input swipe 540 900 540 1700 200 </dev/null; sleep .3; shot or7; alive "date"
tap 'Emoji, stickers' 1.5; shot or8; alive "emoji"; back; tap 'Attach media' 1.8; shot or9; alive "attach"; back
bash tools/t.sh home 24; sleep 1; tap 'More options"' 1; tap 'In-app browser' 3; shot or10; alive "browser"; echo "browser: $(all | cut -c1-200)"
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "ORDER DONE"
