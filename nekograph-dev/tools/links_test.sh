# Quick Links: popup, editor, add link with a wrong and a right address, hide, restart. Pictures: shots/q1..q7.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home tabs; sleep 2; alive home; proof videos
U=$(ui); p=$(echo "$U" | grep -E 'text="Chats"|content-desc="Chats' | grep -oE 'bounds="[^"]*"' | tail -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); echo "chats tab at $p"
$ADB shell input swipe $p $p 800 </dev/null; sleep 1.2; bash tools/shot.sh q1; alive popup
tap 'Quick Links' 1.5; bash tools/shot.sh q2; alive editor
tap 'Add' 1.2; bash tools/shot.sh q3; alive types
tap 'Link"' 1.2; $ADB shell input text "not_an_address" </dev/null; tap 'Add"' .8; bash tools/shot.sh q4; alive "wrong address"
$ADB shell input keyevent $(printf "67 %.0s" $(seq 14)) </dev/null; $ADB shell input text "example.com" </dev/null; tap 'Add"' 1.2; tap 'Add"' 1.5; bash tools/shot.sh q5; alive "link added"
tap 'Categories' .8; bash tools/shot.sh q6; alive hide
$ADB shell am force-stop $P </dev/null; $ADB shell am start -W -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep Status; sleep 3; bash tools/t.sh home tabs; sleep 2; $ADB shell input swipe $p $p 800 </dev/null; sleep 1.2; bash tools/shot.sh q7; alive restart; echo "LINKS DONE"
