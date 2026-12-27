# Online times, the change log, several locks at once and the small additions, with made-up people. Pictures: shots/pn1..pn5.
. "$(dirname "$0")/home_lib.sh"
t() { bash tools/t.sh "$@" | sed 's/^.*NekoTest: //'; }
# the made-up account of the last step must never meet the network
trap '$ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
fresh; W=2 t people2 times; alive "online times"
$ADB shell am force-stop $P </dev/null; $ADB shell am start -W -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null; sleep 1; W=2 t people2 after; alive "restart"
W=2 t home 24; W=3 t people2 log; t events x 0; alive "changes"; W=4 t people2 pages; alive "locked and hidden people"
W=2 t small logic; W=2 t small bar; alive "logic and bar"
offline; W=2 t people2 profile; tap 'More options"'; shot pn1; tap 'Special items' .8; shot pn2; tap 'Online history'; shot pn3; x=$(texts 16)
has "$x" "online now" "the page of the times: online now"; has "$x" "last seen" "a point"; has "$x" "(10 min)" "a whole time"; has "$x" "~" "an end nobody saw"; alive "times page"; back; sleep 1.5
side() { tap 'More options"' 1.2; tap 'Special items' 1; x=$(texts 30); }
side; tap 'Add to favorites' 1.2; side; has "$x" 'Delete from favorites' "the row says what it does now, and the inner page is whole after a page was opened from it"; back; sleep .5; back; back
start; W=2 t home 24; t locks ask; shot pn4; t locks yes; shot pn5; pin 9999 .5; t locks wrong; pin 1234 1; t locks right; alive "locks"
W=3 t small tab; alive "main tab"; W=2 t chat 880000001 30; t small id; alive "copy ID"
offline; W=6 t small number; alive "own number"
echo "PEOPLE2 DONE"
