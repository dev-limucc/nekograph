# LIMIT 300
# Hidden and locked chats, second round, the rest: as whom one writes and joins calls, payments, saved messages, viewers of a story, quick links, the names in calls and in the player,
# what is begun in a chat and what lies over the pages when the section closes. The steps are in HiddenMoreTest. Then what opens beside the pages, and the small window of Android (AwayTest).
# Made-up people, without a login and a network, so nothing is ever sent.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
log() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r'; }
t() { bash tools/t.sh "$@" >/dev/null; }
# does a step and waits for its end; a page that never gets right takes ten seconds
step() {
  local i; W=.2 bash tools/t.sh hiding $1 >/dev/null
  for i in $(seq 100); do alive "$1"; log | grep -q "$1 is through" && break; sleep .3; done
  log | grep -oE '(ok:|FAIL).*'; [ $i -lt 100 ] || echo "FAIL $1 does not end"
}
# the steps of AwayTest answer at once
away() { W=.2 bash tools/t.sh away "$1"; }
steps() { away "$1" >/dev/null; sleep .5; }
# is <what> <steps> <wanted>...: every wanted pair is in the answer of the steps
is() { local what=$1 s w; s=$(away "$2" | grep 'away:' | tail -1 | sed 's/.*away://'); shift 2; for w in "$@"; do case "$s " in *" $w "*) ;; *) echo "FAIL $what: no $w in$s"; return;; esac; done; echo "ok: $what"; }

fresh; $ADB logcat -G 8M </dev/null; offline; t home 24; sleep 1.5
for s in begin senders money saved links rings panel windows; do step $s; done

steps codes; t lock 880000001; sleep .5
is "the window of a call or a mini app of a locked chat asks for its code first" hold:1,state held=0 cover=1
back; is "Back does not open it" hold:0,state held=0 cover=0
steps hold:1; pin 1234 2; is "with the code it opens" hold:0,state held=1 cover=0

exceptions=top=NotificationsCustomSettingsActivity
is "a page over the list of the open section" section:1,page:1,state section=1 cover=0 $exceptions
case "$(away small)" in
  *small=1*)
    sleep 1.5; is "the small window of Android counts as leaving, so the section is closed" state section=0
    $ADB shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null 2>&1; sleep 1.5
    is "and the page asks for its code when the app is whole again" state front=1 section=0 cover=1 $exceptions
    back; is "Back leads to the list, which asks nothing" state cover=0 section=0 top=DialogsActivity;;
  *) echo "skip: this phone has no small window";;
esac
alive "more of hidden chats"; echo "HIDDEN5C DONE"
