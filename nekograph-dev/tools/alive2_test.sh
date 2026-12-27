# Is the app still reachable when it is not on the screen? Service, frozen or not, network in deep sleep. ALLOW=1: with Android's "no battery limits". Prints facts only.
ALLOW=1; . "$(dirname "$0")/home_lib.sh"; P=app.nekograph.beta
state() { local pid=$($ADB shell pidof $P </dev/null | tr -d '\r'); echo "$1: process ${pid:-GONE}, service $($ADB shell dumpsys activity services $P </dev/null | grep -c 'ServiceRecord.*NotificationsService'), $($ADB shell dumpsys activity processes </dev/null | grep -A60 "ProcessRecord{[^ ]* ${pid:-none}:$P" | grep -oE 'curAdj=[0-9-]+|oom adj: max=[0-9]+ .*set=[0-9]+|isFrozen=[a-z]+|mCurProcState=[0-9]+|curProcState=[0-9]+' | sort -u | tr '\n' ' ')"; }
$ADB shell dumpsys deviceidle whitelist $([ -n "${ALLOW:-}" ] && echo + || echo -)$P </dev/null | tr -d '\r'
fresh; bash tools/t.sh home 24; sleep 1.5; state "open"
$ADB shell input keyevent HOME </dev/null; sleep 3; state "home"
$ADB shell am make-uid-idle $P </dev/null; sleep 4; state "idle"
$ADB shell dumpsys battery unplug </dev/null; $ADB shell input keyevent SLEEP </dev/null; sleep 1; $ADB shell dumpsys deviceidle force-idle deep </dev/null | tr -d '\r'; sleep 3; state "deep sleep"; bash tools/t.sh reach 2>&1 | tail -2
$ADB shell dumpsys deviceidle unforce </dev/null >/dev/null; $ADB shell dumpsys battery reset </dev/null; $ADB shell input keyevent WAKEUP </dev/null; $ADB shell wm dismiss-keyguard </dev/null
$ADB shell am kill $P </dev/null; sleep 6; state "killed"; $ADB shell dumpsys deviceidle whitelist -$P </dev/null >/dev/null
echo "ALIVE DONE"
