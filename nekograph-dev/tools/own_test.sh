# The settings of one chat: blocked writing, own wallpaper, downloads. Pictures: shots/z1..z9.
. "$(dirname "$0")/home_lib.sh"
open() { tap 'More options' 1; tap 'Chat settings' 1.2; }
fresh; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive chat
open; shot z1; alive page; echo "page: $(texts 10)"
tap 'Block writing' .8; back; shot z2; alive blocked; echo "bar: $(texts 6)"
tap 'Writing is blocked' 1; shot z3; tap 'OK' 1; shot z4; echo "again: $(texts 6)"
open; tap 'Always download' 1; shot z5; tap 'Photos' .3; tap 'Videos' .3; tap 'OK' 1; echo "downloads: $(texts 10)"
tap 'Chat wallpaper' 1; tap 'Choose a wallpaper' 2; shot z6; alive gallery; echo "gallery: $(texts 12)"
tap 'Set a color' 1.5; $ADB shell input tap 540 700 </dev/null; sleep 2; shot z7; echo "colour: $(texts 10)"
$ADB shell input tap 540 2238 </dev/null; sleep 2.5; shot z8; alive applied; echo "set: $(texts 10)"
start; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; shot z9; alive "after a restart"; echo "OWN DONE"
