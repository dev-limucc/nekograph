# The main screens in dark mode, part 1: list, chats, menus, forward sheet, dialog. Pictures: shots/da1..da9.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
$ADB shell cmd uimode night yes </dev/null >/dev/null
fresh; bash tools/t.sh home 24; sleep 2; shot da1; alive list
tap 'More options' 1.2; shot da2; back
bash tools/t.sh chat 880000001 30; sleep 2; shot da3; alive chat
msg '[^"]*Short 30' 1.2; shot da4; alive "message menu"
tap 'Forward' 1.8; shot da5; alive "forward sheet"; back; ui | grep -q 'content-desc="Quote"' && back
tap 'More options' 1.2; shot da6; tap 'Instant delete' 1.2; shot da7; alive dialog; back
hold '[^"]*Message 29'; shot da8; alive selection; back; back
bash tools/t.sh chat -990003 30; sleep 2; shot da9; alive group; echo "DARKTOUR DONE"
