# Kept messages in every case: deleted by push and by update, known only from a notification, Telegram's tables emptied, deleted by himself, limits, earlier texts, files, albums, the menu, swipe, a restart, the lists. Made up on the phone, nothing is sent. Pictures: shots/k21..k26.
. "$(dirname "$0")/home_lib.sh"
do_() { W=${W:-.5} bash tools/t.sh "$@" >/dev/null; }
said() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r' | grep -oE 'NekoTest: .*' | cut -c11-; }
# a part of Kept2Test: it runs by itself, says ok or FAIL for every claim and at the end that it is through
part() {
  local i; echo "-- $1"; W=.2 do_ kept2 $1 ${2:-0}
  for i in $(seq 70); do said | grep -q "^$1 is through" && break; sleep .3; done
  said | grep -v "is through"; said | grep -q "^$1 is through" || echo "FAIL $1 is not through"; alive "$1"
}
# over a message to the left, as to answer it; before its text stands who has sent it
swipe() { local p; U=$(ui); p=$(at "[^\"]*$1"); [ -n "$p" ] && $ADB shell input swipe 900 ${p#* } 400 ${p#* } 250 </dev/null || echo "NOT FOUND: $1"; sleep .8; }

fresh; do_ home 24; sleep 1
for p in tables push emptied own limits edits files album menu; do part $p; done
shot k21; swipe 'Text 11'; hasnt "$(texts 60)" 'Reply to' "a swipe does not answer a kept message"
swipe 'Text 12'; has "$(texts 60)" 'Reply to' "but it does an ordinary one"; shot k22; alive "swipe"

start; do_ home 24; sleep 1; part cold; shot k23
W=.1 do_ set keep_deleted 0; W=.1 do_ set keep_edits 0; part settings 7; sleep .8; T=$(texts 40); shot k24
has "$T" ',Deleted messages,' "switched off, but something is kept: the chat still has its row"; hasnt "$T" ',Edit history,' "and none for texts that it does not have"
tap 'Deleted messages"' 1.5; has "$(texts 40)" 'Text 4' "the list of the chat"; shot k25
tap 'More options"' .8; tap 'Clear All"' .8; has "$(texts 20)" 'They cannot be brought back.' "\"Clear\" asks first"
tap 'Delete"' 1.2; has "$(texts 20)" 'No deleted messages' "and empties the list"; part cleared 7
part settings 23; sleep .8; has "$(texts 40)" ',Edit history,' "a chat with earlier texts has that row"
tap 'Edit history"' 1.5; has "$(texts 40)" 'Version 25' "with the texts of all its messages"; shot k26; alive "texts"
part guarded; part many; echo "KEPT2 DONE"
