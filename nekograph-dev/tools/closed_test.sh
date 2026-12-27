# The closed app is started through every other door: a notification, a link, something shared, a shortcut; with "code": the same with a code on the app. After each one it lives, the right page is in front, and Back leads to the list.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
front() { W=1.5 bash tools/t.sh proof last 2 | tr -d '\r' | sed -n 's/^.*NekoTest: front //p' | tail -1; }
open() { $ADB logcat -c -b all </dev/null; $ADB shell am force-stop $P </dev/null; $ADB shell am start -W -n $P/org.telegram.ui.LaunchActivity "$@" </dev/null | grep Error; sleep 3.5; }
# door <what> <what must be in front> <the start>
door() { local what=$1 want=$2 f; shift 2; open "$@"; alive "$what"; f=$(front); [[ $f =~ $want ]] && echo "ok: $what: $f" || echo "FAIL $what: ${f:-no answer}"; }
list() { back; shot cl-back; alive "back from $1"; has "$(chats)" 'Person 2' "Back from $1 leads to the list"; }
# the chats that can be seen; the dump of the screen has no rows of the list
chats() { bash tools/t.sh names | tr -d '\r' | tail -1; }
NOTICE="-a com.tmessages.openchat0.1 --ei currentAccount 0" LINK="-a android.intent.action.VIEW -d" SHARED="-a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT Hello"

fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5; offline; bash tools/t.sh accounts 2 2; start; bash tools/t.sh home 24 >/dev/null; sleep 1.5; alive "ready"
if [ "${1:-}" != code ]; then
door "a message of a person" '^880000001 of 2' $NOTICE --el userId 880000001; shot cl1; list "a person"
door "a message in a group" '^-990003 of 2' $NOTICE --el chatId 990003; list "a group"
door "a link into our settings" ' of [23]$' $LINK tg://settings/neko/privacy; has "$(texts 40)" 'Ghost mode' "the page of the link"; list "the settings"
door "a link to a person" '^880000005 of 2' $LINK 'tg://openmessage?user_id=880000005'
door "a link without a network" ' of [12]$' $LINK 'tg://resolve?domain=telegram'
door "a shared text" ' of 2$' $SHARED; has "$(chats)" 'Person 2' "the chats to choose from"
door "the shortcut New message" ' of 2$' -a new_dialog
echo "CLOSED DONE"; exit; fi

bash tools/t.sh code 1234 1; alive "a code is set"
open $NOTICE --el userId 880000001; alive "a message, the app is locked"; U=$(ui); has "$(echo "$U" | grep -oE '(text|content-desc)="[^"]+"' | cut -d'"' -f2 | cut -c1-60 | tr '\n' ',')" 'Enter your PIN' "the code is asked first"; hasnt "$(echo "$U" | grep -oE 'text="[^"]+"' | tr '\n' ',')" 'Message number' "nothing of the chat can be seen"; shot cl2
pin 1234 3 1296; alive "the right code"; f=$(front); [[ $f = "880000001 of 2" ]] && echo "ok: then the chat opens" || echo "FAIL then the chat opens: $f"; shot cl3; list "the chat behind the code"
echo "CLOSED DONE"
