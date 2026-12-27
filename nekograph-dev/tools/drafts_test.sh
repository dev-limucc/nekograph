# Draft texts: add two, menu, search, order after a restart, and the tab of the emoji panel. Pictures: shots/d1..d8.
. "$(dirname "$0")/home_lib.sh"
type() { $ADB shell input text "$1" </dev/null; sleep .4; }
add() { tap 'Add' 1.2; tap 'Title' .5; type "$1"; tap 'Text' .5; type "$2"; }
panel() { U=$(ui); $ADB shell input swipe $(at 'Emoji, stickers') $(at 'Emoji, stickers') 900 </dev/null; sleep 1.8; }
fresh; bash tools/t.sh home; bash tools/t.sh page drafts; sleep 1.2; alive page
add Greeting 'Hello%sthere'; shot d1; alive editor; tap 'Save' 1.2
add Address 'Main%sstreet%s5'; tap 'Save' 1.2; shot d2; echo "two: $(texts 8)"
tap 'Greeting' 1; shot d3; alive menu; echo "menu: $(texts 4)"; back
tap 'Search' 1; type street; shot d4; echo "found: $(texts 8)"; back
tap 'Add"' 1; tap 'Title' .5; type x; back; back; shot d5; echo "leaving: $(texts 5)"
start; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive "chat after restart"
panel; shot d6; alive panel; echo "panel: $(texts 14)"
tap 'Greeting' .8; $ADB shell input swipe 500 2050 500 1850 300 </dev/null; sleep .6; tap 'Address' .8; shot d7; echo "input: $(ui | grep 'EditText' | grep -oE ' text="[^"]*"' | tr '\n' ' ')"
tap 'GIFs' .8; tap 'Emoji"' .8; shot d8; alive "other tabs"; echo "DRAFTS DONE"
