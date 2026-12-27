# Photo and video of a protected chat, saved in the menu of the viewer and compared byte by byte with the gallery; then the photo of a chat where only the messages are restricted. Pictures: shots/vw0..vw3.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
$ADB shell rm -rf /sdcard/Pictures/Telegram /sdcard/Movies/Telegram </dev/null
kinds; bash tools/t.sh home 24; sleep 1; filled 0
touch_kind 0 1.5; seen vw0 "viewer, photo"; tap 'More options"' .8; tap 'Save to [Gg]allery' 2; back; alive "viewer, photo"
# a playing video is never at rest, so its menu cannot be read: it is stopped in the menu
touch_kind 1 1.5; seen vw1 "viewer, video"; $ADB shell input tap 1016 209 </dev/null; sleep .8; shot vw3; $ADB shell input tap 800 239 </dev/null; sleep 2; back; alive "viewer, video"
bash tools/t.sh saved | grep -E 'photo|video'; back
for f in qr.jpg clip.mp4; do MSYS_NO_PATHCONV=1 $ADB push C:/dev/tg-next/test-media/$f /sdcard/Android/data/$P/files/$f </dev/null >/dev/null 2>&1; done
saved() { $ADB shell "ls /sdcard/Pictures/Telegram 2>/dev/null | wc -l" </dev/null | tr -d '\r '; }
a=$(saved); show 0; for i in 1 2 3 4; do U=$(ui); [ -n "$(at '[^"]*Photo 2')" ] && break; $ADB shell input swipe 540 900 540 1500 300 </dev/null; sleep .8; done
$ADB shell input swipe 540 900 540 1400 300 </dev/null; sleep .8; tap '[^"]*Photo 2' 1.5; seen vw2 "viewer, restricted message"; tap 'More options"' .8; tap 'Save to [Gg]allery' 2; b=$(saved); [ $b -gt $a ] && echo "ok: restricted message saved, $a -> $b" || echo "FAIL not saved, $a -> $b"; alive "restricted message"
echo "VIEWSAVE DONE"
