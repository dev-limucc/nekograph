# Special contacts, contact changes, tracker, online contacts. Pictures: shots/pe1..pe10.
. "$(dirname "$0")/home_lib.sh"
page() { bash tools/t.sh page "$1" 0; sleep 1.8; }
fresh; $ADB shell pm grant $P android.permission.POST_NOTIFICATIONS </dev/null; bash tools/t.sh home 24; sleep 1.5
bash tools/t.sh people contacts 12; sleep 1.5; bash tools/t.sh events x 0; sleep 2; alive "events"
echo "notices: $($ADB shell dumpsys notification --noredact </dev/null | grep -oE 'android.text=String \([^)]*\)' | sort -u | tr '\n' ' ')"
echo "saved: $($ADB shell su 0 sqlite3 /data/data/$P/databases/neko.db "'select person_id, special, special_since>0, tracked_since>0 from person_watch'" </dev/null 2>&1 | tr '\n' ' ')"
page changes; shot pe1; echo "changes: $(texts 12)"
tap 'Person 1' 1.5; shot pe2; echo "one person: $(texts 12)"; back; sleep 1
tap 'More options\"' 1; echo "more: $(texts 8)"; tap 'All changes' 1; tap 'Show\"' 1; shot pe3; echo "filter: $(texts 10)"; back; back; sleep 1
page special; shot pe4; echo "special: $(texts 12)"; tap 'Settings\"' 1; back; sleep 1
page tracker; shot pe5; echo "tracker: $(texts 10)"; tap 'Person 1' 1.5; shot pe6; echo "times: $(texts 10)"; back; back; sleep 1
page online; shot pe7; echo "online: $(texts 10)"; alive "online"; back; sleep 1
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/contact_changes" -p $P </dev/null >/dev/null; sleep 2; shot pe8; echo "settings: $(texts 10)"
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/special_contacts" -p $P </dev/null >/dev/null; sleep 2; shot pe9; alive "settings"; echo "PERSONS DONE"
