# Chat export: the page itself, its row in the chat settings, no account. Then "saved your number". Pictures: shots/ex1..ex4.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 1; bash tools/t.sh export; alive "page"
$ADB exec-out su 0 cat /data/data/$P/cache/export.html </dev/null > logs/export.html
for w in '<b>Bold and <i>italic</i></b><i> cross</i>' '&lt;script&gt;' 'href="http://javascript:' 'href="http://example.com"' 'href="#m1"' '<pre>Code</pre>' 'class="x"'; do grep -qF -- "$w" logs/export.html && echo "ok $w" || echo "MISSING $w"; done
grep -qE '<script|SECRET' logs/export.html && echo "LEAKED" || echo "ok nothing leaked"
proof export
bash tools/t.sh chat 880000001 30; sleep 1.5; tap 'More options\"' 1; tap 'Chat settings' 1.5; $ADB shell input swipe 540 1900 540 700 200 </dev/null; sleep 1; shot ex1; tap 'Export chat' 1; shot ex2; echo "asks: $(texts 5)"; tap 'Save\"' 3; shot ex3; echo "no account: $(texts 6)"; tap 'Cancel' 1; alive "export"
bash tools/t.sh events; sleep 2; bash tools/t.sh page changes 0; sleep 1.5; shot ex4; echo "changes: $(texts 14)"; alive "changes"; echo "EXPORT DONE"
