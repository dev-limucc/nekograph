# The send button of the forward sheet: its menu, the date picker, the confirm step and back. Nothing is sent. Pictures: shots/i1..i6.
. "$(dirname "$0")/home_lib.sh"
press() { $ADB shell input swipe $1 $2 $1 $2 ${3:-60} </dev/null; sleep ${4:-1}; }
has() { ui | grep -qE "(text|content-desc)=\"$1" && echo "yes: $1" || echo "NO: $1"; }
# back until the chat is in front again
leave() { for i in 1 2 3 4; do ui | grep -q 'content-desc="Quote"\|Schedule Message\|Send on\|Send today\|Remind' || return; back; done; }
fresh; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive opened
msg '[^"]*Short 30' 1; tap 'Forward' 1.5; press 500 1727
press 980 2256 900 1.2; shot i1; alive "menu of the send button"; has 'Schedule Message'; has 'Send Without Sound'
tap 'Schedule Message' 1.2; shot i2; alive "date picker"; leave
bash tools/t.sh set forward_confirm 1
msg '[^"]*Short 30' 1; tap 'Forward' 1.5; press 500 1727; press 500 1540; shot i3; alive "tick"
press 980 2256 60 1.2; shot i4; alive "only the chosen chats"
back; shot i5; alive "back to all chats"; has 'Quote'
bash tools/t.sh set forward_confirm 0; bash tools/t.sh set forward_start_tab 6; leave
msg '[^"]*Short 30' 1; tap 'Forward' 1.5; shot i6; alive "start tab Group"
bash tools/t.sh set forward_start_tab 0; echo "SCHEDULE DONE"
