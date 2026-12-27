# LIMIT 300
# The code pages. Without a finger (CodePageTest): the keys are there after every question, the last row ends above a bar with three buttons, Back right after the code.
# With one: a locked chat right behind the page of the app, the next lock, and a phone that has forgotten the finger. The phone gets the PIN 1111 for that, and gives it back.
. "$(dirname "$0")/home_lib.sh"
PIN=1111 CHAT=-990003 BAR=$($ADB shell settings get secure navigation_mode </dev/null | tr -d '\r')
is() { # what expected got
  [ "$2" = "$3" ] && echo "ok: $1" || echo "FAIL $1: $3 instead of $2"; }
bar() { $ADB shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.$1 </dev/null >/dev/null 2>&1; }
size() { $ADB shell wm size $1 </dev/null >/dev/null; $ADB shell wm density $2 </dev/null >/dev/null; [ "$BAR" = 2 ] && bar $3; sleep 2; }
prints() { $ADB shell dumpsys fingerprint </dev/null | grep -oE '"count":[0-9]+' | head -1 | grep -oE '[0-9]+' || echo 0; }
finger() { $ADB emu finger touch 1 </dev/null >/dev/null 2>&1; sleep .5; $ADB emu finger remove </dev/null >/dev/null 2>&1; sleep ${1:-2}; }
# Android's own window with the question; it needs a moment to come
asks() { local i; for i in $(seq 8); do $ADB shell dumpsys window windows </dev/null | grep -qE 'Window #.*Biometric' && { echo asks; return; }; sleep .5; done; echo silent; }
covered() { bash tools/t.sh away state | grep -oE 'cover=[01]' | tail -1; }
# the app is left, locks itself and comes back
again() { leave; bash tools/t.sh code 1234 1 >/dev/null; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null 2>&1; sleep 1; }
trap 'size reset reset gestural; $ADB shell locksettings clear --old $PIN </dev/null >/dev/null 2>&1; $ADB shell pm clear $P </dev/null >/dev/null' EXIT

echo "- without a finger"; size 1080x2160 480 threebutton
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; proof codepage
# the window of the code page is there before that of the app: nobody has told the height of the bar yet
bash tools/t.sh code 1234 1 >/dev/null; $ADB shell am force-stop $P </dev/null; sleep 1; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null 2>&1; sleep 4
low=$(ui | grep -E 'text="0"|content-desc="0"|passcode_btn_0"' | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print $4}' | sort -n | tail -1)
bar=$($ADB shell dumpsys window </dev/null | tr -d '\r' | grep -oE 'navigationBars[^\[]*frame=\[[0-9]+,[0-9]+\]' | grep -oE '[0-9]+\]$' | tr -d ']' | sort -n | tail -1); shot fp0
[ -n "$low" ] && [ -n "$bar" ] && [ $low -le $bar ] && echo "ok: also after a cold start the last row ends above the bar ($low, $bar)" || echo "FAIL a cold start: the last row ends at ${low:-?}, the bar begins at ${bar:-?}"
pin 1234 2 >/dev/null 2>&1; size reset reset gestural

echo "- a finger for the phone"; $ADB shell locksettings set-pin $PIN </dev/null >/dev/null
$ADB shell am start -a android.settings.FINGERPRINT_ENROLL </dev/null >/dev/null; sleep 2.5; $ADB shell input text $PIN </dev/null; $ADB shell input keyevent 66 </dev/null; sleep 2.5
for i in $(seq 40); do
  [ "$(prints)" -gt 0 ] && break
  p=$(ui | grep -iE 'text="(i agree|agree|more|next|start|continue)"' | grep -oE 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}')
  [ -n "$p" ] && { $ADB shell input tap $p </dev/null; sleep 1; } || finger .3
done
[ "$(prints)" -gt 0 ] && echo "ok: the phone knows a finger" || { echo "FAIL the phone has learned no finger: $(texts 8)"; exit 1; }

echo "- with a finger"; fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; bash tools/t.sh code 1234 >/dev/null; bash tools/t.sh lock $CHAT >/dev/null
bash tools/t.sh chat $CHAT 12 >/dev/null; sleep 1.5; is "a locked chat asks for the finger" "asks cover=1" "$(asks) $(covered)"
finger; is "and opens with it" "silent cover=0" "$(asks) $(covered)"; alive "one question"
again; is "the page of the app asks" asks "$(asks)"
finger 3; is "right behind it the chat asks too" "asks cover=1" "$(asks) $(covered)"; shot fp1
finger; is "and opens" "silent cover=0" "$(asks) $(covered)"; alive "two questions"
again; is "the next lock asks anew" asks "$(asks)"; shot fp2
# a wrong way in would be an old answer that opens the page by itself
sleep 3; is "and nothing opens it but a finger" "asks cover=0" "$(asks) $(covered)"
finger 3; $ADB shell input keyevent 4 </dev/null; sleep 1; pin 1234 2; is "after Back on the question the chat takes its code" "silent cover=0" "$(asks) $(covered)"

echo "- the finger is gone"; leave; $ADB shell locksettings clear --old $PIN </dev/null >/dev/null; sleep 2; is "the phone has forgotten it" 0 "$(prints)"
again; sleep 1; shot fp3; is "no question" silent "$(asks)"
pin 1234 3 1296; is "the page of the app has keys and takes its code, the chat asks behind it" "silent cover=1" "$(asks) $(covered)"
pin 1234 2; is "with keys as well" "silent cover=0" "$(asks) $(covered)"; alive "without a finger"
crash; echo "FINGERPRINT DONE"
