# LIMIT 200
# The chat list, what was repaired last, with made-up people: tabs that are put in order, numbers of deleted folders, "Mark all as read" for chats that only the database knows,
# the title without tabs and under the note of the connection, order and numbers of categories, sun and moon, the preview of a chat, pictures and pins.
# About 60 seconds. chatlist3_test.sh <what> <n> runs one part: tabs3 0 to 2, list3 0 to 3. The last one leaves an owner in the account: it is the last one.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null; sleep 2; alive "chat list"
if [ $# -gt 0 ]; then proof $1 ${2:-0}; else for p in "tabs3 0" "tabs3 1" "tabs3 2" "list3 0" "list3 1" "list3 2" "list3 3"; do echo "- $p"; proof $p; done; fi
echo "CHATLIST3 DONE"
