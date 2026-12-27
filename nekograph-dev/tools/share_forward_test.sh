# Forwarding: what is sent again as new, the forward sheet with its folders and categories, every menu that leads to it, the page where a chat is chosen, a file by its web address, an invitation over the media viewer. Nothing is sent without a login. Picture: shots/sf1.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
# one proof inside the app with its claims, ok or FAIL
proof() { local l i; bash tools/t.sh proof $1 ${2:-0} >/dev/null; for i in $(seq 90); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 ${2:-0}/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"; }
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; bash tools/t.sh chat 880000001 12 >/dev/null; sleep 1.8

echo "- sent again as new"; proof once; proof changed; proof polls
echo "- the sheet"; proof sheet
echo "- the ways to it"; proof menus
echo "- a file by its web address"; proof webfile
echo "- choosing a chat"; proof chooser
echo "- the media viewer"; proof viewer; shot sf1; back
$ADB shell am start -a android.intent.action.VIEW -d 'tg://join?invite=MadeUpCode' -p $P </dev/null >/dev/null 2>&1; sleep 2.5; U=$(ui); T="an invitation that comes in while the viewer is open is asked about in front of it"
echo "$U" | grep -q 'Package name: com.android.shell' && echo "ok: $T" || echo "FAIL $T"; tap 'Block"'; alive "viewer"
echo "SHARE DONE"
