# Screen light, translation of a typed text, Uzbek alphabets, own font from a file. Not logged in, nothing leaves the phone. Pictures: shots/in1..in6.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }
light() { $ADB shell dumpsys window windows </dev/null | grep -A3 "Window{.* $P}" | grep -c 'APPLICATION_OVERLAY'; }
fresh; bash tools/t.sh home 24; bash tools/t.sh uzbek x 0
$ADB shell appops set $P SYSTEM_ALERT_WINDOW deny </dev/null
bash tools/t.sh chat 880000001 30; sleep 1; tap 'Message"' .6; $ADB shell input text goodmorning </dev/null; sleep .8
U=$(ui); set -- $(at 'Send"'); $ADB shell input swipe 1003 $2 1003 $2 900 </dev/null; sleep 1; shot in1; echo "send menu: $(texts 8)"
tap 'Translate' 2; shot in2; echo "sheet: $(texts 10)"; alive "translate a typed text"; tap 'Replace' 1; echo "replace before a translation keeps the sheet: $(texts 4)"; back; back; back
page screen_light_page
echo "general: $(texts 14)"; tap 'Screen light' 1; shot in3; echo "asks for access: $(texts 5)"; back
$ADB shell appops set $P SYSTEM_ALERT_WINDOW allow </dev/null; tap 'Screen light' 1; tap 'Enable filter' 1; shot in4; echo "light on: $(light)"; tap 'Night filter' 1; shot in5; alive "screen light"
leave; echo "light at home: $(light)"; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null; sleep 1.5; echo "light back: $(light)"
$ADB shell appops set $P SYSTEM_ALERT_WINDOW deny </dev/null; leave; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null; sleep 1.5; alive "access taken away"; echo "INPUT DONE"
