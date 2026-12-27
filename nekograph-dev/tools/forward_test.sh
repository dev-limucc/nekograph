# The forward sheet from a message and from a selection: switches, tabs, contacts, menu, list and grid. Nothing is sent. Pictures: shots/w1..w8.
. "$(dirname "$0")/home_lib.sh"
switches() { echo "$1: $(ui | grep -oE '<node[^>]*content-desc="(Quote|Caption)"[^>]*' | sed -E 's|.*content-desc="([A-Za-z]+)".*selected="([a-z]+)".*|\1=\2|' | tr '\n' ' ')"; }
names() { echo "$1: $(ui | grep -oE '(text|content-desc)="[^"]*(Person|Test|Robot|Saved)[^"]*"' | cut -d'"' -f2 | cut -c1-16 | sort -u | tr '\n' ',')"; }
fresh; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive opened
msg '[^"]*Short 30' 1; tap 'Forward' 1.5; shot w1; alive "sheet of a message"; switches start; names "all chats"
tap 'Caption' .6; switches "caption off, so quote off"; tap 'Quote' .6; switches "quote on, so caption on"
$ADB shell input tap 500 1727 </dev/null; sleep .8; shot w2; alive "chat chosen"
back; ui | grep -q 'content-desc="Quote"' && back; ui | grep -q 'Short 30' && echo "back in the chat" || echo "NOT in the chat"
hold '[^"]*Message 29' 1; tap 'Forward' 1.5; shot w3; alive "sheet of a selection"
tap 'Group' 1; shot w4; alive "tab Group"; names "tab Group"
tap 'Contacts' 1; shot w5; alive "tab Contacts"; names "tab Contacts"; tap 'All' .8
tap 'More options' .8; shot w6; alive menu; tap 'Show as grid' 1; shot w7; alive grid
tap 'More options' .8; tap 'Show as list' .8; tap 'More options' .8; tap 'Select' 1; shot w8; alive "all selected"
echo "FORWARD DONE"
