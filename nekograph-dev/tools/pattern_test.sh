# A pattern for locked chats: set it, a wrong second try, a wrong and a right pattern before a chat; then one for the app. Pictures: shots/pp1..pp8.
. "$(dirname "$0")/home_lib.sh"
draw() {
  B=$(ui | grep -E 'content-desc="Draw your pattern' | grep -oE 'bounds="[^"]*"' | tail -1 | grep -oE '[0-9]+' | tr '\n' ' '); set -- "$B" "$@"; read -r L T R D <<< "$1"; shift
  [ -n "$D" ] || { echo "no drawing field"; return; }
  W=$((R-L)); H=$((D-T)); S=$((W<H?W:H)); C=""; N=0; K=DOWN
  for n in "$@"; do X=$(((L+R)/2+(n%3-1)*S/3)); Y=$(((T+D)/2+(n/3-1)*S/3)); C="$C input motionevent $K $X $Y;"; K=MOVE; done
  $ADB shell "$C input motionevent UP $X $Y" </dev/null; sleep ${WAIT:-.8}
}
pattern() { $ADB shell input tap 1017 209 </dev/null; sleep 1; tap 'Switch to pattern' 1; tap '3 × 3' 1; }
fresh; bash tools/t.sh home 24; sleep 1
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/lock_chats" -p $P >/dev/null </dev/null; sleep 1.8; tap 'Enable Lock Chats' 1.5; pattern; shot pp1; echo "new: $(texts 8)"
draw 0 1 2 5 8; shot pp2; echo "again: $(texts 8)"; WAIT=.3 draw 0 3 6; shot pp3; echo "different: $(texts 8)"; sleep 1; draw 0 1 2 5 8; sleep 1; shot pp4; echo "set: $(texts 14)"; alive "pattern set"
bash tools/t.sh home 24; sleep 1; bash tools/t.sh lock -990003 1; bash tools/t.sh chat -990003 30; sleep 2; shot pp5; echo "asks: $(texts 6)"
WAIT=.3 draw 0 4 8; shot pp6; echo "wrong: $(texts 6)"; sleep 1; draw 0 1 2 5 8; sleep 1; shot pp7; echo "right: $(texts 8)"; alive "chat behind a pattern"
bash tools/t.sh page passcode 0; sleep 1.5; echo "app: $(texts 6)"; pattern; draw 0 1 2; draw 0 1 2; sleep 1.5; shot pp8; echo "app set: $(texts 10)"; alive "app pattern"; echo "PATTERN DONE"
