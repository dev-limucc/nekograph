# No usage report leaves the app: every kind is pushed through the app's own network function and must come back refused, a normal request must be answered.
. "$(dirname "$0")/home_lib.sh"
start; $ADB logcat -c </dev/null; bash tools/t.sh reports
for i in 1 2 3 4 5 6 7 8; do L=$($ADB logcat -d -s NekoTest </dev/null | grep -a 'report' | sed 's/.*NekoTest: //'); echo "$L" | grep -q 'report control' && break; sleep 1; done
echo "$L"; n=$(echo "$L" | grep -c ' BLOCKED'); s=$(echo "$L" | grep -c ' SENT'); alive reports
[ "$n" = 7 ] && [ "$s" = 0 ] && echo "REPORTS PASS: $n refused, 0 sent" || echo "REPORTS FAIL: $n refused, $s sent"
