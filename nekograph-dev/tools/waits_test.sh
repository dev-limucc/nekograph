# Do messages reach the closed app? The service, its quiet notification, Android's permission, deep sleep, a killed process.
. "$(dirname "$0")/home_lib.sh"; . "$(dirname "$0")/protected_lib.sh"; P=app.nekograph.beta
allow() { $ADB shell dumpsys deviceidle whitelist $1$P </dev/null >/dev/null; sleep 2; }
is() { # what expected got
  [ "$2" = "$3" ] && echo "ok: $1" || echo "FAIL $1: $3 instead of $2"; }
front() { $ADB shell dumpsys activity services $P </dev/null | tr -d '\r' | grep -A40 'ServiceRecord.*NotificationsService' | grep -oE 'isForeground=[a-z]+' | grep . | head -1 | grep . || echo isForeground=false; }
runs() { $ADB shell dumpsys activity services $P </dev/null | grep -c 'ServiceRecord.*NotificationsService'; }
notice() { $ADB shell dumpsys notification --noredact </dev/null | grep -c "NotificationRecord.*pkg=$P.*id=7301"; }
state() { local pid=$($ADB shell pidof $P </dev/null | tr -d '\r'); echo "$1: process ${pid:-GONE} $($ADB shell dumpsys activity processes </dev/null | grep -A60 "ProcessRecord{[^ ]* ${pid:-none}:$P" | grep -oE 'curAdj=[0-9-]+|isFrozen=[a-z]+' | sort -u | tr '\n' ' ')"; }
allow -; fresh; bash tools/t.sh home 24; sleep 1; is "nobody logged in: no notification" 0 "$(notice)"
net disable; bash tools/t.sh signed x 1; $ADB shell input keyevent HOME </dev/null; sleep 2
is "without permission: runs in front" isForeground=true "$(front)"; for i in 1 2 3 4 5 6; do [ "$(notice)" = 1 ] && break; sleep 2; done; is "under a notification" 1 "$(notice)"; state "without permission"
$ADB shell cmd statusbar expand-notifications </dev/null; sleep 1.5; shot wt1; $ADB shell cmd statusbar collapse </dev/null
allow +; is "allowed: stays in front, an app behind others would be frozen" isForeground=true "$(front)"; is "under one notification" 1 "$(notice)"; is "still runs" 1 "$(runs)"
# the shade of a test phone gets stuck now and then until Android's system interface starts anew; without it the swipe would go over the empty screen
Y=; for i in 1 2 3 4 5; do $ADB shell cmd statusbar expand-notifications </dev/null; sleep 1.5; U=$(ui); Y=$(at 'Waiting for messages' | cut -d' ' -f2); [ -n "$Y" ] && break; $ADB shell cmd statusbar collapse </dev/null; [ $i = 2 ] && { $ADB shell su 0 pkill -f com.android.systemui </dev/null; sleep 9; $ADB shell input keyevent HOME </dev/null; }; sleep 1; done; shot wt2
[ -n "$Y" ] && $ADB shell input swipe 250 $Y 1050 $Y 120 </dev/null || echo "FAIL the shade of the phone does not open"; sleep 2; is "it can be swiped away" 0 "$(notice)"; is "and the app stays awake" isForeground=true "$(front)"; $ADB shell cmd statusbar collapse </dev/null
$ADB shell am start -n $P/org.telegram.ui.LaunchActivity </dev/null >/dev/null 2>&1; sleep 4; $ADB shell input keyevent HOME </dev/null; sleep 4; is "opened and left again: it does not come back" 0 "$(notice)"
# two other apps, and longer than Android waits before it freezes; from 900 on it does
for other in android.settings.SETTINGS android.intent.action.DIAL; do $ADB shell am start -a $other </dev/null >/dev/null 2>&1; sleep 2; done; sleep 15
adj=$($ADB shell "cat /proc/\$(pidof $P)/oom_score_adj" </dev/null | tr -d '\r'); [ "${adj:-1000}" -lt 900 ] && echo "ok: awake behind two other apps" || echo "FAIL awake behind two other apps: $adj"; state "behind two other apps"
$ADB shell input keyevent HOME </dev/null; sleep 1
one() { $ADB shell dumpsys activity services $P </dev/null | tr -d '\r' | grep -oE 'ServiceRecord\{[0-9a-f]+ [^ ]+ [^ ]*NotificationsService' | head -1; }
A=$(one); bash tools/t.sh leaks stop 0 >/dev/null; for i in 1 2 3 4 5 6; do B=$(one); [ -n "$B" ] && [ "$A" != "$B" ] && break; sleep 1; done; is "stopped: a new one comes" yes "$([ -n "$B" ] && [ "$A" != "$B" ] && echo yes || echo "no, $A then $B")"
is "looks after the connection" 1 "$($ADB shell dumpsys alarm </dev/null | grep -A4 "RTC_WAKEUP\|ELAPSED_WAKEUP" | grep -c "AppStartReceiver" | sed 's/^[1-9][0-9]*$/1/')"
bash tools/t.sh signed x 0; net enable; sleep 4
$ADB shell dumpsys battery unplug </dev/null; $ADB shell input keyevent SLEEP </dev/null; sleep 1; $ADB shell dumpsys deviceidle force-idle deep </dev/null | tr -d '\r'; sleep 2
state "deep sleep"; W=5 bash tools/t.sh reach 2>&1 | grep -i 'reached' | sed 's/^.*NekoTest: //; s/^reached/ok: reached/; s/^NOT/FAIL not/'
$ADB shell dumpsys deviceidle unforce </dev/null >/dev/null; $ADB shell dumpsys battery reset </dev/null; $ADB shell input keyevent WAKEUP </dev/null; $ADB shell wm dismiss-keyguard </dev/null
$ADB shell su 0 kill -9 $($ADB shell pidof $P </dev/null | tr -d '\r') </dev/null; sleep 9; is "killed: comes back by itself" 1 "$(runs)"; state "killed"
allow -; crash; echo "WAITS DONE"
