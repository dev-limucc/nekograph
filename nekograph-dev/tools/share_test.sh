# Invitations that another app opens (this computer counts as one, "Shell"), the Link Extractor, a held link and button, proxies from a file. Nothing leaves the phone. Pictures: shots/sh1..sh4.
# The second half, about forwarding, is share_forward_test.sh.
. "$(dirname "$0")/home_lib.sh"
# one proof inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 90); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"; }
is() { [ "$2" = "$3" ] && echo "ok: $1" || echo "FAIL $1: $3 instead of $2"; }
value() { bash tools/t.sh get $1 | tr -d '\r' | grep -oE "$1=[0-9]+" | tail -1 | cut -d= -f2; }
link() { $ADB shell am start -a android.intent.action.VIEW -d "$1" -p $P </dev/null >/dev/null 2>&1; sleep ${2:-1.8}; }
# is this text in the last picture of the screen?
look() { U=$(ui); }
seen() { echo "$U" | grep -q "$1" && echo "ok: $2" || echo "FAIL $2"; }
gone() { echo "$U" | grep -q "$1" && echo "FAIL $2" || echo "ok: $2"; }
front() { $ADB shell dumpsys activity activities </dev/null | tr -d '\r' | grep -i resumedactivity | grep -c "$P/"; }
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5

echo "- invitations"; proof invites
link 'tg://join?invite=MadeUpCode' 2.5; look; seen 'Package name: com.android.shell' "an invitation from another app is asked about, with the name of that app"; shot sh1
tap 'Always block"'; leave
link 'tg://join?invite=MadeUpCode' 2.5; is "from then on its invitations are blocked, and the app before stays in front" 0 "$(front)"; alive "blocked"
link 'tg://settings/neko/invite_guard' 2; look; seen 'Blocked applications' "the page has the list of blocked apps"; seen 'text="com.android.shell"' "with this one in it"; shot sh2
tap 'com.android.shell"'; shot sh4; echo "its menu: $(texts 8)"; tap 'Remove from list"'; tap 'Delete"'; look; gone 'text="com.android.shell"' "Remove from list takes it out"; gone 'Blocked applications' "and a list without apps leaves the page"
link 'tg://settings/neko' 2; for i in 1 2 3 4 5; do look; [ -n "$(at 'Join link blocker"')" ] && break; $ADB shell input swipe 540 1700 540 700 400 </dev/null; sleep 1; done; shot sh3
Y=$(at 'Join link blocker"' | cut -d' ' -f2)
$ADB shell input tap 1000 ${Y:-9} </dev/null; sleep .8; is "its row on the first page switches it off" 0 "$(value invite_guard)"
$ADB shell input tap 1000 ${Y:-9} </dev/null; sleep .8; is "and on" 1 "$(value invite_guard)"
tap 'Join link blocker"' 1.5; look; seen 'Block type' "a tap on its name opens the page"; alive "settings"

echo "- links"; bash tools/t.sh chat 880000005 12 >/dev/null; sleep 1.8; proof links
echo "- proxies"; proof proxies
alive "end"; echo "SHARE DONE"
