# Telegraph: holding the name in the profile of a public channel. Picture: shots/tn1. Only looks.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell am start -a android.intent.action.VIEW -d "tg://resolve?domain=${1:-TAndroidAPK}" -p $T </dev/null >/dev/null; sleep 7
$ADB shell input tap 430 209 </dev/null; sleep 2.5; U=$(ui); echo "$U" | grep -E 'text="[^"]+"' | grep -oE 'text="[^"]*"|bounds="[^"]*"' | head -12 | tr '\n' ' '; echo
p=$(echo "$U" | grep -E '(text|content-desc)="Telegram' | grep -oE 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); echo "name at $p"
$ADB shell input swipe $p $p 900 </dev/null; sleep 1.5; shot tn1; echo "hold: $(texts 12)"; $ADB shell am force-stop $T </dev/null
