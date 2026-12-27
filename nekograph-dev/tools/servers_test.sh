# Servers of Telegram, IPv6 and links that get a preview. Pictures: shots/sv1..sv3.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1
bash tools/t.sh page servers 0; sleep 4; shot sv1; echo "servers: $(texts 14)"; alive "servers"; back
bash tools/t.sh set prefer_ipv6 1; sleep 2; alive "ipv6 on"; bash tools/t.sh set prefer_ipv6 0; sleep 1; alive "ipv6 off"
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/general" -p $P </dev/null >/dev/null; sleep 2; shot sv2; echo "general: $(texts 16)"; alive "general"
bash tools/t.sh home 24; bash tools/t.sh set send_link_previews 1; bash tools/t.sh chat 880000001 30; sleep 1.5
tap 'Message"' .8; $ADB shell input text https://x.com/a/status/1 </dev/null; sleep 1; U=$(ui); set -- $(at 'Send"'); $ADB shell input tap 1003 $2 </dev/null; sleep 1.5; shot sv3; echo "sent as: $(texts 14)"; alive "link preview"; echo "SERVERS DONE"
