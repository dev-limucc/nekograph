# Categories with made-up chats: button, picker, filter in tabs, manager, editor, selection menu, start, limits. Pictures: shots/k1..k8.
. "$(dirname "$0")/home_lib.sh"
rows() { echo "$1: $(bash tools/t.sh tabs | tail -1 | grep -oE "[a-z]+=[1-9][0-9]*" | tr "\n" " ")"; }
fresh; bash tools/t.sh home; sleep 2; alive home
bash tools/t.sh category x -2; bash tools/t.sh categories "Family,Study,Empty" 5; sleep 1; bash tools/shot.sh k1; alive "categories made"
tap 'Categories' 1.2; bash tools/shot.sh k2; alive picker; tap 'Family' 1.2; bash tools/shot.sh k3; rows "Family"; alive "filter on"
tap 'Group&#10;' 1; rows "Family, tab Group"; bash tools/shot.sh k4; tap 'All( Chats)?("|&#10;)' 1
tap 'Categories' 1.2; tap 'All Chats \(|All Chats' 1; rows "All"
tap 'Categories' 1.2; U=$(ui); p=$(at 'Categories'); $ADB shell input tap $p </dev/null; sleep 1.5; bash tools/shot.sh k5; alive manager
tap 'Add' 1.5; bash tools/shot.sh k6; alive editor; $ADB shell input text Sport </dev/null; sleep .5; tap 'Done' 1.5; bash tools/shot.sh k7; alive "new category, choose chats"
$ADB shell input keyevent 4 </dev/null; sleep 1; bash tools/shot.sh k8; alive back
$ADB shell am force-stop $P </dev/null; $ADB shell am start -W -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep Status; sleep 3; bash tools/t.sh home; sleep 2; tap 'Categories' 1.2; echo "after restart: $(ui | grep -oE 'content-desc="(Family|Study|Sport|Empty)[^"]*"' | cut -d'"' -f2 | tr '\n' ',')"
$ADB shell input keyevent 4 </dev/null; bash tools/t.sh categories "$(seq -s, 1 51)" 1; alive "limit"; echo "CATEGORY DONE"
