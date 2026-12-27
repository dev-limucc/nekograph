# Bookmark, jump and the menu of a made-up chat. Pictures: shots/f1..f5.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home; sleep 2; bash tools/t.sh first items_chat_menu
bash tools/t.sh chat 880000001 30; sleep 2; alive opened
msg '[^"]*Short 30' 1; shot f1; echo "message menu: $(texts 16)"; tap 'Bookmark' 1.2; shot f2; alive "bookmark set"
$ADB shell input swipe 500 900 500 1900 150 </dev/null; sleep 1.5; tap 'More options' 1; echo "menu: $(texts 16)"
tap 'Go to bookmark' 1.5; shot f3; alive "went to bookmark"
msg '[^"]*Short 30' 1; echo "bookmark entry: $(texts 20 | tr ',' '\n' | grep -i bookmark)"; back
tap 'More options' 1; tap 'First message' 2; shot f4; alive "first message"
echo "PAGES DONE"
