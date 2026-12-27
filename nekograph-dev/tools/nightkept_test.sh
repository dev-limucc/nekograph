# LIMIT 200
# What is kept while it is closed: the panels and menus of a chat, the menu of the list and the pages of the bottom tabs. Each is opened, closed, opened again after the change between light and dark, and compared with the same one after a fresh start. usage: nightkept_test.sh [chat|home]... Pictures: shots/nl-k-<which>-<1 light, 2 turned dark, 3 dark, 4 turned light>.
. "$(dirname "$0")/home_lib.sh"
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; sleep ${2:-2.2}; }
touch() { $ADB shell input tap $1 $2 </dev/null; }
# one <which> <x> <y> <number of the picture, or nothing> [stays]
one() { [ -n "$3" ] || { echo "NOT FOUND: $1"; return; }; touch $2 $3; if [ -n "$4" ]; then sleep 1.9; shot nl-k-$1-$4; else sleep 1.1; fi; [ -n "${5:-}" ] || back; }
# the tab Profile shows the owner of the app, so somebody made up is signed in, and no server may hear of that
open() { bash tools/t.sh signed x 1 >/dev/null; if [ $1 = chat ]; then bash tools/t.sh home 24 >/dev/null; sleep 1; bash tools/t.sh chat -990003 30; else bash tools/t.sh home tabs 24; fi 2>&1 | grep -i fail; sleep 1.7; }
places() { U=$(ui); D=$(at 'More options'); C=$(at 'Contacts'); S=$(at 'Settings'); F=$(at 'Profile'); L=$(at 'Chats'); }
round() {
  if [ $1 = chat ]; then one emoji 85 2255 "$2"; one attach 887 2255 "$2"; one dots 1003 208 "$2"; one message 260 2125 "$2"
  else one list $D "$2"; one contacts $C "$2" stays; one settings $S "$2" stays; one profile $F "$2" stays; touch $L; sleep .7; fi; }
trap 'night no 0; $ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
for p in ${@:-chat home}; do
  night no 0; $ADB shell cmd connectivity airplane-mode disable </dev/null; fresh; $ADB shell pm grant $P android.permission.CAMERA </dev/null; offline; open $p; [ $p = home ] && places; round $p ''; night yes; round $p 2; night no; round $p 4; alive $p
  start > /dev/null; open $p; round $p 1; night yes 0; start > /dev/null; open $p; round $p 3; alive $p
  if [ $p = chat ]; then python tools/night_diff.py k:emoji k:attach k:dots k:message; else python tools/night_diff.py k:list k:contacts k:settings k:profile; fi
done
echo "NIGHTKEPT DONE"
