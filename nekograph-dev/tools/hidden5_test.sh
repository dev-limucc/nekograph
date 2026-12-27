# LIMIT 300
# Hidden and locked chats, second round: what pages keep of chats that they do not show, the history of calls, names in rows and for a screen reader, what ends together with the section or with a sheet,
# what belongs to a hidden person, the end of a search for music. The steps are in HiddenRestTest. Leaving the app with a page open is in hidden5b.
# Without a login, nothing is sent.
. "$(dirname "$0")/home_lib.sh"
log() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r'; }
# does a step and waits for its end; a page that never gets right takes ten seconds
step() {
  local i; W=.2 bash tools/t.sh hiding $1 >/dev/null
  for i in $(seq 100); do alive "$1"; log | grep -q "$1 is through" && break; sleep .3; done
  log | grep -oE '(ok:|FAIL).*'; [ $i -lt 100 ] || echo "FAIL $1 does not end"
}
# the answers of a long step have to fit into the log beside the notes of the app
fresh; $ADB logcat -G 8M </dev/null; bash tools/t.sh home 24 >/dev/null; sleep 1.5
for s in begin kept calls named ends kin music; do step $s; done
alive "hidden chats"; echo "HIDDEN5 DONE"
