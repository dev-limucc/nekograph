# Ghost mode and answers: what marks a chat, a topic or a person as read and up to where, what the app sends by itself; Always online without a network: one request waits, not one more every 50 seconds.
. "$(dirname "$0")/home_lib.sh"; export W=.2
# one test of GhostTest with its claims, ok or FAIL
leaks() { local l i; bash tools/t.sh leaks $1 >/dev/null; for i in $(seq 50); do l=$($ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r'); echo "$l" | grep -q "$1 is through" && break; sleep .4; done
  echo "$l" | grep -oE '(ok:|FAIL).*'; echo "$l" | grep -q "$1 is through" || echo "FAIL $1 does not come to its end"; alive "$1"; }

fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- answers"; leaks read; leaks itself
echo "- always online"; leaks queue
echo "GHOST2 DONE"
