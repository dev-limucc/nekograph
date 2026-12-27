# Ghost mode without leaks and Always online after the app was closed: what is told and what is not, secret chat, counters, stories, live stories, own profile, Android's permission, the service. Pictures: shots/gh1..gh4.
. "$(dirname "$0")/home_lib.sh"; export W=.2
is() { [ "$2" = "$3" ] && echo "ok: $1" || echo "FAIL $1: $3 instead of $2"; }
another() { [ -n "$2" ] && [ "$1" != "$2" ] && echo yes || echo "no, $1 then $2"; }
# a test of GhostTest: begin starts it, waits waits for a line of it, ends prints what it found
begin() { bash tools/t.sh leaks $1 ${2:-0} >/dev/null; }
waits() { local i; for i in $(seq 40); do $ADB logcat -d -s NekoTest:V </dev/null | grep -q "$1" && return; sleep .4; done; echo "FAIL waited in vain: $1"; }
ends() { waits "$1 is through"; $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r' | grep -oE '(ok:|FAIL).*'; alive "$1"; }
leaks() { begin $1 ${2:-0}; ends $1; }
# found: is it on the screen now? press: taps a text of that screen
found() { U=$(ui); has "$(echo "$U" | grep -oE '(text|content-desc)="[^"]+"' | cut -d'"' -f2 | cut -c1-90 | tr '\n' ',')" "$1" "$2"; }
press() { local p; p=$(at "$1"); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "NOT FOUND: $1"; sleep ${2:-1}; }
switch() { bash tools/t.sh set $1 $2 >/dev/null; }
value() { bash tools/t.sh get $1 | tr -d '\r' | grep -oE "$1=[0-9]+" | tail -1 | cut -d= -f2; }
# may Android not stop the app? + or -; it outlives "pm clear"
allow() { $ADB shell dumpsys deviceidle whitelist $1$P </dev/null >/dev/null; sleep .5; }
service() { $ADB shell dumpsys activity services $P </dev/null | tr -d '\r' | grep -oE 'ServiceRecord\{[0-9a-f]+ [^ ]+ [^ ]*NotificationsService' | head -1; }
runs() { [ -n "$(service)" ] && echo 1 || echo 0; }
pid() { $ADB shell pidof $P </dev/null | tr -d '\r'; }

allow -; fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
leaks tables; leaks leave; leaks secret; leaks channel; leaks stories
begin live; waits "press Back"; shot gh1; $ADB shell input keyevent 4 </dev/null; ends live

$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/always_online" -p $P </dev/null >/dev/null 2>&1; sleep 1.8
tap 'Always online' 1; shot gh2; found "Android stops apps" "switched on without the permission: it says why it needs it"; is "and stays off" 0 "$(value always_online)"
press 'Continue' 1.5; shot gh3; found "run in background" "Android asks"
press 'Allow"' 0; leaks note 1; is "allowed: it is on" 1 "$(value always_online)"; is "the service runs" 1 "$(runs)"
leaks clock 1; switch always_online 1
allow -; leave; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null
leaks note 0; is "the permission was taken away: it is off" 0 "$(value always_online)"; is "the service ends" 0 "$(runs)"
leaks clock 0

begin wait 0; is "nothing needs the service" 0 "$(runs)"
switch special_contacts 1; is "special contacts need it" 1 "$(runs)"
# whether a stopped one comes back is a question for waits_test.sh: without a login nobody needs it
switch special_contacts 0; is "no longer needed" 0 "$(runs)"
begin stop; sleep 1; is "then none comes" 0 "$(runs)"; alive service

back; begin own; waits "look at the profile"; shot gh4; ends own

allow +; switch always_online 1; leave
A=$(pid); $ADB shell su 0 kill -9 $A </dev/null
for i in $(seq 16); do sleep .5; [ "$(another "$A" "$(pid)")" = yes ] && break; done; sleep 1
is "the app was ended while it was closed: it comes back" yes "$(another "$A" "$(pid)")"; is "with its service" 1 "$(runs)"; is "still always online" 1 "$(value always_online)"
allow -; alive "after the end"; echo "GHOST DONE"
