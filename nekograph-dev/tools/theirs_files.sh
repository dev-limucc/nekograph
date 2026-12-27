# Telegraph's File Manager: tabs, filter, "All Chats" sheet, selection. Pictures: shots/tf1..tf6. Only looks.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell monkey -p $T -c android.intent.category.LAUNCHER 1 </dev/null >/dev/null 2>&1; sleep 6
$ADB shell input swipe 160 2270 160 2270 900 </dev/null; sleep 1.2; echo "links: $(texts 30 | grep -o 'Quick Links.*')"
tap 'File Manager' 2.5; shot tf1; echo "page: $(texts 40)"
tap 'Filter' 1.2; shot tf2; echo "filter: $(texts 6)"; back
tap 'All Chats' 1.2; shot tf3; echo "chats: $(texts 6)"; back
tap 'Files' 1.2; shot tf4; $ADB shell input swipe 540 900 540 900 800 </dev/null; sleep 1.2; shot tf5; echo "selected: $(texts 24)"
$ADB shell am force-stop $T </dev/null; echo "THEIRS FILES DONE"
