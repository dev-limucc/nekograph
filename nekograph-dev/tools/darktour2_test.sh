# The main screens in dark mode, part 2: code, settings, download manager, own pages. Pictures: shots/db1..db9.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
$ADB shell cmd uimode night yes </dev/null >/dev/null
page() { bash tools/t.sh page $1; sleep 1.8; shot $2; alive "$1"; }
fresh; bash tools/t.sh home 24; bash tools/t.sh files x 6; sleep 1.5
page neko db1; for i in 1 2 3; do $ADB shell input swipe 540 1900 540 500 200 </dev/null; sleep .5; done; shot db1b; page storage db1c; page chat db2; for i in 1 2 3 4 5 6 7 8 9; do $ADB shell input swipe 540 2000 540 300 120 </dev/null; sleep .3; done; sleep .6; shot db2b; page qpage db3
$ADB shell input swipe 420 1700 421 1700 800 </dev/null; sleep 1.2; shot db4; alive "queue selection"; back
page queues db5; page passcode db6; page drafts db7; page accounts db8
bash tools/t.sh glass; sleep 1.5; shot db9; alive controls; echo "DARKTOUR2 DONE"
