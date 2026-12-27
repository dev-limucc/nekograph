# All kinds of files of a protected chat with a text behind each are sent as new messages. The uploads end in the opposite order, the requests must still leave in the order of the chat.
# The phone is offline all the time, nothing is sent. Then the same as an album.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
trap 'net enable' EXIT
kinds; bash tools/t.sh home 24; sleep 1; filled 0; back; net disable; sleep 1
order() {
  echo "-- $1"; filled 0; W=5 bash tools/t.sh copies $3 $2; alive "$1: copies"
  echo "waiting: $(waiting $3)"; bash tools/t.sh queue; server; alive "$1: uploaded"
  sent=$(requests); [ "$sent" = "$4" ] && echo "ok: order $sent" || echo "FAIL order $sent, expected: $4"
  back
}
order "one by one" 0 880000002 "$(printf 'Media Message %.0s' 1 2 3 4 5 6 7 8)"
order "album" 1 880000005 "MultiMedia Media Media Media Media MultiMedia Message "
echo "COPIES DONE"
