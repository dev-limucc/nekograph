# Backup in parts, the search of the settings, links to pages, and the general page (part 1); themes, the background of the chat list and the looks of a chat, suggestions,
# the AI window, the movement of pages, stories that save themselves, and a whole restore with its new start (part 2: backup3_test.sh). Nothing leaves the phone. Pictures: shots/bk1..bk3.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
if [ ${PART:-1} = 1 ]; then
  echo "- the file"; proof backup
  echo "- the settings"; proof base; proof base 1; proof base 2
  bash tools/t.sh page neko >/dev/null; sleep 1; tap 'More options\"'; tap 'Backup &amp;' 1.2; has "$(texts 8)" 'Back up app settings,Restore app settings' 'the menu of the first page has backup and restore'; shot bk1; back; back
  echo "- links"; link 'tg://settings/neko/search?query=seconds'; has "$(texts 40)" 'Format time with seconds: General' 'a link searches the settings'; shot bk2
  link tg://settings/neko/draft_texts; has "$(texts 40)" 'There are no draft texts yet' 'a link opens a page that has no list of rows'
  link tg://settings/neko/ghost_what; has "$(texts 40)" 'Ghost mode' 'the link of a hidden row leads to its switch'
  link tg://settings/neko/privacy; has "$(texts 40)" 'Hide sponsored messages' 'the link of a card shows it on the first page'; alive links
  start; bash tools/t.sh home 24 >/dev/null; sleep 1.5
  echo "- the general page"; proof general; proof general 1; echo "BACKUP2 DONE"
else
  echo "- the chat list and the looks of a chat"; proof list; proof list 1; proof list 2
  echo "- a new theme, and one from a file"; proof general 2
  echo "- the movement of pages, and stories"; proof general 3
  echo "- the AI window"; bash tools/t.sh chat -990007 12 >/dev/null; sleep 2; proof answer
  echo "- a restore to its end"; hasnt "$(bash tools/t.sh get time_seconds)" 'time_seconds=1' 'the setting is off before'; proof base 3; shot bk3; tap 'OK\"' 5
  has "$(bash tools/t.sh get time_seconds)" 'time_seconds=1' 'the app is there again, with what the file had'; alive restore; echo "BACKUP3 DONE"
fi
