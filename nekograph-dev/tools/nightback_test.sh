# The chat list after a page was opened and closed again: does it still follow light and dark? Pictures: shots/nb-<step>.
. "$(dirname "$0")/home_lib.sh"
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; }
is() { # picture, dark|light: the colour of the page beside the title
  python - "shots/$1.png" $2 <<'P'
import sys
from PIL import Image
r, g, b = Image.open(sys.argv[1]).convert('RGB').getpixel((540, 330)); dark = r + g + b < 300
print(('ok: ' if dark == (sys.argv[2] == 'dark') else 'FAIL ') + sys.argv[1][6:-4] + ' is ' + ('dark' if dark else 'light'))
P
}
trap 'night no' EXIT
night no; fresh; bash tools/t.sh home 24 >/dev/null
night yes; sleep 2.5; shot nb-a; is nb-a dark
night no; sleep 2.5; shot nb-b; is nb-b light
bash tools/t.sh page general; sleep 1.7; back; sleep 1
night yes; sleep 2.5; shot nb-c; is nb-c dark
night no; sleep 2.5; shot nb-d; is nb-d light
bash tools/t.sh page general; sleep 1.7; back
night yes; sleep 2.5; shot nb-e; is nb-e dark
sleep 3; shot nb-f; is nb-f dark
night no; sleep 2.5; bash tools/t.sh chat -990003 30; sleep 1.5; back; sleep 1
night yes; sleep 2.5; shot nb-g; is nb-g dark
alive home; echo "NIGHTBACK DONE"
