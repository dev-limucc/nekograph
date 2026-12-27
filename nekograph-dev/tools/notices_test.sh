# Pages of notifications, toasts, auto answer, accounts and proxies; made-up proxies, no account. Pictures: shots/nt1..nt9.
. "$(dirname "$0")/home_lib.sh"
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }
fresh; bash tools/t.sh home 24; sleep 1.5
page notifications; shot nt1; echo "notices: $(texts 14)"; alive "notifications"; back
page toast; shot nt2; $ADB shell input swipe 540 2000 540 600 300 </dev/null; sleep 1; tap 'Test toast' .5; shot nt3; alive "toast"; back
page auto_answer; shot nt4; tap "Answer text" 1.5; back; sleep .5; echo "no change, no question: $(texts 4)"; tap "Answer text" 1.5; code() { $ADB shell input text "$1" </dev/null; sleep .8; }; $ADB shell input tap 450 375 </dev/null; sleep .6; code away; shot nt5; echo "answer: $(texts 8)"; alive "answer page"; $ADB shell dumpsys input_method </dev/null | grep -q "mInputShown=true" && back; back; echo "asks: $(texts 5)"; tap 'Discard|DISCARD' .8; back
page accounts; tap 'Manage accounts' 1.5; shot nt6; echo "accounts: $(texts 8)"; alive "accounts"; back; back
bash tools/t.sh copy 'https://t.me/proxy?server=192.0.2.1&port=443&secret=00000000000000000000000000000000' 0; $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/data/proxy" -p $P </dev/null >/dev/null 2>&1; sleep 2; tap 'Proxy Settings' 1.5; shot nt7; echo "proxies: $(texts 10)"
tap 'More options\"' 1; shot nt8; echo "menu: $(texts 12)"; tap 'Import from clipboard' 1.5; shot nt9; echo "after: $(texts 10)"; alive "proxies"; echo "NOTICES DONE"
