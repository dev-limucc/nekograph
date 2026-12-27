# Does Telegram's server take this app? A number that cannot exist is sent; the right answer is "Invalid phone number". No code is ever asked for, nobody is written to. Needs the internet.
. "$(dirname "$0")/home_lib.sh"
$ADB shell cmd connectivity airplane-mode disable </dev/null; fresh; sleep 2; tap 'Start Messaging' 2.5; alive "the page for the number"; shot li1
U=$(ui); field() { echo "$U" | grep 'class="android.widget.EditText"' | sed -n "$1p" | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '; }
# in the empty field of the number a delete would go on into the field of the code
into() { set -- $(field $1) "$2" $1; [ $# = 6 ] || { echo "FAIL no field for $1"; return; }; $ADB shell input tap $((($1 + $3) / 2)) $((($2 + $4) / 2)) </dev/null; sleep .6; [ "$6" = 2 ] || for i in 1 2 3 4 5 6; do $ADB shell input keyevent 67 </dev/null; done; $ADB shell input text $5 </dev/null; sleep .8; }
# the first of these words that is on the screen
either() { local n; U=$(ui); for n in "$@"; do [ -n "$(at "$n")" ] && { tap "$n" 1.5; return; }; done; echo "FAIL none of these is there: $*"; }
for i in 1 2 3; do into 1 1; U=$(ui); C=$(echo "$U" | grep 'class="android.widget.EditText"' | sed -n 1p | grep -oE ' text="[^"]*"' | tr -dc '0-9'); [ "$C" = 1 ] && break; echo "the code reads '$C', again"; done
into 2 0000000000; shot li2; echo "typed: $(texts 14)"
either 'Next' 'Done'; shot li3; echo "asked: $(texts 8)"; either 'Yes' 'Done' 'OK'; sleep 2
for i in 1 2 3 4; do T=$(texts 14); case "$T" in *nvalid*|*API_ID*|*FLOOD*|*imeout*) break;; esac; sleep 2; done; shot li4; alive "after the answer"
[[ $T = *nvalid\ phone* || $T = *PHONE_NUMBER_INVALID* ]] && echo "ok: the server knows this app and refuses the number" || echo "FAIL the server said: $T"
echo "LOGIN DONE"
