# LIMIT 200
# The menus of the app one after another, for a clip: list, folder, chat, empty space, message, icon beside a message; first dark, then light. Films: shots/clip-dark.mp4, shots/clip-light.mp4; where each part begins: shots/clip-<dark|light>.txt
. "$(dirname "$0")/home_lib.sh"
film() { $ADB shell "screenrecord --bit-rate 20000000 --time-limit $2 /sdcard/$1.mp4" </dev/null & t0=$(date +%s%N); sleep 1; }
part() { echo "$(( ($(date +%s%N) - t0) / 1000000 )) $1" >> shots/$N.txt; }
touch() { $ADB shell input tap $1 $2 </dev/null; }
long() { $ADB shell input swipe $1 $2 $1 $2 ${3:-700} </dev/null; }
for M in dark light; do
  N=clip-$M; : > shots/$N.txt
  $ADB shell cmd uimode night $([ $M = dark ] && echo yes || echo no) </dev/null >/dev/null
  fresh; for k in side_favorite_kinds side_share_kinds side_save_kinds; do bash tools/t.sh set $k 31 >/dev/null; done; bash tools/t.sh home tabs 24 >/dev/null; sleep 1.5
  U=$(ui); m=$(at 'More options'); f=$(at 'Folder 2'); echo "dots $m folder $f"
  film ${N}1 14; part list; touch $m; sleep 1.6; back; sleep .7; part folder; [ -n "$f" ] && { long $f; sleep 1.6; back; sleep .7; }; part chat; long 540 900 800; sleep 1.8; back; wait; $ADB pull /sdcard/${N}1.mp4 shots/${N}1.mp4 >/dev/null 2>&1; alive "$M list"
  bash tools/t.sh chat -990003 30 >/dev/null; sleep 2; echo "=== second" >> shots/$N.txt
  film ${N}2 17; part dots; touch 1003 208; sleep 1.7; back; sleep .7; part empty; touch 850 2112; sleep 1.7; back; sleep .7; part message; touch 260 2125; sleep 1.9; back; sleep .7; part icon; touch 643 2112; sleep 1.7; back; wait; $ADB pull /sdcard/${N}2.mp4 shots/${N}2.mp4 >/dev/null 2>&1; alive "$M chat"; back
done
$ADB shell cmd uimode night no </dev/null >/dev/null
echo "CLIP DONE"
