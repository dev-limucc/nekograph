# QR code and text of a picture in the media viewer. Pictures: shots/vm1..vm5.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1
$ADB shell mkdir -p /sdcard/Android/data/$P/files </dev/null; $ADB push C:/dev/tg-next/test-media/qr.jpg /sdcard/Android/data/$P/files/qr.jpg </dev/null | tail -1
bash tools/t.sh profile x 1; sleep 2.5; $ADB shell input swipe 540 1900 540 700 300 </dev/null; sleep 1.2; shot vm1
menu() { tap 'More options\"' 1.2; }
$ADB shell input tap 540 ${CELL:-600} </dev/null; sleep 1.5; shot vm2; alive "viewer"
menu; shot vm3; echo "menu: $(texts 14)"; tap 'Scan QR code' 2; shot vm4; echo "qr: $(texts 8)"; alive "qr"; tap 'Copy' 1.2
menu; tap 'Extract text' 3; shot vm5; echo "text: $(texts 8)"; alive "text"; echo "VIEWER DONE"
