# LIMIT 300
# A recording has the colors that Telegraph's theme files give it: the big circle and the strip of the recorded voice, measured in the picture. The theme changes while the chat is open.
# Pictures: shots/rec-<number of the theme>-<rest|on|strip>.png. usage: record_test.sh [number]...
. "$(dirname "$0")/home_lib.sh"
$ADB shell cmd uimode night no </dev/null >/dev/null
fresh; $ADB shell pm grant $P android.permission.RECORD_AUDIO </dev/null; bash tools/t.sh home 24 >/dev/null; sleep 1.5; bash tools/t.sh chat 880000001 12 >/dev/null; sleep 2
# the color most of the pixels of a place have
most() { python -X utf8 -c "
import sys; from collections import Counter; from PIL import Image
n, *box = sys.argv[1:]; i = Image.open('shots/%s.png' % n).convert('RGB').crop([int(x) for x in box]); print('%02X%02X%02X' % Counter(i.getdata()).most_common(1)[0][0])" "$@"; }
near() { # what expected got
  python -c "import sys; a, b = (bytes.fromhex(x) for x in sys.argv[1:]); sys.exit(max(abs(x - y) for x, y in zip(a, b)) > 6)" "$2" "$3" && echo "ok: $1 $3" || echo "FAIL $1: $3 instead of $2"; }
U=$(ui); p=$(at 'Record voice message'); [ -n "$p" ] || { echo "FAIL no microphone: $(texts 12)"; exit 1; }
X=${p% *} Y=${p#* }
#    number name circle strip
while read n name circle strip; do
  case " ${*:-$n} " in *" $n "*) ;; *) continue;; esac
  [ $n = m ] || bash tools/t.sh proof themes $((100 + n)) | grep -E 'FAIL|CRASHED|NOT RUNNING'; sleep .5; shot rec-$n-rest >/dev/null
  $ADB shell input swipe $X $Y $X $((Y - 500)) 1500 </dev/null; sleep 1; shot rec-$n-on >/dev/null
  tap 'Pause' 1.4; shot rec-$n-strip >/dev/null
  if [ $n = m ]; then echo "$name: circle $(most rec-$n-on $((X - 90)) $((Y - 40)) $((X - 50)) $((Y + 40))), strip $(most rec-$n-strip 250 $((Y - 45)) 850 $((Y + 45)))"
  else near "$name, the circle" $circle $(most rec-$n-on $((X - 90)) $((Y - 40)) $((X - 50)) $((Y + 40))); near "$name, the strip" $strip $(most rec-$n-strip 250 $((Y - 45)) 850 $((Y + 45))); fi
  tap 'Delete' 1.2; U=$(ui); [ -n "$(at 'Record voice message')" ] || { echo "FAIL $name, the recording is not gone: $(texts 8)"; back; }
done <<'LIST'
m Material - -
0 Telegraph 4CAF50 4CAF50
8 Red F44235 F44235
18 Yellow FFEB3B FFEB3B
7 Light 677493 677493
25 iOS 168DFE 168DFE
26 WhatsApp 00897B 075E54
6 Graphite 74A8E9 7BA8E7
LIST
alive "recorded in every theme"; crash; echo "RECORD DONE"
