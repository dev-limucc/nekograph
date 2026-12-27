# Statistics of a chat and the monthly recap, with made-up messages whose numbers are known. Nothing is sent, nobody answers.
# Pictures: shots/st1..st4 the chat from top to bottom, st5 a chat of 100 000 messages, sr1, sr2 the recap without the locked chat, sr3 the month before.
. "$(dirname "$0")/home_lib.sh"
do_() { W=${W:-.6} bash tools/t.sh "$@" >/dev/null; }
stats() { local r; r=$(bash tools/t.sh stats "$@" | sed 's/^.*NekoTest: //' | grep -E '^(ok|FAIL)'); echo "${r:-FAIL $1: no answer}"; }
# everything on a page, $2 screens long
whole() { local i; T=; for i in $(seq $2); do shot $1$i; T="$T$(texts 60)"; [ $i = $2 ] || { $ADB shell input swipe 540 1850 540 650 600 </dev/null; sleep .6; }; done; }
fresh; do_ home 24; sleep .5; has "$(bash tools/t.sh zones)" 'recap |' "the last entry of the main menu"
echo "-- counting"; stats logic; alive "counting"

echo "-- a chat"; do_ set keep_deleted 1; do_ stats chat; do_ reopen -990003; sleep 1
tap 'More options' 1; U=$(ui); [ -n "$(at 'Statistics\"')" ] || $ADB shell input swipe 800 1900 800 1000 300 </dev/null; tap 'Statistics\"' 1.5; alive "statistics"
tap 'Count everything' 1.2; has "$(texts 6)" 'Loading...' "Telegram is asked, with a way out"; tap 'Cancel\"' 1; alive "stopped"; whole st 4
has "$T" 'Messages&#10;10,' "ten messages: no service line, not the deleted one"; has "$T" 'You&#10;2 · 20%,' "my part"; has "$T" 'Others&#10;8 · 80%,' "the part of others"
has "$T" 'Counted since&#10;November 3, 2025,' "since when"; has "$T" 'Older messages are not on this phone. Parts in between' "what is missing"
has "$T" ', 7 messages,' "busiest hour"; has "$T" 'Monday, 6 messages,' "busiest weekday"; has "$T" 'November 3, 2025, 6 messages,' "busiest day"; has "$T" 'Most used emoji,' "emojis"
has "$T" 'Person 1, 4 messages,' "who wrote most"; has "$T" 'Test group 3, 1 message,' "an anonymous admin"; has "$T" 'Test channel 4, 1 message,' "a channel"; has "$T" 'Photos&#10;77,' "media, counted by Telegram"

echo "-- 100 000 messages"; W=9 stats many 100000; do_ reopen -990007; sleep .8; do_ stats open; sleep 2; shot st5; T=$(texts 40); alive "100 000"
has "$T" 'Messages&#10;100,000,' "all on the page"; has "$T" 'First message&#10;November 1, 2025,' "the first message"; has "$T" 'Every message of this chat was counted' "nothing is missing"; hasnt "$T" 'Count everything' "nothing to ask Telegram for"

echo "-- recap"; do_ stats month; do_ code 1234; do_ stats recap; sleep 1; tap 'Complete from Telegram' 1.2; has "$(texts 6)" '1 of 1 chats' "only the chat that is not complete"; tap 'Cancel\"' 1
has "$(texts 40)" 'Messages sent&#10;60,' "with the chat that will be locked"; do_ reopen 880000005; sleep .8; do_ stats open; sleep .8; do_ lock 880000005
leave; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null; sleep 1.5; has "$(texts 40)" 'Locked chat' "the statistics of a locked chat ask for its code"
back; whole sr 2; alive "recap"
has "$T" 'Messages sent&#10;10,' "without the locked chat, a bot, a channel and what others wrote in a group"; has "$T" 'Received in private chats&#10;6,' "received"; has "$T" 'People you chatted with&#10;3,' "people"
has "$T" 'Person 6,4,2,Person 1,8,1,Person 2,2,3,' "podium"; has "$T" 'Not complete on this phone: 1 chat.' "what is missing"; has "$T" ', 7 messages,' "busiest hour"
tap 'Month before' 1.2; shot sr3; has "$(texts 40)" 'Messages sent&#10;1,' "the month before"; alive "month before"; echo "STATS DONE"
