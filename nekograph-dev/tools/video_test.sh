# Video links: the plain link is sent when no video comes, Cancel sends nothing, a tap asks where to open. Not logged in, so no real video. Pictures: shots/vl1..vl4.
. "$(dirname "$0")/home_lib.sh"
field() { ui | grep 'EditText' | grep -oE ' text="[^"]*"' | tail -1 | cut -c1-80; }
write() { tap 'Message"' .6; $ADB shell input text "$1" </dev/null; sleep .8; }
send() { U=$(ui); set -- $(at 'Send"'); $ADB shell input tap 1003 $2 </dev/null; sleep ${1:+.7}; }
wait_sent() { local i; for i in 1 2 3 4 5 6 7 8 9 10; do ui | grep -v EditText | grep -q "$1" && { echo "sent as a link: yes"; return; }; sleep 1.5; done; echo "sent as a link: NO"; }
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24; bash tools/t.sh chat 880000001 30; sleep 1.5; alive chat
write 'https://example.org/page'; send; echo "other link: field $(field)"; wait_sent 'example.org/page'
write 'https://youtu.be/dQw4w9WgXcQ'; send; shot vl1; echo "asking the bot: $(texts 4)"; alive asking
wait_sent 'youtu.be'; echo "field: $(field)"; shot vl2; alive "sent as a link"
U=$(ui); set -- $(at '[^"]*youtu.be'); [ $# = 2 ] && $ADB shell input tap 800 $2 </dev/null; sleep 1.2; shot vl3; alive "tap on a video link"; echo "choices: $(texts 5)"
tap 'Watch in Telegram' 1; echo "after watch: $(texts 4)"; sleep 5; shot vl4; alive "no video"; echo "end: $(texts 4)"
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "VIDEO DONE"
