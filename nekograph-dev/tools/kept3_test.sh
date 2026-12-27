# What a kept message leaves behind in its chat: asked for again, pinned, a keyboard, an answer, an edit, a selection, the unread number, its menu, deleting it, translation, room for its files, the storage page, a logout. Made up on the phone, nothing is sent. Pictures: shots/k31, k32.
. "$(dirname "$0")/home_lib.sh"
do_() { W=${W:-.5} bash tools/t.sh "$@" >/dev/null; }
said() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r' | grep -oE 'NekoTest: .*' | cut -c11-; }
# a part of Kept2Test: it runs by itself, says ok or FAIL for every claim and at the end that it is through
part() {
  local i; echo "-- $1"; W=.2 do_ kept2 $1 ${2:-0}
  for i in $(seq 70); do said | grep -q "^$1 is through" && break; sleep .3; done
  said | grep -v "is through"; said | grep -q "^$1 is through" || echo "FAIL $1 is not through"; alive "$1"
}

fresh; do_ home 24; sleep 1
for p in again detached begun counted readtime translated member; do part $p; done
shot k31; part nothing; shot k32
# the last one leaves no chats
for p in room cleaned logout; do part $p; done
echo "KEPT3 DONE"
