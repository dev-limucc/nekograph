# Tabs above the archived chats, and the forward sheet's tabs. Pictures: shots/ar1..ar6.
. "$(dirname "$0")/home_lib.sh"
swipe() { $ADB shell input swipe $1 1400 $2 1400 120 </dev/null; sleep 1.2; }
fresh; bash tools/t.sh home x; sleep 2; shot ar1; alive "main list"
bash tools/t.sh archive; sleep 2; sleep 1.2; shot ar2; alive "archive"; bash tools/t.sh tabs
swipe 900 200; shot ar3; alive "next tab of the archive"; swipe 900 200; shot ar4; alive "third tab"
back; sleep 1.5; shot ar5; alive "main list again"; echo "ARCHIVE DONE"
