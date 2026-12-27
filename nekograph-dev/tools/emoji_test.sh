# Favourite emojis: add by holding, section and tab, hold on the tab, order page, remove. Pictures: shots/ef1..ef7.
. "$(dirname "$0")/home_lib.sh"
panel() { local p; U=$(ui); p=$(at 'Emoji, stickers'); $ADB shell input tap $p </dev/null; for _ in 1 2 3 4 5; do sleep 1; ui | grep -q 'desc="Emoji"' && break; done; tap 'Emoji"' .8; }
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null; sleep 2; }
fresh; bash tools/t.sh home 24; bash tools/t.sh chat 880000001 30; sleep 1.5
panel; shot ef1; alive "panel"; U=$(ui); echo "cells: $(echo "$U" | grep -oE 'content-desc="[^" -~]{1,8}"' | head -12 | tr '\n' ' ')"
hold '&#128514;'; hold '&#128557;'; shot ef2; alive "added"; echo "after two holds: $(texts 30)"
tap '&#128514;' .6; $ADB shell input tap 69 1856 </dev/null; sleep .8; shot ef3; alive "tab"
$ADB shell input swipe 69 1856 69 1856 800 </dev/null; sleep 1; shot ef4; echo "menu: $(texts 4)"; tap 'Reorder' 1.5; shot ef5; alive "order"; echo "order: $(texts 6)"; back; back; sleep 1
panel; hold '&#128514;'; shot ef6; echo "question: $(texts 5)"; tap 'Remove"' 1; shot ef7; alive "removed"
$ADB shell input tap 72 2272 </dev/null; sleep 1.5; shot ef8; alive "search"; back; back
page chat; echo "options: $($ADB shell input swipe 540 1900 540 300 200 </dev/null; sleep 1; texts 30)"; echo "EMOJI DONE"
