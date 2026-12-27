# t.me links: the row in General is there until Android gives the links to this app, then it goes away and links open here.
. "$(dirname "$0")/home_lib.sh"; P=app.nekograph.beta
give() { $ADB shell pm set-app-links-user-selection --user 0 --package $P $1 t.me telegram.me telegram.dog </dev/null; }
opens() { $ADB shell cmd package resolve-activity --brief -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -c android.intent.category.DEFAULT -d https://t.me/telegram </dev/null | tr -d '\r' | tail -1; }
end() { bash tools/t.sh page general; sleep 1; for i in 1 2 3 4; do $ADB shell input swipe 540 1900 540 500 150 </dev/null; done; sleep 1; T=$(texts 40); }
give false; fresh; end; has "$T" "Open t.me links" "the row is there"; shot ol1; echo "opens before: $(opens)"
tap 'Open t.me links' 2; echo "Android's page: $($ADB shell dumpsys activity activities </dev/null | grep -m1 topResumedActivity | grep -oE '[a-z.]+/[A-Za-z.$]+')"; shot ol2; back
give true; bash tools/t.sh page neko; sleep .5; end; hasnt "$T" "Open t.me links" "gone once it is given"; o=$(opens); has "$o" "$P" "t.me opens here"
give false; crash; echo "OWNLINKS DONE"
