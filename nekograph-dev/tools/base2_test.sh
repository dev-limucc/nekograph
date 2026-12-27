# What the general settings do down to the last step: the Material themes, a page that is reset, the hidden number, the folder of the files, files that are half sent or half loaded, a full disk,
# taps on pictures in the chat list, the icon of a notice, and the time with seconds in a chat below the settings. With made-up chats; nothing leaves the phone.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- themes, a reset, the own number, the folder, files that are half sent or half loaded, a full disk"; proof base2
echo "- pictures in the chat list"; proof base2 1
echo "- the icon of a notice"; proof base2 2
echo "- a chat below the settings"; bash tools/t.sh chat -990007 12 >/dev/null; sleep 2; proof base2 3
echo "BASE2 DONE"
