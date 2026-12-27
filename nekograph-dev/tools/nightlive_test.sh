# Turns dark and light again while a page is open, and compares it with the same page opened afresh. usage: nightlive_test.sh <page>... (s:<key> = a section of our settings, l:<link> = a page of Telegram). Pictures: shots/nl-<page>-<1 light, 2 turned dark, 3 dark, 4 turned light>.
. "$(dirname "$0")/home_lib.sh"
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; sleep ${2:-1.8}; }
open() {
  case $1 in
    home) bash tools/t.sh home 24;; chat) bash tools/t.sh chat 880000001 30;; group) bash tools/t.sh chat -990003 30;; profile) bash tools/t.sh profile x 4;; people) bash tools/t.sh people;; media) bash tools/t.sh media x 3;;
    s:*) bash tools/t.sh page ${1#s:};; l:*) $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/${1#l:}" -p $P </dev/null >/dev/null 2>&1;;
    *) bash tools/t.sh page $1;;
  esac 2>&1 | grep -i 'fail'; sleep 1.7; }
# a picture that was taken before the switch had reached the page is taken again
look() { shot $1; python tools/night_diff.py is $1 $2 || { sleep 1.5; shot $1; }; }
shut() { if [ $1 = home ]; then start >/dev/null; else back; fi; }
trap 'night no 0' EXIT
night no 0; fresh; bash tools/t.sh home 24 >/dev/null
for p in "$@"; do
  f=nl-$(echo $p | tr ':/' '--')
  open $p; look $f-1 light; night yes; look $f-2 dark; shut $p; open $p; look $f-3 dark; night no; look $f-4 light; shut $p; alive $p
done
python tools/night_diff.py "$@"; echo "NIGHTLIVE DONE"
