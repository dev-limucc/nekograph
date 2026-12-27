# Special forward with two messages: menu, page, editor, links, text, order, sheet, leaving. Nothing is sent. Pictures: shots/y1..y9.
. "$(dirname "$0")/home_lib.sh"
bubbles() { echo "$1: $(ui | grep -oE '(text|content-desc)="[^"]*(Short 30|Message 29|XYZ|TOP|Empty message)[^"]*"' | cut -d'"' -f2 | cut -c1-130 | tr '\n' '|')"; }
# the icon of the bar; the button at the bottom has the same name
icon() { U=$(ui | grep 'content-desc=' | sed 's/ text="[^"]*"//'); local p=$(at "$1"); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "NOT FOUND: $1"; sleep ${2:-1}; }
fresh; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive opened
hold '[^"]*Message 29' 1; msg '[^"]*Short 30' .6
icon 'Forward' 1; shot y1; alive "forward menu"
tap 'Special forward' 2; shot y2; alive "page"; bubbles "page"
msg '[^"]*Short 30' 1.2; shot y3; alive "editor"
$ADB shell input text XYZ </dev/null; sleep .6; tap 'Show in the message' 1; shot y4; alive "typed"; bubbles "typed"
back; sleep .5; ui | grep -q 'Discard changes' && { echo "asked too early"; tap 'Cancel' .6; }
tap 'Edit"' .8; tap 'Delete all links' 1; tap 'Other links' .4; shot y5; tap 'OK"' 1; alive "links"; bubbles "links gone"
tap 'Edit"' .8; tap 'Replace all texts' 1.2; $ADB shell input text TOP </dev/null; tap 'Add text to start' .5; shot y6; tap 'Done' 1; alive "text"; bubbles "TOP added"
hold '[^"]*Message 29' 1; shot y7; alive "selected"; bubbles "before moving"
echo "$(ui | grep -oE 'content-desc="[^"]+"' | cut -d'"' -f2 | cut -c1-30 | tr '\n' ',')"
tap 'Previous search result' 1; shot y8; alive "moved"; bubbles "after moving"
tap 'Send' 1.5; shot y9; alive "sheet"; back; back; back; sleep .5
ui | grep -q 'Discard changes' && echo "asks before leaving" || echo "NO question before leaving"
tap 'Discard' 1.2; alive "left"; ui | grep -q 'Special forward' && echo "STILL on the page" || echo "left the page"
echo "SPECIAL DONE"
