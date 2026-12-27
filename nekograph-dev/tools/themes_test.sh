# LIMIT 900
# Telegraph's built-in themes. 1: order, names, every color of each, the night, the file, the backup, the lists they stand in, their menu, the look before one is used, a new start.
# 2: pictures of all 27, changed while the page is open: shots/th-<number of Telegraph>-<list|chat|settings>.png. Made-up chats; nothing leaves the phone. usage: themes_test.sh [1|2]...
. "$(dirname "$0")/home_lib.sh"
$ADB shell cmd uimode night no </dev/null >/dev/null
# the themes stand in one row, which is moved until this one can be seen
ROW=
bring() { local i; U=$(ui); ROW=${ROW:-$(at 'Telegraph\"' | cut -d' ' -f2)}; for i in 1 2 3 4 5 6; do [ -n "$(at "$1")" ] && break; $ADB shell input swipe 900 $ROW 300 $ROW 700 </dev/null; sleep .6; U=$(ui); done; }
for p in ${@:-1 2}; do
  fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
  if [ $p = 1 ]; then
    echo "- the themes"; proof themes 0 90
    echo "- where they can be chosen"; proof themes 1
    echo "- the menu of one, and the look before it is used"; proof themes 2; sleep 1; shot th-page; bring 'Red\"'; hold 'Red\"'
    seen=$(texts 8); has "$seen" 'Theme Preview,Export' 'the menu has the look and the file'; hasnt "$seen" 'Delete' 'and nothing that deletes it'; shot th-menu
    tap 'Theme Preview' 1.5; shot th-preview; back; proof themes 3
    bring 'Red\"'; hold 'Red\"'; tap 'Theme Preview' 1.5; tap 'Apply\"' 1.5; proof themes 4
    echo "- a new start"; start; proof themes 5
  else
    for page in list chat settings; do
      case $page in chat) bash tools/t.sh chat -990007 12 >/dev/null;; settings) start >/dev/null; bash tools/t.sh page neko >/dev/null;; esac; sleep 2
      # the answers of the page before have the same numbers
      $ADB logcat -c -b main </dev/null
      for n in $(seq 0 26); do proof themes $((100 + n)) | grep -E 'FAIL|CRASHED|NOT RUNNING'; shot th-$n-$page >/dev/null; done; alive $page
    done
  fi
done
echo "THEMES DONE"
