# A link or a search result in the settings opens the page AND shows the row it means. The rows are far down, so they are only on the screen when the jump worked.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null
row() { # link, text of the row
  $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/$1" -p $P </dev/null >/dev/null 2>&1; sleep 2.2
  if ui | tr '>' '\n' | grep -q "text=\"$2\""; then echo "ok: $1"; else echo "FAIL $1: no '$2' on the screen"; shot rj-${1//\//-}; fi
  back; }
row notifications/reset 'Reset All Notifications'
row notifications/pinned-messages 'Pinned Messages'
row data/use-less-data 'Use Less Data for Calls'
row appearance/stickers-and-emoji/emoji/dynamic-order 'Dynamic Pack Order'
alive rows; echo "ROWJUMP DONE"
