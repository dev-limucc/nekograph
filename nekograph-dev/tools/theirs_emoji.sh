# Telegraph's emoji panel in Saved Messages: hold an emoji, look at the favourites. Pictures: shots/te1..5. Nothing is sent.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/saved-messages" -p $T </dev/null >/dev/null; sleep 6
$ADB shell input tap 85 2255 </dev/null; sleep 2; $ADB shell input tap 297 2273 </dev/null; sleep 1.5; shot te1
$ADB shell input swipe 330 2168 330 2168 900 </dev/null; sleep 1.2; shot te2; echo "after hold: $(texts 12)"
$ADB shell input swipe 540 1900 540 2150 300 </dev/null; sleep 1; shot te3
$ADB shell am force-stop $T </dev/null; echo "THEIRS EMOJI DONE"
