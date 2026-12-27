# The hidden section with made-up chats: the code in the title bar, a wrong code, Back, the whole screen, unhide. Pictures: shots/hd1..hd8.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }
code() { $ADB shell input text "$1" </dev/null; sleep ${2:-1.2}; }
chats() { bash tools/t.sh names | tail -1 | sed 's/.*names//' | cut -c1-${1:-60}; }
ok() { [ "$1" = "$2" ] && echo "ok: $3" || echo "FAIL: $3: $1"; }
has() { chats 2000 | grep -qF "[Test group 3]" && echo yes || echo no; }
fresh; bash tools/t.sh home 24; sleep 1.5
page hidden; tap 'Enable Hidden Section' 1.5; code 5678; code 5678 1.5; shot hd1; echo "on: $(texts 16)"; bash tools/t.sh home 24; sleep 1.5; ok "$(has)" yes "in the list before"
$ADB shell input swipe 500 988 500 988 800 </dev/null; sleep 1.2; tap 'More options\"' 1; tap 'Hide\"' 1.5; shot hd2; ok "$(has)" no "gone after hiding"; alive "hide"
hold 'New Message'; sleep .5; shot hd3; echo "asks: $(texts 5)"; code 1111; shot hd7; ok "$(has)" no "a wrong code opens nothing"; back; back; alive "back twice"; ok "$(has)" no "back in the chat list"
hold 'New Message'; code 5678 1.5; shot hd4; ok "$(chats)" " [Test group 3]" "only the hidden chat"; alive "hidden section"
back; ok "$(has)" no "Back leaves the section"
bash tools/t.sh set hidden_full_page 1 >/dev/null; hold 'New Message'; sleep .5; shot hd8; pin 5678 2; ok "$(chats)" " [Test group 3]" "the whole screen opens it too"
$ADB shell input swipe 500 370 500 370 800 </dev/null; sleep 1.2; tap 'More options\"' 1; echo "menu: $(texts 12)"; tap 'Unhide\"' 1.5; shot hd5; ok "$(chats)" "" "nothing hidden any more"; back; sleep 1; shot hd6; ok "$(has)" yes "back in the list"; alive "unhide"; echo "HIDDEN DONE"
