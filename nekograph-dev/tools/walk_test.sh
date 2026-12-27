# Opens every entry of the settings as a tap does, then the pages with a row that opens a feature, in dark. Pictures: shots/w1..w6.
. "$(dirname "$0")/home_lib.sh"
trap 'echo "last: $($ADB logcat -d -s NekoTest:I </dev/null | tail -1 | cut -c32-90)"; $ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24; bash tools/t.sh page neko; bash tools/t.sh walk
for i in $(seq 45); do W=$($ADB logcat -d -s NekoTest:I </dev/null | grep -a 'walked' | cut -c32-); [ -n "$W" ] && break; alive "the walk"; sleep 1; done
echo "${W:-NOT FOUND: the end of the walk}"; n=0
for p in contact_changes special_contacts contacts storage timeline favorite_messages; do n=$((n + 1)); bash tools/t.sh page $p >/dev/null; sleep .7; shot w$n; alive $p; done; echo "WALK DONE"
