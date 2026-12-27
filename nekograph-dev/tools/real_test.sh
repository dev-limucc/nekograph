# LIMIT 1300
# With the real server, on the phone with the login only: PHONE=live. Never fresh, never made-up data, no pictures of the chat list. See RealTest.
# real_test.sh [part]...: 0 the two chats, 1 one of every kind, 2 saving, 3 forwarding, 4 the queue, 5 a reminder while the app is closed, 6 a big file stops and goes on, 7 and 8 the app dies in the middle of it, 9 editing and so on, 10 recording, 11 a video link, 12 the chat as a page, 13 and 14 what others see of us
export ANDROID_SERIAL=emulator-5584
. "$(dirname "$0")/home_lib.sh"
$ADB shell mkdir -p /sdcard/Android/data/$P/files </dev/null; MSYS_NO_PATHCONV=1 $ADB push C:/dev/tg-next/test-media/kinds/. /sdcard/Android/data/$P/files/ </dev/null 2>&1 | tail -1 | cut -c1-80
# Telegram's questions about contacts and pictures would stand over the app
for p in READ_CONTACTS READ_MEDIA_IMAGES READ_MEDIA_VIDEO READ_MEDIA_VISUAL_USER_SELECTED READ_MEDIA_AUDIO; do $ADB shell pm set-permission-flags $P android.permission.$p user-set user-fixed </dev/null; done
start
for part in ${@:-0 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20 21}; do
  echo "- part $part"
  # here the app ends itself in the middle of a file, as when Android takes the memory
  [ $part = 7 ] && { was=$($ADB shell pidof $P </dev/null); bash tools/t.sh proof real 7 >/dev/null; for i in $(seq 200); do [ "$($ADB shell pidof $P </dev/null)" = "$was" ] || break; sleep 1; done; [ $i = 200 ] && echo "FAIL it never came to the middle"; sleep 2; start; continue; }
  # this phone has no front camera
  [ $part = 10 ] && { for p in RECORD_AUDIO CAMERA; do $ADB shell pm grant $P android.permission.$p </dev/null; done; bash tools/t.sh set round_back_camera 1 >/dev/null; }
  # always online: Android must not save battery here, and the app is away for longer than a status lasts
  [ $part = 14 ] && { $ADB shell dumpsys deviceidle whitelist +$P </dev/null >/dev/null; bash tools/t.sh set always_online 1 >/dev/null; $ADB shell input keyevent 3 </dev/null
    # the app that was in front last is never frozen, so two others are opened
    for other in android.settings.SETTINGS android.intent.action.DIAL; do $ADB shell am start -a $other </dev/null >/dev/null 2>&1; sleep 2; done; for i in $(seq 100); do sleep 1; done; }
  # the chat that was hidden before stays so over a start
  [ $part = 16 ] || [ $part = 21 ] && start
  proof real $part $([ $part = 20 ] && echo 420 || echo 260)
  [ $part = 10 ] && bash tools/t.sh set round_back_camera 0 >/dev/null
  [ $part = 14 ] && { bash tools/t.sh set always_online 0 >/dev/null; $ADB shell dumpsys deviceidle whitelist -$P </dev/null >/dev/null; }
  [ $part = 5 ] || continue
  $ADB shell input keyevent 3 </dev/null; sleep 1; $ADB shell am kill $P </dev/null; sleep 1; [ -n "$($ADB shell pidof $P </dev/null)" ] && echo "it runs on in the background" || echo "Android has ended it"
  # only whether it is there: what others write is nobody's business here
  for i in $(seq 100); do [ "$($ADB shell dumpsys notification --noredact </dev/null | grep -c 'Reminder of the test')" -gt 0 ] && { echo "ok: it is announced while the app is not on the screen"; break; }; sleep 1; done; [ $i = 100 ] && echo "FAIL no notice of the reminder"
done
echo "REAL DONE"
