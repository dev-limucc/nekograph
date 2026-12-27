# The file manager of one chat from the tab in its profile, the tabs, filter and search of the one for all chats, the questions about the storage,
# the switches of the player, "Select between" in every list of files. Nothing leaves the phone. Pictures: shots/files2_1, files2_2.
. "$(dirname "$0")/home_lib.sh"
# one part of the proof inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 ${2:-0} does not come to its end"; alive "$1 ${2:-0}"; }
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- one chat"; bash tools/t.sh profile x 6 >/dev/null; sleep 1.5; proof files2
echo "- all chats"; bash tools/t.sh media x 6 >/dev/null; sleep 1.5; shot files2_1; proof files2 1
echo "- a secret chat and the search"; proof files2 2; shot files2_2
echo "- a file and a picture of a secret chat"; proof files2 5
echo "FILES2 DONE"
