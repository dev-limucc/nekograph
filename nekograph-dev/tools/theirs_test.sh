# Telegraph's settings pages. Pictures: shots/t-<name><n>. Only looks. A fresh start for every page: leaving one can open an advert.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
# name, y of its row, how many screens
sec() {
  $ADB shell am force-stop $T </dev/null; $ADB shell am start -a android.intent.action.VIEW -d "tg://settings" -p $T </dev/null >/dev/null; sleep 5; tap 'Telegraph Settings' 1.5
  $ADB shell input tap 400 $2 </dev/null; sleep 1.8; local i
  for i in $(seq 1 $3); do shot t-$1$i; echo "$1 $i: $(ui | grep -oE 'text="[^"]+"' | cut -d'"' -f2 | awk '!s[$0]++' | cut -c1-60 | tr '\n' '|')"; $ADB shell input swipe 540 1900 540 420 500 </dev/null; sleep 1; done
}
for a in "$@"; do sec ${a//:/ }; done
$ADB shell am force-stop $T </dev/null; echo "THEIRS DONE"
