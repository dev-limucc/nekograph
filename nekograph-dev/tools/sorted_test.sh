# Filter of a member list, mentions with an ID and from the contacts. Not logged in, so nothing leaves the phone. Pictures: shots/so1..so7.
. "$(dirname "$0")/home_lib.sh"
kind() { tap 'Filter members' 1; tap "$1\\\"" 1.5; echo "$1: $(ui | grep -oE 'text="(Person|Robot) [0-9]+"' | cut -d'"' -f2 | tr '\n' ',')"; alive "$1"; }
field() { ui | grep 'EditText' | grep -oE ' text="[^"]*"' | tail -1 | cut -c1-80; }
fresh; bash tools/t.sh people members 24; sleep 2; shot so1; tap 'Filter members' 1; shot so2; echo "kinds: $(texts 12)"; back; sleep .5
kind Administrators; shot so3; kind Bots; kind 'Deleted accounts'; shot so4; kind All
hold 'Person 4"'; tap 'Select all' 1; echo "all: $(texts 3)"; back; back; sleep 1
bash tools/t.sh home 24; bash tools/t.sh people contacts 12; sleep 1; back; bash tools/t.sh chat 880000001 30; sleep 1.5
U=$(ui); $ADB shell input tap $(at 'Message"') </dev/null; sleep 1; $ADB shell input keycombination 113 29 </dev/null; $ADB shell input text hellofriend </dev/null; sleep .8
entry() { $ADB shell input swipe 200 1430 200 1430 700 </dev/null; sleep 1; $ADB shell input tap 820 1322 </dev/null; sleep .9; $ADB shell input swipe 640 1150 640 300 300 </dev/null; sleep .8; $ADB shell input tap 600 $1 </dev/null; sleep 1.2; }
entry 865; shot so5; echo "asks: $(texts 6)"; alive "mention dialog"
$ADB shell input text 3_zz </dev/null; tap 'OK\"' .8; echo "refused: $(texts 6)"; tap 'Myself' 1; alive "mention of me"; echo "field $(field)"
entry 976; shot so6; echo "contacts: $(texts 6)"; tap 'Person 3' 1; shot so7; alive "mention from contacts"; echo "field $(field)"; echo "SORTED DONE"
