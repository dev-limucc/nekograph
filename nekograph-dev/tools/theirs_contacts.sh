# Telegraph's contacts tab, its bar menu and the filter list. Only looks, no pictures: the names are real people.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell monkey -p $T -c android.intent.category.LAUNCHER 1 </dev/null >/dev/null 2>&1; sleep 5
tap 'Contacts\"' 1.5; tap 'Not now' 1.5; echo "contacts: $(texts 9)"
tap 'More options\"' 1.2; echo "menu: $(texts 12)"
tap 'Filter' 1.2; echo "filter: $(texts 12)"
$ADB shell am force-stop $T </dev/null
