# Hidden accounts with three made-up accounts, without a network. Pictures: shots/ha1..ha7.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
who() { bash tools/t.sh accounts 0 0 | tail -1; }
fresh; keyed; offline; bash tools/t.sh accounts 3 3; start; sleep 3; shot ha1; alive "three accounts"
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/hidden_accounts" -p $P </dev/null >/dev/null 2>&1; sleep 2; tap 'Enable Hidden Accounts' 1.5
$ADB shell input text 1234 </dev/null; sleep 1.2; $ADB shell input text 1234 </dev/null; sleep 1.8; shot ha2; echo "on: $(texts 14)"; alive "code set"; back
bash tools/t.sh page accounts 0; sleep 1.5; echo "all: $(texts 12)"; U=$(ui); p=$(echo "$U" | grep 'More options' | grep -oE 'bounds="[^"]*"' | tail -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); $ADB shell input tap $p </dev/null; sleep 1; echo "menu: $(texts 10)"; tap 'Hide\"' 1.5; shot ha3; echo "hidden: $(texts 12)"; alive "hide"
hold 'Add\"'; shot ha4; echo "asks: $(texts 4)"; pin 1234 2; shot ha5; echo "only hidden: $(texts 12)"; alive "open"
tap 'Person 23' 3; shot ha6; who; alive "in the hidden account"
$ADB shell am force-stop $P </dev/null; start; sleep 3; shot ha7; echo "after a restart:"; who; alive "restart"; echo "ACCOUNTS DONE"
