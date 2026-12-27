# Photo, video, round video, voice, music, GIF, file and a picture sent as a file: each saved by its menu entry, then compared byte by byte with what is in the folders of the phone.
# First protected, then protected and not on the phone yet (the chat is left while they load), seen once, and an ordinary chat. Pictures: shots/sv0..sv3. The last two are save2_test.sh.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
kinds; bash tools/t.sh home 24; sleep 1; bash tools/t.sh set keep_view_once 1
round() {
  echo "-- $2"; $ADB shell rm -rf /sdcard/Pictures/Telegram /sdcard/Movies/Telegram /sdcard/Music/Telegram /sdcard/Download/Telegram </dev/null
  filled $1; alive "$2: chat"; W=2 bash tools/t.sh save 0 1; shot sv$1; alive "$2: save"
  if [ $1 = 1 ]; then back; sleep 1; W=3 bash tools/t.sh come $C 1; else sleep 1.5; fi
  bash tools/t.sh saved; alive "$2: saved"; [ $1 = 1 ] || back
}
case ${PART:-1} in 1) round 0 "protected"; round 1 "protected, loaded first";; 2) round 2 "seen once"; round 3 "ordinary chat";; esac
echo "SAVE DONE"
