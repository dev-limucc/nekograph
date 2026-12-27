# ID finder, contact filter, menu of a name, removing members by kind. Pictures: shots/fi1..fi9.
. "$(dirname "$0")/home_lib.sh"
page() { bash tools/t.sh page "$1" 0; sleep 1.8; }
type() { $ADB shell input text "$1" </dev/null; sleep 1; }
wipe() { $ADB shell input keyevent --longpress $(printf ' 67%.0s' $(seq 1 14)) </dev/null; sleep .5; }
fresh; bash tools/t.sh home 24; sleep 1.5; bash tools/t.sh people contacts 12; sleep 1.5
page finder; type ab; shot fi1; echo "short: $(texts 6)"; wipe; type 1abcd; echo "number first: $(texts 6)"; wipe; type good_name; sleep 1; shot fi2; echo "asked: $(texts 6)"; alive "finder"; back; back; sleep 1
page online; shot fi3; echo "online: $(texts 12)"; alive "online"; tap 'More options\"' 1; shot fi4; echo "bar: $(texts 6)"
tap 'Filter contacts' 1; shot fi5; echo "kinds: $(texts 12)"; tap 'Mutual contacts' 1.2; shot fi6; echo "mutual: $(texts 12)"; tap 'More options\"' 1; tap 'Change sorting' 1.5; alive "sorted by name"; echo "by name: $(texts 12)"; back; sleep 1
bash tools/t.sh profile x 12; sleep 2.5; hold 'Test group 3'; shot fi7; echo "name: $(texts 8)"; alive "menu of a name"; back
tap 'More options\"' 1; tap 'Special items' 1; shot fi8; echo "special: $(texts 12)"; tap 'Remove members' 1.2; shot fi9; echo "remove: $(texts 10)"; alive "remove"; echo "FINDER DONE"
