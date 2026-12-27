# LIMIT 300
# A big account: 2000 chats, a chat with 3000 messages. How smoothly do the lists run, and does anything hang? Pictures: shots/bg1..bg5.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
# the frames since the last time: the middle, the slow ones, and how often the main thread was the reason
frames() { $ADB shell dumpsys gfxinfo $P </dev/null | tr -d '\r' | awk -v n="$1" '/^Total frames/ {t = $NF} /^Janky frames:/ {j = $3 " " $4} /^50th/ {a = $NF} /^90th/ {b = $NF} /^99th/ {c = $NF} /^Number Slow UI/ {u = $NF} END {
  printf "%s %s: %d frames, late %s, half below %s, 90 of 100 below %s, 99 below %s, main thread slow %s times\n", (t > 40 && c + 0 < 200 ? "ok:" : "FAIL"), n, t, j, a, b, c, u}'; $ADB shell dumpsys gfxinfo $P reset </dev/null >/dev/null; }
fling() { local i; $ADB shell dumpsys gfxinfo $P reset </dev/null >/dev/null; for i in $(seq ${1:-8}); do $ADB shell input swipe 540 1700 540 600 70 </dev/null; sleep .45; done; for i in 1 2 3; do $ADB shell input swipe 540 700 540 1800 70 </dev/null; sleep .45; done; }
# how long the main thread does not answer while a step runs
step() { local a b; $ADB logcat -c </dev/null; W=1 bash tools/t.sh "${@:2}" >/dev/null; for i in $(seq 40); do $ADB logcat -d </dev/null | grep -q "NekoTest" && break; sleep .5; done
  a=$($ADB logcat -d </dev/null | grep -aoE 'Skipped [0-9]+ frames' | awk '{s += $2} END {print s + 0}'); echo "$1: $a frames skipped"; alive "$1"; }
fresh; offline
step "2000 chats are there" home tabs 2000; sleep 4; shot bg1; fling; frames "the chat list"
tap 'Unread' 1.5; fling; frames "the tab of unread chats"; shot bg2; tap 'All Chats' 1
step "the archive" archive; sleep 2
step "a chat with 3000 messages" chat -990003 3000; sleep 3; shot bg3; fling; frames "the chat"; back
step "the category of 2000 chats" page general; sleep 1; back
bash tools/t.sh page timeline >/dev/null; sleep 2; fling 5; frames "the timeline"; shot bg4; back
bash tools/t.sh page stats >/dev/null; sleep 2; shot bg5; alive "pages"; back
$ADB shell dumpsys meminfo $P </dev/null | tr -d '\r' | grep -E '^ *(TOTAL PSS|Java Heap|Native Heap|Graphics):' | sed 's/  */ /g' | cut -c1-90
$ADB logcat -d -b events </dev/null | grep -a "am_anr" | cut -c1-200
echo "BIG DONE"
