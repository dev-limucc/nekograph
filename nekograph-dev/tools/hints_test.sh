# LIMIT 200
# What is explained once: at its place, never two at a time, not without a login and not right after one. About 80 seconds. Pictures: shots/hi1..hi4.
. "$(dirname "$0")/home_lib.sh"
# the made-up account of these steps must never meet the network
trap '$ADB shell cmd uimode night no </dev/null >/dev/null; $ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
look() { W=3 bash tools/t.sh hints x $1 | grep -oE 'FAIL.*'; shot $2; alive "hint $1"; }
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; bash tools/t.sh chat -990007 30 >/dev/null; sleep 1.5; offline; alive "ready"
bash tools/t.sh hints >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null); echo "$l" | grep -qE 'hints finished|FAIL hints: the network' && break; sleep 1; done
echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q 'hints finished' || echo "FAIL the hints do not come to their end"; alive "hints"
look 1 hi1; look 2 hi2; look 3 hi3; $ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 1; look 1 hi4
echo "HINTS DONE"
