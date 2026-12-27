# LIMIT 300
# Leaving the app with a page open and coming back: a page that is of no chat itself belongs to the place where it was opened, the hidden section or a locked chat. The steps are in AwayTest.
# Made-up people, without a network, so nothing is ever sent.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell pm clear $P </dev/null >/dev/null; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
t() { bash tools/t.sh "$@" >/dev/null; }
# the steps answer at once
away() { W=.2 bash tools/t.sh away "$1"; }
steps() { away "$1" >/dev/null; sleep .5; }
# is <what> <steps> <wanted>...: every wanted pair is in the answer of the steps
is() { local what=$1 s w; s=$(away "$2" | grep 'away:' | tail -1 | sed 's/.*away://'); shift 2; for w in "$@"; do case "$s " in *" $w "*) ;; *) echo "FAIL $what: no $w in$s"; return;; esac; done; echo "ok: $what"; }
# to the home screen and back into the app
trip() { leave; $ADB shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null 2>&1; sleep 1.5; }
fresh; offline; t home 24; sleep 1

# the settings of the hidden section are open since before there was a code
t page hidden 0; sleep 1
is "the page for a new code opens without a question over the settings" codes,page:3,state cover=0 top=SetupPage
trip; is "after leaving nobody can set a new code without the old one" state cover=1 top=SetupPage
back; is "Back leaves that page and the settings under it" state cover=0 top=DialogsActivity

list="cover=0 section=0 top=DialogsActivity" exceptions=top=NotificationsCustomSettingsActivity
is "a page over the list of the open section asks nothing" section:1,page:1,state section=1 cover=0 $exceptions
trip; is "after leaving it asks for the code of the section" state section=0 cover=1 $exceptions
back; is "Back leads to the list, which asks nothing" state $list
steps section:1,page:1; trip; pin 1234 2; is "with the code the page and the section are open again" state section=1 cover=0 $exceptions
back; is "a search in the section, with a chat selected" find,state section=1 search=1 picked=1
trip; is "after leaving there is no search and nothing is selected" state $list search=0 picked=0
steps page:1; trip; is "a page that was opened while the section was closed asks nothing" state cover=0 $exceptions; back; alive "the section"

t chat 880000001 10; sleep 1.2; t lock 880000001; steps page:1
trip; is "a page over a locked chat asks for the code of the chat" state cover=1 $exceptions
pin 1234 2; back; is "and the chat under it does not ask again" state cover=0 top=ChatActivity
steps page:2; trip; is "a page of ours over it does so too" state cover=1 top=FilesPage
back; is "Back leaves it and the chat under it at once" state $list
is "an AI chat with a text of a locked chat asks for the code of that chat" page:4,state cover=1 top=AiChatPage
back; is "and Back leads to the list" state $list
alive "locked chats"; echo "HIDDEN5B DONE"
