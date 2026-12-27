# Taps, drags and keys at random in the made-up account, to find what crashes. usage: monkey_test.sh <place> <seed>; place: home chat settings media queue.
# Without a network: a random finger could reach the login page, and nothing may leave the phone.
. "$(dirname "$0")/home_lib.sh"
WHERE=${1:-home}; SEED=${2:-1}
air() { $ADB shell cmd connectivity airplane-mode $1 </dev/null >/dev/null; }
finish() { $ADB shell 'pkill -9 -f commands.monkey; am force-stop '$P'; cmd statusbar disable-for-setup false; cmd uimode night no' </dev/null >/dev/null 2>&1; air disable; }
trap finish EXIT
air enable; fresh; bash tools/t.sh signed x 1; bash tools/t.sh home 24
[ "$($ADB shell settings get global airplane_mode_on </dev/null | tr -d '\r')" = 1 ] || { echo "FAIL the network is still on"; exit 1; }
$ADB shell cmd statusbar disable-for-setup true </dev/null >/dev/null
case $WHERE in
  chat) bash tools/t.sh chat -990003 30;;
  settings) $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko" -p $P </dev/null >/dev/null;;
  media) bash tools/t.sh kinds -990003 0; bash tools/t.sh chat -990003 0;;
  queue) bash tools/t.sh files x 6; W=2 bash tools/t.sh page qpage;;
esac
sleep 1.5
# the launcher is not started again by the monkey, only our own pages; no system keys (volume, home)
$ADB shell "timeout 70 monkey -p $P -s $SEED --throttle 45 --pct-touch 58 --pct-motion 16 --pct-trackball 0 --pct-pinchzoom 3 --pct-nav 4 --pct-majornav 12 --pct-syskeys 0 --pct-appswitch 2 --pct-flip 0 --pct-anyevent 5 --ignore-crashes -v 4000" </dev/null > logs/monkey-$WHERE-$SEED.txt 2>&1
grep -E 'CRASH|NOT RESPONDING|aborted|Events injected' logs/monkey-$WHERE-$SEED.txt | cut -c1-160 | head -4
[ "$($ADB shell settings get global airplane_mode_on </dev/null | tr -d '\r')" = 1 ] || echo "FAIL the network came on"
# Android's own picture of the screen can hang or crash on a busy phone: only our app counts, and the fingers go on
if grep -q 'CRASH: '$P'\|NOT RESPONDING: '$P logs/monkey-$WHERE-$SEED.txt; then echo "FAIL $WHERE $SEED"; grep -aE '^// (Short|Long)|^// +(at |java|kotlin|Caused)|^// Caused' logs/monkey-$WHERE-$SEED.txt | cut -c1-170 | head -24; else alive "$WHERE $SEED"; echo "ok: $WHERE $SEED"; fi
echo "MONKEY DONE"
