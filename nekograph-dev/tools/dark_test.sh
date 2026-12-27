# Dark mode: the colours of the list are the same before and after the app was closed. Pictures: shots/dk1, dk2.
. "$(dirname "$0")/home_lib.sh"
shade() { $ADB exec-out screencap -p </dev/null > shots/$1.png; ffmpeg -v error -i shots/$1.png -vf "crop=40:40:520:1500,scale=1:1,format=rgb24" -f rawvideo - | od -An -tu1 | tr -d '\r\n'; }
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24; sleep 2; a=$(shade dk1); alive "dark"
$ADB shell am force-stop $P </dev/null; start; bash tools/t.sh home 24; sleep 2; b=$(shade dk2); alive "dark again"
echo "before:$a after:$b"; [ -n "$a" ] && [ "$a" = "$b" ] && echo "same colours: yes" || echo "same colours: NO"
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "DARK DONE"
