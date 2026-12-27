# Messages of blocked people in a group. Pictures: shots/bl1..bl4.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1; bash tools/t.sh chat -990003 30; sleep 1.5; shot bl1
bash tools/t.sh block 880000002 1; sleep .8; shot bl2; alive "switch off"
bash tools/t.sh set ignore_blocked 1; bash tools/t.sh block 880000003 1; sleep 1; shot bl3; echo "hidden: $(texts 10)"; alive "hidden"
for i in 1 2 3; do $ADB shell input swipe 540 700 540 1900 200 </dev/null; sleep .5; done; alive "scrolling"
bash tools/t.sh block 880000003 0; sleep 1; shot bl4; alive "one is back"; back; echo "BLOCKED DONE"
