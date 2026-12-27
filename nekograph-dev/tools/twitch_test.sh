# LIMIT 120
# The buttons at the end of the message field rest when nobody touches them, with glass and without: once a drop ran out of the camera button again and again.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null; offline
for glass in 1 0; do
  bash tools/t.sh set material_glass $glass >/dev/null; start; bash tools/t.sh home 24 >/dev/null; bash tools/t.sh chat 880000001 6 >/dev/null; sleep 2
  echo "- material glass $glass"; proof melt 0 40; shot twitch-$glass >/dev/null; alive "a chat, glass $glass"
done
echo "TWITCH DONE"
