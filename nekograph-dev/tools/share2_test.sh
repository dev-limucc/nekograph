# Forwarding and choosing many, second part: what was lost, refused or sent too early on the way. Which chats "Select all" takes with a poll, chats further down than what is loaded, a planned message that comes again, the official list of chats behind the viewer and the player, what "Repeat", the special forward and a shared contact send, what goes along with things of another app. Nothing is sent without a login.
. "$(dirname "$0")/home_lib.sh"
# one proof inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 90); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"; }
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; bash tools/t.sh chat 880000001 12 >/dev/null; sleep 1.8

echo "- which chats are taken"; proof every
echo "- chats that are not loaded yet"; proof more
echo "- planned, every week"; proof weekly
echo "- the viewer and the music player"; proof held
echo "- what is sent"; proof ways
echo "- what another app gives"; proof given
echo "SHARE2 DONE"
