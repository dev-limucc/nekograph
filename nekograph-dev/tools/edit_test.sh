# Reset, replace links and delete links while a message is edited. Nothing is sent. Pictures: shots/e1..e7.
. "$(dirname "$0")/home_lib.sh"
field() { ui | grep 'EditText' | grep -oE ' text="[^"]*"' | tail -1 | cut -c1-200; }
# the button of the sheet comes last
last() { local p; p=$(ui | grep -E "(text|content-desc)=\"$1" | grep -oE 'bounds="[^"]*"' | tail -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); $ADB shell input tap $p </dev/null; sleep ${2:-1}; }
type() { $ADB shell input text "$1" </dev/null; sleep .5; }
fresh; bash tools/t.sh home; bash tools/t.sh page drafts; sleep 1.2
tap 'Add' 1.2; tap 'Title' .5; type Address; tap 'Text' .5; type 'NEWTEXT'; tap 'Save' 1.2; back
bash tools/t.sh chat 880000001 30; sleep 1.5; alive "chat"
bash tools/t.sh edit; sleep 1.5; shot e1; alive editing; echo "icons: $(ui | grep -oE 'content-desc="(Reset|Replace links|Delete links)[^"]*"' | tr '\n' ' ')"
type '%sexample.com/one%st.me/two'; echo "typed: $(field | tail -c 60)"
tap 'Delete links' 1.2; shot e2; alive "kinds of links"; echo "kinds: $(texts 8)"; last 'OK' 1.2; shot e3; echo "after delete: $(field | tail -c 60)"
type '%st.me/three'; tap 'Replace links' 1.2; last 'OK' 1.8; shot e4; alive "draft tab"; echo "tab: $(texts 12)"
tap 'Address' 1.2; shot e5; echo "after replace: $(field | tail -c 60)"
tap 'Reset' 1.2; shot e6; last 'Reset' 1.2; echo "after reset: $(field | tail -c 60)"
tap 'Cancel editing' 1.2; shot e7; alive "closed"; echo "icons left: $(ui | grep -cE 'content-desc="(Replace|Delete) links')"; echo "EDIT DONE"
