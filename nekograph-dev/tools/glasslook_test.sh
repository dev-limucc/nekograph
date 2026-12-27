# LIMIT 300
# The toggle "Material glass": a new app begins with Telegraph's theme, and the same themes with glass and without: shots/gl-<on|off>-<number of Telegraph>.png is the list,
# gl-<on|off>-<chat|settings|question>.png are pages in the theme "Telegraph". Made-up chats; nothing leaves the phone. usage: glasslook_test.sh [number]...
. "$(dirname "$0")/home_lib.sh"
$ADB shell cmd uimode night no </dev/null >/dev/null
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; alive "the list of a new app"; shot gl-first
for glass in on off; do
  bash tools/t.sh set material_glass $([ $glass = on ] && echo 1 || echo 0) >/dev/null; start; bash tools/t.sh home 24 >/dev/null; sleep 1.5
  for n in ${@:-0 8 10 18 25 26 6 4}; do $ADB logcat -c -b main </dev/null; proof themes $((100 + n)) | grep -E 'FAIL|CRASHED|NOT RUNNING'; sleep .4; shot gl-$glass-$n >/dev/null; done
  proof themes 100 | grep -E 'FAIL|CRASHED|NOT RUNNING'
  bash tools/t.sh chat 880000001 12 >/dev/null; sleep 1.5; shot gl-$glass-chat >/dev/null; alive "a chat, glass $glass"
  start; bash tools/t.sh page general >/dev/null; sleep 1.5; shot gl-$glass-settings >/dev/null; alive "the settings, glass $glass"
done
echo "GLASSLOOK DONE"
