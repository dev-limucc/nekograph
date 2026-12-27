# Takes rows off every page whose bubbles come from many chats: the download queue, the favorites, the messages of a special forward. Pictures: shots/rm1..rm6.
. "$(dirname "$0")/home_lib.sh"
T() { bash tools/t.sh "$@" >/dev/null; }
count() { ui | grep -oE "(text|content-desc)=\"[^\"]*$1" | sort -u | wc -l; }
fewer() { [ "$2" -lt "$1" ] && echo "ok: $3 ($1, then $2)" || echo "FAIL $3: $1, then $2"; }
# the icon of the bar; a button below can have the same name
icon() { local p; U=$(ui | grep 'content-desc=' | sed 's/ text="[^"]*"//'); p=$(at "$1"); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "NOT FOUND: $1"; sleep ${2:-1}; }
FILE='\.(pdf|mp4|zip|mp3|apk)'; ITEM='(Short|Message) [0-9]+'
fresh; T files x 6; sleep 1.5; T page qpage; sleep 2; A=$(count "$FILE")
$ADB shell input swipe 420 1700 421 1700 800 </dev/null; sleep 1; icon 'Delete"' 1; shot rm1; tap 'OK"' 1.5; alive "a download taken off the queue"
fewer $A "$(count "$FILE")" "a download goes from the page of the queue"; shot rm2; back
T home 24; T chat 880000001 30; sleep 2; T stars x 4; sleep 1; tap 'More options' 1; tap 'Favorite messages' 1.8; A=$(count "$ITEM"); shot rm3
hold '[^"]*(Short|Message) 2[0-9]' 1; icon 'Delete"' 1; tap 'OK"' 1.5; alive "a favorite taken off"; fewer $A "$(count "$ITEM")" "a favorite goes from its page"; shot rm4; back
hold '[^"]*Message 29' 1; msg '[^"]*Short 30' .6; icon 'Forward' 1; tap 'Special forward' 2; A=$(count "$ITEM")
hold '[^"]*Message 29' 1; shot rm5; icon 'Delete"' 1; tap 'Delete"' 1.5; alive "a message taken off a special forward"; fewer $A "$(count "$ITEM")" "a message goes from the special forward"; shot rm6
echo "REMOVE DONE"
