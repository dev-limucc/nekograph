# Menu of a member, storage page. Pictures: shots/mm1..mm6.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p app.nekograph.beta </dev/null >/dev/null; sleep 2; }
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
fresh; bash tools/t.sh home 24; sleep 1; bash tools/t.sh chat -990003 30; sleep 2
$ADB shell input swipe 72 1530 72 1530 700 </dev/null; sleep 1.5; shot mm1; echo "picture menu: $(texts 10)"; alive "menu of a picture"
tap 'Show media' 2; shot mm2; echo "media: $(texts 8)"; alive "media of a member"; back; sleep 1
page storage; shot mm3; echo "storage: $(texts 14)"; tap 'Telegram directory' 1; shot mm4; back; back; page storage
tap 'Storage cleaner' 1.2; shot mm5; echo "cleaner: $(texts 9)"; tap 'Clear Cache' 2.5; shot mm6; echo "after: $(texts 9)"; alive "cleaner"
bash tools/t.sh set storage_names 1; bash tools/t.sh get storage_names; back; back
# who gets which lines, and what they ask the server for: without a network, so that nothing goes out
offline; bash tools/t.sh chat -990003 30 >/dev/null; sleep 2; proof member; echo "MEMBER DONE"
