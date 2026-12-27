# A made-up chat: bars at both sides, buttons beside messages, long text, message menu, details, copy piece. Pictures: shots/c1..c9.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home; sleep 2; alive home
bash tools/t.sh chat -990003 30; sleep 2.5; shot c1; alive "group opened"; echo "chat: $(ui | grep -oE '(text|content-desc)="[^"]*(Message|Short|Whole)[^"]*"' | tail -4 | cut -c1-90 | tr '\n' ',')"
msg '[^"]*Short 30' 1; shot c2; echo "menu: $(texts)"; alive menu
tap 'Message details' 1.5; shot c3; echo "details: $(texts 12)"; alive details; back
msg '[^"]*Short 30' 1; tap 'Copy piece' 1.2; shot c4; alive piece; back
tap 'Recent chats' 1.2; shot c5; alive "bar right"
tap 'Recent chats' 1.2; tap 'Group members' 1.2; shot c6; alive "bar left"; back
bash tools/t.sh chat 880000001 30; sleep 2; shot c7; alive "person opened"
$ADB shell input swipe 500 900 500 1700 250 </dev/null; sleep 1; shot c8; alive scrolled
tap 'More options' 1; shot c9; echo "chat menu: $(texts 14)"; alive "chat menu"; echo "CHAT DONE"
