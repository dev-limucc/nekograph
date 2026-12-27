# All messages of a restricted chat forwarded at once to two chats. Part 1: missing files are loaded first, nothing leaves before. Part 2 (protected4): as an album, the note of the quote, a group that takes no media.
# The phone is offline, nothing is sent. Pictures: shots/pt1..pt6.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
trap 'net enable' EXIT
A=880000002 B=880000005
mark() { local p; for t in "$@"; do p=$(at "$t"); [ -n "$p" ] && $ADB shell input tap 600 ${p#* } </dev/null || echo "FAIL not on the screen: $t"; sleep .25; done; }
all() { $ADB shell 'for i in 1 2; do input swipe 540 1900 540 700 150; done' </dev/null; sleep .8; hold 'Protected text 9'; U=$(ui); mark 'Protected text 8' 'Contact&' 'Location&' ', ZIP' ', PDF'; $ADB shell input swipe 540 800 540 1900 300 </dev/null; sleep .8; U=$(ui); mark 'Photo&#10;Photo 3' 'Photo&#10;Photo 2' 'Protected text 1&'
  n=$(ui | grep -oE 'text="[0-9]+"' | head -1 | tr -dc 0-9); [ "$n" = 9 ] && echo "ok: selected 9" || echo "FAIL selected $n"; tap 'Forward' 1.5; }
to() { local y; for y in "${@:2}"; do $ADB shell input tap 500 $y </dev/null; sleep .5; done; shot $1; U=$(ui); set -- $(at 'Share in|Send"'); [ -n "${1:-}" ] && $ADB shell input tap 1003 $2 </dev/null || echo "NOT FOUND: Send"; sleep 1.5; }
same() { local a b; a=$(waiting $A); b=$(waiting $B); [ "$(count "$a")" = "$1" ] && [ "$a" = "$b" ] && echo "ok: $2, $1 in both" || echo "FAIL $2: $a <> $b"; case "$a" in *' server'*|*'NO FILE'*|*' forward'*) echo "FAIL $2 has$a";; esac; echo "$2:$a"; }
media; bash tools/t.sh home 24; sleep 1; show 1; alive opened; net disable
if [ ${PART:-1} = 1 ]; then
  all; to pt1 1727 2098; shot pt2; same 0 "before the files"; alive "many"
  bash tools/t.sh arrive; sleep 2.5; same 9 "with the files"; alive "arrived"
else
  bash tools/t.sh arrive
  all; tap 'Quote' .3; for i in 1 2 3 4; do T=$(texts 40); case "$T" in *'does not allow'*) break;; esac; [ $i = 3 ] && tap 'Quote' .3; done; has "$T" "does not allow" "the quote says why not"; tap 'More options' .8; tap 'Send as album' .6; shot pt3; to pt4 1727 2098; sleep 1.5; same 9 "album"; [ "$(waiting $A | grep -o ' album' | wc -l)" = 4 ] && echo "ok: two photos and two files in an album" || echo "FAIL no album"; alive "album"
  bash tools/t.sh forbid $C 1; msg 'Photo&#10;Photo 2' .8; back; hold 'Photo&#10;Photo 2'; tap 'Forward' 1.5; to pt5 2098; shot pt6; t=$(texts 8); has "$(echo $t | tr 'A-Z' 'a-z')" allow "the group refuses"; echo "says: $t"; [ -z "$(waiting $C)" ] && echo "ok: nothing waits there" || echo "FAIL waits there: $(waiting $C)"; alive "refused"
fi
echo "PROTECTED2 DONE"
