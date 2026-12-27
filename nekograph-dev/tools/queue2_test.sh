# The page of a queue works on the real messages in their chats, what may come into a queue and what the note says, how a run ends,
# moving, the chosen queue after a restart. Nothing leaves the phone. Picture: shots/queue2_1.
. "$(dirname "$0")/home_lib.sh"
# one part of the proof inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 ${2:-0} does not come to its end"; alive "$1 ${2:-0}"; }
# without the network: the server would refuse the requests before they are looked at
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
fresh; offline; bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- the page of a queue"; proof queue2
echo "- what a queue takes and how it runs"; proof queue2 1
echo "- after a restart"; start; proof queue2 2; shot queue2_1
echo "QUEUE2 DONE"
