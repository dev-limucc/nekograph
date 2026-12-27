# LIMIT 200
# Messages: our entries for a promoted chat, what needs no chat, cut texts and their button, a picture as background, stickers as files. Made up on the phone, nothing is sent.
# Other parts of MessageTest can be named: bash tools/message2_test.sh texts menu
. "$(dirname "$0")/home_lib.sh"
do_() { W=${W:-.5} bash tools/t.sh "$@" >/dev/null; }
said() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r' | grep -oE 'NekoTest: .*' | cut -c11-; }
# it runs by itself, says ok or FAIL for every claim and at the end that it is through
part() {
  local i; echo "-- $1"; W=.2 do_ message2 $1
  for i in $(seq 120); do said | grep -q "^$1 is through" && break; sleep .3; done
  said | sed "1,/^begin $1\$/d" | grep -E '^(ok: |FAIL)'; said | grep -q "^$1 is through" || echo "FAIL $1 is not through"; alive "$1"
}

fresh; do_ home 24; sleep 1
for p in ${*:-promoted logic texts menu stickers}; do part $p; done
echo "MESSAGE2 DONE"
