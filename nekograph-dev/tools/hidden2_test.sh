# Three made-up chats are hidden: what the server is asked then, what is saved, and what each list, page and sheet shows of them. The steps are in HiddenTest.
# Without a login, nothing is sent. Pictures: shots/hid1 (the section is closed), hid2 (it is open, one of the three chats is archived).
. "$(dirname "$0")/home_lib.sh"
log() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r'; }
# does a step and waits for its end; a page that never gets right takes ten seconds
step() {
  local i; W=.2 bash tools/t.sh hiding $1 >/dev/null
  for i in $(seq 300); do alive "$1"; log | grep -q "$1 is through" && break; sleep .3; done
  log | grep -oE '(ok:|FAIL).*'; [ $i -lt 300 ] || echo "FAIL $1 does not end"
}
# the chats on the screen, in the order of their names
chats() { bash tools/t.sh names | tail -1 | grep -oE '\[[^]]*\]' | sort | tr -d '\n'; }
others() { local c h; c=$(chats); has "$c" "[Person 1]" "$1 shows the others"; for h in "Person 2" "Test channel 8" "Test group 7"; do hasnt "$c" "[$h]" "$1 does not show $h"; done; }
# the answers of a long step have to fit into the log beside the notes of the app
fresh; $ADB logcat -G 8M </dev/null; $ADB shell pm grant $P android.permission.WRITE_CONTACTS </dev/null; bash tools/t.sh home 24 >/dev/null; sleep 1.5
for s in begin lists pins link group search outside stories signs pages sheets own; do step $s; done
shot hid1; others "The list"
hold 'New Message'; $ADB shell input text 5678 </dev/null; sleep 1.5; shot hid2; c=$(chats)
[ "$c" = "[Person 2][Test channel 8][Test group 7]" ] && echo "ok: The code opens one list of all hidden chats" || echo "FAIL The code opens one list of all hidden chats: $c"
back; others "The list after Back"; alive "hidden section"; echo "HIDDEN2 DONE"
