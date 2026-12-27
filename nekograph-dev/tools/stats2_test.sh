# Statistics and online times once more: a forum that was emptied, a recap that Telegram does not complete, a chat list that is not loaded to its end;
# news that come late, statuses that Telegram asks for by itself, notices, "Clear list", and times that nobody writes any more. Nothing is sent, only the test answers.
# Pictures: shots/su1 the recap with what is not complete and what the chat list does not know, su2 old times and the line under the title.
. "$(dirname "$0")/home_lib.sh"
# what the app says within $3 seconds; a part that knows its end says so
part() { R=$(W=$3 bash tools/t.sh $1 $2 | sed 's/^.*NekoTest: //'); echo "$R" | grep -E '^(ok|FAIL)' || echo "FAIL $2: no answer"; alive "$2"; }
whole() { part $1 $2 $3; echo "$R" | grep -q "^$2 finished" || echo "FAIL $2 does not come to its end"; }
quiet() { W=${W:-.6} bash tools/t.sh "$@" >/dev/null; }
fresh; quiet home 24; sleep .5
echo "-- statistics"; part stats logic 2; whole stats refused 8; quiet stats recap; sleep 1; shot su1; back
echo "-- online times"; part people2 times 2; whole people2 told 7; W=1.6 quiet people2 old; shot su2; whole people2 again 6
echo "-- notices and changes"; whole people2 notices 5; whole people2 clear 9; part people2 log 4
echo "STATS2 DONE"
