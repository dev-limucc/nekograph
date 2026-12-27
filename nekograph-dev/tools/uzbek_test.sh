# Uzbek alphabets when sending, links without tracking, the app in Uzbek Cyrillic and in the new Latin, our texts in Russian and Uzbek.
# The build has to put values-ru and values-uz into Telegram's tables of texts (p163), or t ours says FAIL. Not logged in, nothing leaves the phone; the language packs are made up. WALK=60 also opens every page in Cyrillic within these seconds. Pictures: shots/uz1..uz6.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; U=$(ui); }
t() { bash tools/t.sh uzbek "$1" ${2:-0} | tr -d '\r' | sed 's/^I NekoTest: //'; }
letters() { bash tools/t.sh set uzbek_interface $1; sleep 1.5; }
# a whole line of the database rows in S
row() { echo "$S" | grep -qxF -- "$1" && echo "ok: $2" || echo "FAIL $2: $S"; }
# something on the screen in U
shows() { [ -n "$(at "$1")" ] && echo "ok: $2" || echo "FAIL $2: $(echo "$U" | grep -oE 'text="[^"]+"' | cut -d'"' -f2 | tail -20 | tr '\n' '|')"; }
# the button reports a wide area, only the circle at its right end reacts
# a busy phone still writes when the command has ended
type_in() { local p; tap 'Message"' .6; MSYS_NO_PATHCONV=1 $ADB shell "input text \"$1\"" </dev/null; for i in 1 2 3 4 5 6 7 8; do U=$(ui); echo "$U" | grep -qF -- "${1##*%s}" && break; sleep .5; done; p=$(at 'Send"'); [ -n "$p" ] && $ADB shell input tap 1003 ${p#* } </dev/null || echo "NOT FOUND: Send"; sleep 1.2; U=$(ui); }

fresh; bash tools/t.sh home 24; sleep 1
for part in words links door texts speed; do t $part; done; alive "tables"

# captions and copies through the sender into the database
bash tools/t.sh set uzbek_typed 1; W=2 t send; S=$(t sent)
row 'mine photo: салом @user https://x.uz/ қалин {Bold қалин}' "caption of a photo"
row "mine: йўқ https://youtu.be/a" "text without the field"
row 'copy: salom https://x.uz/?utm_source=a' "copied text stays"
row 'copy photo: salom https://x.uz/?utm_source=a' "copied caption stays"
alive "sending"

# typed into the field: once, for the new alphabet would make işoq of ishoq
bash tools/t.sh set uzbek_typed 3; bash tools/t.sh chat 880000001 30; sleep 1.5
type_in "is'hoq%sshahar%shttps://x.uz/?utm_source=a"; shot uz1; shows '[^"]*ishoq şahar https://x.uz/[^?]' "typed text"; alive "typed text"
bash tools/t.sh set uzbek_typed 0; back; back

# the app in Uzbek: as in the language, then chosen on the page, then after a new start
W=2.5 t pack; t shown 0; t ours
page uzbek_interface; shows 'Ilova alifbosi: Tildagidek' "row of the alphabet"; shot uz2
tap 'Ilova alifbosi' 1; shot uz3; tap 'Kirill' 1.5; U=$(ui); shot uz4; shows 'Илова алифбоси: Кирилл' "page in Cyrillic at once"; shows 'Умумий' "its title"; alive "Cyrillic"
t shown 1; back
[ -z "${WALK:-}" ] || { bash tools/t.sh page neko; W=$WALK bash tools/t.sh walk >/dev/null; $ADB logcat -d -s NekoTest:I </dev/null | grep -o 'walked [0-9]*' || echo "FAIL the walk did not end"; alive "all pages in Cyrillic"; back; }
letters 2; t shown 2; alive "new Latin"; start; bash tools/t.sh home 24; t shown 2; page uzbek_interface; shot uz5; shows 'Ilova alifbosi: Yangi lotin' "kept after a new start"; alive "new start"
letters 0; t shown 0; letters 1

# Russian, where the choice for Uzbek changes nothing
W=2.5 t pack 1; t ours; page general; shot uz6; shows 'Общие' "page in Russian"; alive "Russian"
echo "UZBEK DONE"
