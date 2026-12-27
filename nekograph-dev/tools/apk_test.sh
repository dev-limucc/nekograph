# What the app says before an APK is installed. Nothing is installed. Pictures: shots/ap1..ap4.
. "$(dirname "$0")/home_lib.sh"
fresh; $ADB shell appops set $P REQUEST_INSTALL_PACKAGES allow </dev/null; bash tools/t.sh home 24; sleep 1
bash tools/t.sh apk '' 0; sleep 1.5; shot ap1; echo "own: $(texts 14)"; alive "own"; tap 'Cancel' .8; echo "after cancel: $(texts 3)"
other=$($ADB shell pm path ir.ilmili.telegraph </dev/null | head -1 | cut -d: -f2 | tr -d '\r'); bash tools/t.sh apk "$other" 0; sleep 1.5; shot ap2; echo "other: $(texts 16)"; alive "other"; back
echo nonsense > logs/bad.apk; BAD=/sdcard/Android/data/$P/cache/bad.apk; $ADB push logs/bad.apk $BAD </dev/null >/dev/null 2>&1
bash tools/t.sh apk "/storage/emulated/0/Android/data/$P/cache/bad.apk" 0; sleep 1.5; shot ap3; echo "broken: $(texts 14)"; alive "broken"; back
bash tools/t.sh set app_check 0; bash tools/t.sh apk "/storage/emulated/0/Android/data/$P/cache/bad.apk" 0; sleep 2; shot ap4; echo "switched off: $(texts 5)"; back; back; alive "off"; echo "APK DONE"
