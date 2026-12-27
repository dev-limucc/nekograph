# LIMIT 240
# Long lists: Timeline and the files of all chats read part by part, one file on the phone behind hundreds that are not; and the page where a group is chosen, used again after "Cancel". Nothing leaves the phone.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- choosing a group"; proof pick 0 40
echo "- Timeline"; proof timeline 0 60
echo "- files of all chats"; bash tools/t.sh media x 130 >/dev/null; sleep 5; proof files2 4 80
echo "PARTS DONE"
