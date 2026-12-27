# The same files to two chats at once. What the user types meanwhile leaves at once; the first photo is taken back while it is uploaded and still reaches the other chat.
# Then an album: one of it is taken back while it is uploaded, one while it waits. The phone is offline all the time, nothing is sent.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
A=880000002; B=880000005; D=880000001
trap 'net enable' EXIT
kinds; bash tools/t.sh home 24; sleep 1; filled 0; back; net disable; sleep 1
is() { [ "$2" = "$3" ] && echo "ok: $1 ($2)" || echo "FAIL $1: $2, expected $3"; }
number() { echo "$sent" | tr ' ' '\n' | grep -cx "$1"; }
echo "-- two chats"; filled 0; bash tools/t.sh copies $A 0; W=5 bash tools/t.sh copies $B 0; alive "two chats"
is "waiting in the first" "$(count "$(waiting $A)")" 16; is "waiting in the second" "$(count "$(waiting $B)")" 16
bash tools/t.sh typed $A; is "what is typed leaves at once" "$(requests)" "Message "
bash tools/t.sh cancel $A 0; alive "taken back"; is "the text behind it leaves" "$(requests)" "Message "; server; alive "uploaded"
sent=$(requests); is "files" "$(number Media)" 15; is "texts" "$(number Message)" 15
is "left in the first" "$(count "$(waiting $A)")" 16; is "left in the second" "$(count "$(waiting $B)")" 16; back
echo "-- album"; filled 0; W=5 bash tools/t.sh copies $D 1; alive album; is "waiting" "$(count "$(waiting $D)")" 9
bash tools/t.sh cancel $D 0; bash tools/t.sh cancel $D 6; bash tools/t.sh queue; alive "two taken back"; server; alive "album uploaded"
is "order" "$(requests)" "MultiMedia Media Media Media Media MultiMedia Message "; is "left" "$(count "$(waiting $D)")" 7
echo "COPIES2 DONE"
