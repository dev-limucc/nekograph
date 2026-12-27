# LIMIT 320
# Telegraph's pro theme (1): the switch of a new theme, Edit in its menu, the pages of its colors, a color at once and in the file, what takes it back, a restart, the file on its way out and in,
# a backup, a theme that is not in use, a usual theme, a picture in the file, a full disk, and a theme that is deleted while its page is open.
# Pictures (2): shots/tp-<page>, by night tp-<page>-dark; then every row has a color of its own: shots/tp-see-<part of the app>. themes3_test.sh 1 or 2 runs one half.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; sleep 1.5; }
begin() { night no; fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; }
pages() { local i=10 n; for n in general main chat contacts menus profile settings new; do proof themes3 $i; shot tp-$n${1:-}; i=$((i + 1)); done; back; }
if [ ${1:-1} = 1 ]; then
  begin
  echo "- a pro theme is made, and Edit in its menu opens the pages"; proof themes3 0
  echo "- a color on each page"; proof themes3 1 60
  echo "- one row and one section back"; proof themes3 2
  # without an account the app starts with the page of the login, from where no theme can be opened
  echo "- a restart, the whole theme back"; start; bash tools/t.sh home 24 >/dev/null; sleep 1.5; proof themes3 3
  echo "- the file goes out and comes back, a theme that is not in use, a backup"; proof themes3 4
  echo "- a usual theme"; proof themes3 5
  echo "- a picture in the file, a full disk, the theme is deleted"; proof themes3 6
fi
if [ ${1:-2} = 2 ]; then
  begin
  echo "- the pages by day and by night"; pages; night yes; pages -dark; night no
  echo "- the badge of a pro theme among the others"; proof themes3 23; shot tp-list; back
  echo "- every row in its own color"; proof themes3 20; shot tp-see-list; tap 'More options\"'; shot tp-see-menu; back
  bash tools/t.sh chat -990007 12 >/dev/null; sleep 2; shot tp-see-chat; back
  proof themes3 21; shot tp-see-contacts; back
  bash tools/t.sh profile x 3 >/dev/null; sleep 2; shot tp-see-profile; back
  proof themes3 22; shot tp-see-settings; back
  alive "the painted app"
fi
echo "THEMES3 DONE"
