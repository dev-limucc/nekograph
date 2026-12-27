# LIMIT 400
# Every place that shows the logo of the app, light and dark. Pictures: shots/lo-<light|dark>-<place>, the start animation as a film shots/lo-<light|dark>-start.mp4.
# Whether an old logo is left in the app file says tools/logo_check.py.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }
home() { leave; }
# as from the home screen: only then Android shows the start animation
film() { $ADB shell am force-stop $P </dev/null; home; $ADB shell screenrecord --bit-rate 16000000 --time-limit 5 /sdcard/lo.mp4 </dev/null & sleep 1
  $ADB shell am start --splashscreen-show-icon -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $P/org.telegram.messenger.DefaultIcon </dev/null | grep Error; wait $!; sleep .5; $ADB pull /sdcard/lo.mp4 shots/lo-$1-start.mp4 >/dev/null 2>&1; }
for m in light dark; do
  $ADB shell cmd uimode night $([ $m = dark ] && echo yes || echo no) </dev/null >/dev/null
  fresh; film $m; shot lo-$m-1intro; alive "$m: start page"
  bash tools/t.sh home 24 >/dev/null; sleep 2; [ $m = dark ] || { proof logo 5; proof logo 6; }; shot lo-$m-2list; echo "$m title: $(ui | grep -oE 'content-desc="(Nekograph|Telegram)[^"]*"' | head -1)"
  page neko/general; shot lo-$m-3icons; $ADB shell input swipe 540 1700 540 1000 300 </dev/null; sleep 1; shot lo-$m-3more; alive "$m: icons"; back
  page theme; for i in 1 2 3; do $ADB shell input swipe 540 1900 540 500 250 </dev/null; sleep .7; done; shot lo-$m-3chat; back
  bash tools/t.sh proof logo 0 >/dev/null; sleep 2.5; shot lo-$m-4invite; back
  bash tools/t.sh proof logo 1 >/dev/null; sleep 3; shot lo-$m-5person; alive "$m: QR codes"; back
  bash tools/t.sh proof logo 2 >/dev/null; sleep 1.2; shot lo-$m-6terms; bash tools/t.sh proof logo 3 >/dev/null
  bash tools/t.sh signed x 1 >/dev/null; home; bash tools/t.sh proof logo 4 >/dev/null; sleep 3; shot lo-$m-7bar; $ADB shell cmd statusbar expand-notifications </dev/null; sleep 1.5; shot lo-$m-8notice; $ADB shell cmd statusbar collapse </dev/null; sleep .8
  $ADB shell am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:$P </dev/null >/dev/null 2>&1; sleep 2; shot lo-$m-9android; home
  $ADB shell input swipe 540 1900 540 500 250 </dev/null; sleep 1.5; shot lo-$m-10apps; home; alive "$m: outside"
done
$ADB shell cmd uimode night no </dev/null >/dev/null; echo "LOGO DONE"
