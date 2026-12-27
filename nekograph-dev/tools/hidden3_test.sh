# Part 1: leaving the app with something guarded open, a file picker, the card among the recent apps. Part 2 (hidden4): what hidden and paused accounts stay out of.
# Made-up people and accounts, without a network. Pictures: shots/hc1..hc4; hc3 has to show the app without its content.
. "$(dirname "$0")/home_lib.sh"
# the made-up accounts are gone before the network is back, so nothing of them is ever sent
trap '$ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
# before Android 13 the whole window is protected while the app is not in front
[ "$($ADB shell getprop ro.build.version.sdk </dev/null | tr -d '\r')" -lt 33 ] && old=1 || old=0
t() { bash tools/t.sh "$@" >/dev/null; }
# the steps answer at once
away() { W=.2 bash tools/t.sh away "$1"; }
steps() { away "$1" >/dev/null; sleep ${2:-1.5}; }
answer() { away "$1" | grep 'away:' | tail -1 | sed 's/.*away://'; }
# is <what> <steps> <wanted>...: every wanted pair is in the answer of the steps
is() { local what=$1 s w; s=$(answer "$2"); shift 2; for w in "$@"; do case "$s " in *" $w "*) ;; *) echo "FAIL $what: no $w in$s"; return;; esac; done; echo "ok: $what"; }
again() { $ADB shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null 2>&1; sleep ${1:-1.5}; }
# taps the last one of several
last() { local p; p=$(ui | grep -E "(text|content-desc)=\"$1" | grep -oE 'bounds="[^"]*"' | tail -1 | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "NOT FOUND: $1"; sleep ${2:-1}; }
# a protected window is black in a screenshot, so of its bytes only the transparency is not zero
light() { $ADB exec-out screencap </dev/null | tr -d '\000' | wc -c; }
fresh; keyed; offline; steps codes 0

if [ ${PART:-1} = 1 ]; then
  # a locked chat with all four viewers over it
  t home 24; sleep 1; t chat 880000001 10; sleep 1.2; t lock 880000001
  before=$(answer state | grep -oE 'windows=[0-9]+'); steps view 2.2; shot hc1
  is "a photo, a photo seen once, an article and a story are over a locked chat" state photo=1 once=1 article=1 story=1 card=1 window=0
  leave; is "leaving the app closes all of them, the card stays secret" state front=0 photo=0 once=0 article=0 story=0 card=1 window=$old
  again; is "the locked chat asks for its code" state cover=1 window=0; pin 1234 2; is "no window of a viewer is left" state cover=0 $before; alive "viewers"
  # a file picker is not leaving
  steps section:1,pick:21 2.5; back; is "a file picker closes neither the hidden section nor the chat" state front=1 section=1 cover=0 window=0
  steps pick:21 2.5; steps clock:301 0; back; is "after 301 seconds in the picker everything is closed" state section=0 cover=1; pin 1234 2
  steps section:1,pick:21 2.5; $ADB shell input keyevent 223 </dev/null; sleep 1.5; is "the screen goes off in the picker: closed at once" state front=0 section=0
  $ADB shell input keyevent 224 </dev/null; sleep .5; $ADB shell wm dismiss-keyguard </dev/null; sleep 1; back; is "and the chat asks again" state cover=1; alive "pickers"
  # the card among the recent apps
  back; is "outside of the chat nothing is secret" state chat=0 cover=0 card=0 window=0; plain=$(light)
  is "the hidden section: the card is secret, screenshots stay possible" section:1,state section=1 card=1 window=0; [ $(light) -gt $((plain / 2)) ] && echo "ok: a screenshot of it is not black" || echo "FAIL a screenshot of it is black"; shot hc2
  leave; is "leaving closes the section before the picture is taken, the card stays secret" state section=0 card=1 window=$old; again; is "back in the chat list it is not secret any more" state card=0 window=0
  t set hide_in_recents 1; is "the setting: always secret, screenshots stay possible" state card=1 window=0; $ADB shell input keyevent 187 </dev/null; sleep 1.5; shot hc3; again
  t set hide_in_recents 0; is "without the setting" state card=0 window=0
  $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/hide_in_recents" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; has "$(texts 30)" "Hide app in recent apps" "it is among the settings"; alive "card"
else
  # three accounts, the second one gets hidden
  t accounts 3 3; start; steps shortcut:1 2; last 'Add ' 1.5; pinned=$(answer icon:1); echo "icon on the home screen:$pinned"
  is "the widgets of a visible account have rows" widgets:1 chats=3 people=2
  is "hidden: they are empty, and the launcher has only hints of the account in use" hide:1,widgets:1,hints:0,hints:1 chats=1 people=1 feed=0 "hints0=compose,did3_880000021" "hints1=compose,did3_880000021"
  case "$pinned" in *=on*) is "its icon is grey" icon:1 icon=off;; *) echo "skip: this launcher took no icon"; back;; esac
  steps watch 2.5; w=$(texts 8); has "$w" "Person 21" "the watch is offered the first account"; has "$w" "Person 23" "and the third"; hasnt "$w" "Person 22" "but not the hidden one"; back; back; alive "launcher and watch"
  steps calls; is "calls to the hidden and to the paused account do not ring; hidden with notifications does" rang hidden=0/0 paused=0/0 shown=1
  [ $old = 1 ] || is "calls to the account in use and to the resumed one ring" rang resumed=1/1 used=1/1
  # the hidden account in use
  steps ask,switch:1; is "opened while the hidden section asks for its code: it asks for its own" state selected=1 cover=1; pin 1234 2
  is "that code opens only the account; in use it rings and makes the card secret" state section=0 cover=0 accounts=1 rings=1 card=1 window=0; is "its people are no hints for the launcher" hints:1 hints1=compose
  leave; is "in the background it does not ring" state selected=1 rings=0; steps clock:30 0; again; is "half a minute away changes nothing" state selected=1 accounts=1
  t home 24; sleep 1; steps view 2.2; leave; steps clock:61 0; again 2; is "after a minute a visible account is open, without viewers" state selected=0 accounts=0 photo=0 once=0 article=0 story=0 cover=0 card=0; shot hc4; alive "a minute away"
  steps open:1,switch:1; t chat 880000001 10; sleep 1.2; leave; $ADB shell su 0 kill -9 $($ADB shell pidof $P </dev/null | tr -d '\r') </dev/null; sleep .5; again 4; is "Android ended the app: no page of the hidden account comes back" state selected=0 accounts=0 chat=0
  steps open:1 0; t page accounts 0; sleep 1.2; last 'More options'; m=$(texts 12); has "$m" Unhide "the menu of the hidden account"; hasnt "$m" "Add to Home screen" "has no shortcut"; back; back; steps open:0 0
  case "$pinned" in *=on*) is "shown again its icon works again" hide:1,hints:0,icon:1 icon=on; steps hide:1 0;; esac
  # logging out
  steps logout:0 2.5; is "after a logout the next account is a visible one" state selected=2 cover=0
  steps logout:2 2.5; is "only the hidden one is left: it asks for its code" state selected=1 cover=1; back; is "Back does not let in" state front=0; again; is "and it still asks" state front=1 cover=1; alive "logout"
fi
echo "HIDDEN3 DONE"
