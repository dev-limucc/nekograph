# Telegraph's profile of a public channel: page, menu, special items, tabs. Pictures: shots/tp1..5. Only looks.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell am start -a android.intent.action.VIEW -d "tg://resolve?domain=${1:-TAndroidAPK}" -p $T </dev/null >/dev/null; sleep 7
$ADB shell input tap 430 209 </dev/null; sleep 2.5; shot tp1; echo "profile: $(texts 24)"
$ADB shell input tap 1003 209 </dev/null; sleep 1.5; shot tp2; echo "menu: $(texts 24)"
tap 'Special Items' 1.2; shot tp3; echo "special: $(texts 24)"; $ADB shell input tap 300 1500 </dev/null; sleep 1
$ADB shell input swipe 540 1900 540 600 300 </dev/null; sleep 2; shot tp4; echo "tabs: $(texts 24)"
$ADB shell am force-stop $T </dev/null; echo "THEIRS PROFILE DONE"
