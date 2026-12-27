# Save a story of somebody else that may not be saved, once with its picture here, once it is loaded first; then the online status. Pictures: shots/st1..st5.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
media; bash tools/t.sh home 24; sleep 1
saved() { $ADB shell "ls /sdcard/Pictures/*/ /sdcard/DCIM/*/ 2>/dev/null | grep -c '\.jpg'" </dev/null | tr -d '\r'; }
for here in 1 0; do
  bash tools/t.sh story 880000001 $here; sleep 2; shot st1$here; alive "story $here"; U=$(ui); h=$(at 'Tap to keep watching'); [ -n "$h" ] && { $ADB shell input tap $h </dev/null; sleep 1; }; A=$(saved)
  tap 'More options' 1; shot st2$here; echo "menu: $(texts 10)"; $ADB shell input tap 850 563 </dev/null; sleep 1.5; shot st3$here
  [ $here = 0 ] && { bash tools/t.sh arrive; sleep 2; shot st4; }
  echo "gallery: $A -> $(saved)"; alive "saved $here"; back; back
done
start; bash tools/t.sh home 24; echo "plain:"; bash tools/t.sh status 1
$ADB shell dumpsys deviceidle whitelist +$P </dev/null >/dev/null; bash tools/t.sh set always_online 1; echo "always:"; bash tools/t.sh status 1; bash tools/t.sh set ghost 1; echo "always and ghost:"; bash tools/t.sh status 1; bash tools/t.sh set ghost 0; echo "always again:"; bash tools/t.sh status 1
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/save_stories" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; shot st5; echo "settings: $(texts 24)"; alive settings; echo "STORY DONE"
