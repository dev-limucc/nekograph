# LIMIT 260
# An app from before version 15 becomes this one (1): each setting has another value than its default, then the app starts; what went back, what stays, the way back, a second start, a start that can write no backup.
# The button that saves what is seen once, on the open photo, video, round video and voice message (2). start15_test.sh 1 or 2 runs one half. Nothing leaves the phone. Pictures: shots/s151..s157.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
TOLD='now starts with new settings'
# made-up accounts, without a network. At first there is one: Telegram logs out an account that has no key from the server
people() { local i; $ADB shell cmd connectivity airplane-mode disable </dev/null; sleep 3; fresh; sleep 4; offline
  for i in $(seq 8); do bash tools/t.sh accounts $1 $1 | grep -q "accounts $1 selected" && break; sleep 1; done
  for i in $(seq 8); do $ADB shell su 0 grep -q 'name=.user.' /data/data/$P/shared_prefs/userconfig$(($1-1)).xml </dev/null && break; sleep 1; done; }
# waits for the one word to the user
told() { local i t; for i in 1 2 3 4 5 6; do t=$(texts 40); case "$t" in *"$TOLD"*) echo "ok: $1"; return;; esac; sleep 1; done; echo "FAIL $1: $t"; }
if [ ${1:-1} = 1 ]; then
  v=$($ADB shell dumpsys package $P </dev/null | tr -d '\r' | grep -oE 'version(Code|Name)=[^ ]+' | head -2 | tr '\n' ' '); echo "the phone says: $v"
  echo "$v" | grep -qE 'versionCode=[0-9]{4}[0-9]{3} ' && echo "$v" | grep -qE 'versionName=[0-9.]+-[0-9]+ ' && echo "ok: Telegram's number, then ours" || echo "FAIL the number of the version: $v"
  # always online switches itself off where Android saves battery
  $ADB shell dumpsys deviceidle whitelist +$P </dev/null >/dev/null
  people 2; hasnt "$(texts 40)" "$TOLD" 'a new app has nothing to say'
  echo "- the old app, with codes for locked and hidden chats and accounts"; bash tools/t.sh away codes >/dev/null; sleep 1; proof start 0; start
  echo "- its first start as this version"; told 'the user is told once, and where the old settings are'; shot s151; tap 'Restart"' 6; alive restarted; proof start 1; shot s152
  echo "- the second start does nothing"; bash tools/t.sh set time_seconds 1 >/dev/null; bash tools/t.sh set ghost 0 >/dev/null; sleep 1; start; sleep 3; hasnt "$(texts 40)" "$TOLD" 'it is not said again'; has "$(bash tools/t.sh get time_seconds)" 'time_seconds=1' 'what was changed since stays'
  bash tools/t.sh set ghost 1 >/dev/null; bash tools/t.sh set time_seconds 0 >/dev/null
  echo "- the way back"; bash tools/t.sh page neko >/dev/null; sleep 1.5; tap 'More options"'; tap 'Backup &amp;' 1.2; has "$(texts 12)" 'Settings before version 15' 'the menu of the backup has the old settings'; shot s153
  tap 'Settings before version 15"' 1.2; has "$(texts 12)" 'is put back as it was' 'it asks first'; tap 'Restore"' 2.5; tap 'OK"' 6; alive restored; proof start 2; shot s154
  echo "- no backup can be written"; proof start 3; start; sleep 4; hasnt "$(texts 40)" "$TOLD" 'nothing is said'; proof start 4
  start; told 'the next start has room for it'; tap 'Restart"' 6; alive again; proof start 5; shot s155
  $ADB shell cmd connectivity airplane-mode disable </dev/null; echo "START15 1 DONE"
fi
if [ ${1:-2} = 2 ]; then
  # copies of an earlier test: what is in the gallery is not saved again
  $ADB shell 'rm -f /sdcard/Pictures/Telegram/*_20251224_* /sdcard/Movies/Telegram/*_20251224_* /sdcard/Download/Telegram/*_20251224_*' </dev/null >/dev/null 2>&1
  kinds; bash tools/t.sh home 24 >/dev/null; sleep 1.5
  for k in 0 1 2 3; do filled 2; sleep 1; bash tools/t.sh where 0 $k >/dev/null; sleep 1.5; proof oncesave $k; alive "kind $k"; back; done
  echo "- the button"; filled 2; sleep 1; touch_kind 0 .8; shot s156; back; touch_kind 2 .8; shot s157; alive "the viewers"
fi
echo "START15 DONE"
