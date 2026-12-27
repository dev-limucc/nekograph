# LIMIT 300
# What happens to a queue when something else happens to its files: a post is edited, the cleaner stops the loads, two of three large files are stopped,
# the phone was off at the time of the plan, an alarm starts the app, a logout. Buttons before a long list is read. Music that is not on this phone, saved
# from the player. The video of a link in unusual chats. The bin of the file manager where nothing may be deleted. Made-up people and an account, without a network.
. "$(dirname "$0")/home_lib.sh"
# the claims of one part of the proof inside the app, ok or FAIL
claims() { local l i; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null | sed -n "/ proof $1 $2/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 $2 does not come to its end"; alive "$1 $2"; }
proof() { bash tools/t.sh proof $1 $2 >/dev/null; claims $1 $2; }
# the same in a new process that no page has started; stopping the app takes its alarms away, as a reboot does
cold() { $ADB logcat -c -b all </dev/null; $ADB shell am force-stop $P </dev/null; sleep 1
  $ADB shell am broadcast --include-stopped-packages -n $P/org.nekograph.TestReceiver -a org.nekograph.TEST --es do proof --es a files3 --ei n $1 </dev/null >/dev/null; claims files3 $1; }
service() { $ADB shell dumpsys activity services $P </dev/null | grep -c 'ServiceRecord.*DownloadService'; }
awake() { $ADB shell dumpsys power </dev/null | grep -c "PARTIAL_WAKE_LOCK *'nekograph:files'"; }
# the made-up account is gone before the network is back, so nothing of it is ever sent
ZONE=$($ADB shell getprop persist.sys.timezone </dev/null | tr -d '\r') AUTO=$($ADB shell settings get global auto_time_zone </dev/null | tr -d '\r')
zone() { $ADB shell settings put global auto_time_zone ${1/null/1} </dev/null; $ADB shell su 0 cmd alarm set-timezone ${2:-GMT} </dev/null >/dev/null; }
trap 'zone $AUTO $ZONE; $ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
fresh; offline; bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- the queues"; proof files3 0
echo "- the player and the links"; proof files3 1
echo "- the bin"; bash tools/t.sh media x 6 >/dev/null; sleep 1.5; proof files2 3
echo "- after a reboot"; bash tools/t.sh accounts x 1 >/dev/null; proof files3 2; cold 3
[ $($ADB shell dumpsys alarm </dev/null | grep -cE '^ +tag=\*walarm\*:org\.nekograph\.downloads\.START') -gt 0 ] && echo "ok: Android has its alarm again" || echo "FAIL no alarm is set"
alarm() { $ADB shell su 0 am broadcast --include-stopped-packages -n $P/org.nekograph.feature.download.DownloadSchedule -a org.nekograph.downloads.START --ei queue 1 --el time $(date +%s)000 </dev/null >/dev/null; sleep 3; }
echo "- an alarm"; $ADB shell am force-stop $P </dev/null; sleep 1; alarm; proof files3 4
echo "- another time zone"; for one in Asia/Tokyo America/New_York; do zone 0 $one; sleep 2.5; [ "$($ADB shell getprop persist.sys.timezone </dev/null | tr -d '\r')" = $one ] || echo "FAIL the phone does not go to $one"; proof files3 6; done; zone $AUTO $ZONE
# at this hour the first queue is outside its plan, so the way back has stopped it
sleep 2.5; alarm
echo "- a logout"; start; [ $(service) -gt 0 ] && echo "ok: the service is there while something loads" || echo "FAIL no service while something loads"
[ $(awake) -gt 0 ] && echo "ok: and the phone does not fall asleep" || echo "FAIL the phone may sleep while something loads"
proof files3 5; sleep 1; [ $(service) = 0 ] && echo "ok: and gone after the logout" || echo "FAIL the service stays after the logout"
[ $(awake) = 0 ] && echo "ok: the phone may sleep again" || echo "FAIL the phone is kept awake for nothing"
echo "FILES3 DONE"
