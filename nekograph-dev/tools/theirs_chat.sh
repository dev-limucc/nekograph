# Telegraph's public channel: chat, message menu, chat menu. Pictures: shots/tc1..3. Only looks.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell am start -a android.intent.action.VIEW -d "tg://resolve?domain=TAndroidAPK" -p $T </dev/null >/dev/null; sleep 7
shot tc1; $ADB shell input tap 700 960 </dev/null; sleep 1.5; shot tc2; echo "menu: $(texts 24)"; back
$ADB shell input tap 1003 209 </dev/null; sleep 1.5; shot tc3; echo "chat menu: $(texts 24)"; back

$ADB shell am force-stop $T </dev/null; echo "THEIRS CHAT DONE"
