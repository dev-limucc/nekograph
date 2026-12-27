# Pictures of the MaterialGlass sample: shots/lb1..lb16, film of click and hold: shots/lb.mp4
. "$(dirname "$0")/home_lib.sh"
L=dev.supergooey.materialglass
$ADB install -r "$1" </dev/null | tail -1
$ADB logcat -c -b all </dev/null
i=0
for s in Lineup Controls InList Motion Button Switch Checkbox Radio Slider SegmentedControl Chip Stepper SearchBar Menu Badge Snackbar; do
  i=$((i + 1)); $ADB shell am force-stop $L </dev/null; $ADB shell am start -W -n $L/.MainActivity --es scene $s </dev/null >/dev/null; sleep 1.2; bash tools/shot.sh lb$i
  [ -n "$($ADB shell pidof $L </dev/null)" ] || echo "NOT RUNNING: $s"
done
crash 6; echo "LIB DONE"
