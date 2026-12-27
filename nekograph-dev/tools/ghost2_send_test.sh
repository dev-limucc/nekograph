# Questions before sending, second round: the record button held for a moment and for longer, a locked voice among planned messages, a greeting sticker, "View pack", a GIF; a large gallery video as a round one. Nothing leaves the phone. Picture: shots/gs1.
. "$(dirname "$0")/home_lib.sh"
# one proof inside the app with its claims, ok or FAIL, and what this phone cannot show
proof() { local l i; bash tools/t.sh proof $1 >/dev/null; for i in $(seq 60); do l=$($ADB logcat -d -s NekoTest </dev/null | tr -d '\r' | sed -n "/ proof $1 0/,\$p"); echo "$l" | grep -q "$1 finished" && break; sleep 1; done
  echo "$l" | grep -oE '(ok: |FAIL |left out: ).*'; echo "$l" | grep -q "$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"; }
chat() { bash tools/t.sh chat $1 12 >/dev/null; sleep 1.8; }

fresh; for p in RECORD_AUDIO CAMERA; do $ADB shell pm grant $P android.permission.$p </dev/null; done
bash tools/t.sh home 24 >/dev/null; sleep 1.5
echo "- the record button"; chat -990003; proof hold; back
echo "- a planned voice"; chat -990007; proof planned; shot gs1; back; back
echo "- an empty chat"; proof greet; back
echo "- a gallery video as a round one"; chat -990011; proof lines
echo "GHOST2 SEND DONE"
