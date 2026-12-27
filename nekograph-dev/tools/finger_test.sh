# LIMIT 900
# Presses and holds everything on every page, menu and question of ours, one after another (see Finger). usage: finger_test.sh <seconds> [scene ...]
# Goes on where the last run stopped, after a crash with the next button. Start anew: rm -rf logs/finger
# HALF=1, HALF=2: every other scene, with a book of its own (logs/finger1, logs/finger2), so that two phones share the work.
# LOOK=dark or LOOK=light: goes to every place it knows only to take its picture. Pictures: logs/finger/light, logs/finger/dark; tools/places.py makes sheets of them.
. "$(dirname "$0")/home_lib.sh"
LIMIT=${1:-840}; shift; B=logs/finger${HALF:-}; KIND=${LOOK:-light}; END=ended; [ -z "${LOOK:-}" ] || END=looked-$KIND; mkdir -p $B/$KIND; touch $B/book.txt; F=/sdcard/Android/data/$P/files/finger.txt; LOG=$B/log-$(date +%H%M%S).txt
ALL="settings:0 page:general page:dialogs page:chat page:forward page:profile page:contacts page:links page:storage page:draft_texts page:notifications page:toast page:timeline page:favorite_messages page:contact_changes page:special_contacts page:accounts page:auto_answer page:app_lock page:app_pattern page:ghost page:privacy tab:0 chat:-990003 chat:-990008 chat:880000001 profile:-990003 profile:-990008 profile:880000001 page:qpage page:queues page:favorites page:hashtags page:changes page:special page:tracker page:online page:finder page:drafts page:bubbles page:ticks page:servers page:menu page:passcode page:app_icon tab:1 tab:2 tab:3"
[ -z "${HALF:-}" ] || ALL=$(echo $ALL | tr ' ' '\n' | awk -v h=$HALF 'NR % 2 == h % 2')
export MSYS_NO_PATHCONV=1
air() { $ADB shell cmd connectivity airplane-mode $1 </dev/null >/dev/null; }
speed() { local s; for s in window_animation_scale transition_animation_scale animator_duration_scale; do $ADB shell settings put global $s $1 </dev/null; done; }
# the book as it is now, also in the middle of a page: a phone that freezes takes only the last half minute with it
save() {
  timeout 10 $ADB pull $F $B/book.new </dev/null >/dev/null 2>&1 && [ "$(wc -l < $B/book.new)" -ge "$(wc -l < $B/book.txt)" ] || return
  sed -i "s/^looked	/looked-$KIND	/" $B/book.new; mv $B/book.new $B/book.txt
}
keep() { save; timeout 60 $ADB pull ${F%finger.txt}places/. $B/$KIND/ </dev/null >/dev/null 2>&1; }
finish() { keep; kill $reader 2>/dev/null; air disable; speed 1; $ADB shell "settings delete global hidden_api_policy; cmd uimode night no; am force-stop $P" </dev/null >/dev/null; }
# the made-up account with something on every page; nothing can leave the phone
ready() {
  fresh; $ADB push $B/book.txt $F </dev/null >/dev/null 2>&1; bash tools/t.sh signed x 1; bash tools/t.sh home tabs 24; bash tools/t.sh files x 6; bash tools/t.sh favorite 880000001 1
  local i; for i in 1 2 3; do W=.5 bash tools/t.sh finger none | grep -q 'finger ready' && return 0; $ADB shell input keyevent 4 </dev/null; sleep .5; done; echo "FAIL not on the first page"
}
# what every thread of the app does right now; prints where its first one is
threads() {
  local f=$B/threads-$(date +%H%M%S).txt; $ADB shell "su 0 kill -3 \$(pidof $P)" </dev/null; sleep 2; $ADB shell "su 0 sh -c 'cat \$(ls -t /data/anr/* | head -1)'" </dev/null | tr -d '\r' > $f
  echo "threads in $f"; sed -n '/^"main"/,/^$/p' $f | grep -a '  at \|state=' | head -12 | cut -c1-150
}
air enable; speed .3; $ADB shell "settings put global hidden_api_policy 1; cmd uimode night $([ $KIND = dark ] && echo yes || echo no)" </dev/null >/dev/null; $ADB logcat -G 8M </dev/null
# through cat: a program of Windows does not write behind what another one has added
(while :; do $ADB logcat -v brief -s NekoTest:V AndroidRuntime:E tmessages:E </dev/null; sleep .3; done 2>/dev/null | cat >> $LOG) & reader=$!; trap finish EXIT
[ "$($ADB shell settings get global airplane_mode_on </dev/null | tr -d '\r')" = 1 ] || { echo "FAIL the network is still on"; exit 1; }
up=
for scene in ${@:-$ALL}; do
  [ $SECONDS -gt $LIMIT ] && break
  for try in 1 2 3 4 5 6; do
    [ $SECONDS -gt $LIMIT ] && break; grep -q "^$END	$scene$" $B/book.txt && break
    [ -n "$up" ] || { ready > $B/ready.txt 2>&1; up=1; grep FAIL $B/ready.txt; }
    mark="$scene try $try $(date +%T)"; echo "I/NekoTest( 0): == $mark" >> $LOG; $ADB shell am broadcast -n $P/org.nekograph.TestReceiver -a org.nekograph.TEST --es do finger --es a "$scene" --ei n $([ -z "${LOOK:-}" ] && echo 0 || echo 1) </dev/null >/dev/null
    quiet=0; size=0; round=0; result=
    while [ $SECONDS -lt $LIMIT ]; do
      sleep 2; round=$((round + 1)); [ $((round % 15)) = 0 ] && save; part=$(tac $LOG | sed "/== $mark/q" | tac)
      case "$part" in *"finger done"*) result=done; break;; *"FATAL EXCEPTION"*) result=crash; break;; *"is stuck at"*|*"FAIL finger"*) result=stuck; break;; esac
      now=$(stat -c %s $LOG); [ $now = $size ] && quiet=$((quiet + 1)) || quiet=0; size=$now; [ $quiet -gt 6 ] && { result=silent; threads; break; }
    done
    keep
    case "$result" in
      done) echo "$part" | grep -a 'finger done' | sed 's/^.*finger done/ok: finger/' | tail -1; break;;
      crash) echo "FAIL $scene CRASH after $(echo "$part" | grep -a ': press ' | tail -1 | sed 's/^.*: press //' | cut -c1-150)"; sleep 1; tac $LOG | sed "/== $mark/q" | tac | grep -aE 'FATAL|Exception|Error:|at org\.' | sed 's/^E.AndroidRuntime([ 0-9]*): //' | cut -c1-170 | head -9; up=;;
      '') ;;
      *) echo "FAIL $scene $result after $(echo "$part" | grep -a ': press ' | tail -1 | sed 's/^.*: press //' | cut -c1-150)"; echo "$part" | grep -a 'FAIL' | tail -1 | cut -c1-200; up=;;
    esac
  done
done
# what the app caught and kept to itself, with a line of ours in it
python tools/finger_errors.py $LOG | head -30
grep -a 'NO BAR' $LOG | sed 's/^.*NO BAR/FAIL no title bar:/' | sort -u
left=0; for scene in ${@:-$ALL}; do grep -q "^$END	$scene$" $B/book.txt || left=$((left + 1)); done; echo "FINGER DONE, $(grep -c '^tried' $B/book.txt) pressed, $left places left"
