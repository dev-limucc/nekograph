# The map without Google on Telegram's own pages: the map on the screen itself is asked where it looks, which pins it draws, how its picture is and which servers it went to. Needs the internet.
# Part 1: pages left while their map loads; a received place by day, from above, by night, moved by fingers. Part 2 (maps2): the place page of the attach menu, my own place, a live place.
# Pictures: shots/mp1 day, mp2 satellite, mp3 hybrid, mp4 night, mp5 attach menu, mp6 a received place and mine, mp7 a live place and mine.
. "$(dirname "$0")/home_lib.sh"
trap 'night no' EXIT
t() { bash tools/t.sh map "$@" | tr -d '\r' | sed 's/^.*NekoTest: //'; }
tests() { W=$2 t $1 | grep -E '^(ok|FAIL)' || echo "FAIL $1: no answer"; }
like() { [[ $S =~ $1 ]] && echo "ok: $2" || echo "FAIL $2: $S"; }
# map <how> <what> [tries]: waits until the map has come to rest like that; S = what it said last. like: the same for this answer
map() { local i before=; for i in $(seq ${3:-8}); do alive "$2"; S=$(W=.4 t); [[ $S =~ $1 && $S = "$before" ]] && break; before=$S; done; like "$1" "$2"; }
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; }
here() { $ADB emu geo fix $2 $1 </dev/null >/dev/null; }
press() { $ADB shell input tap $1 $2 </dev/null; sleep ${3:-.8}; }
# from the middle of the map down
drag() { local x y; read -r x y <<<"$(echo "$S" | sed -nE 's/.* at=([0-9]+),([0-9]+) .*/\1 \2/p')"; $ADB shell input swipe $x $y $x $((y + $1)) 600 </dev/null; }
# the picture in the bubble of a place
bubble() { echo 500 $(at "$1" | cut -d' ' -f2); }
chat() { t places >/dev/null; bash tools/t.sh reopen -990003 >/dev/null; sleep 2; alive "a chat with places"; }
DAY='colours=[0-9]{2,} light=(1[6-9]|2[0-9])[0-9] ' NIGHT='colours=[0-9]{2,} light=[0-9]{1,2} '

fresh; for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION CAMERA; do $ADB shell pm grant $P android.permission.$p </dev/null; done
night no; here 41.301 69.201; bash tools/t.sh home 24 >/dev/null; sleep 1
if [ ${PART:-1} = 1 ]; then
  chat; tests logic 2; tests quick 17
  U=$(ui); press $(bubble Location) 0
  map "style=liberty loaded=true zoom=16.0 centre=41\.3000,69\.2000 drawn=[12] rings=0 $DAY" "a received place by day, its pin on it" 14; shot mp1
  like 'off=[0-2] ' "it is in the middle of what the buttons and the list leave free"; like 'OpenStreetMap, OpenFreeMap ' "those who made the map are named"
  U=$(ui); MORE=$(at 'More options'); press $MORE; U=$(ui); FROM_ABOVE=$(at Satellite) NAMES=$(at Hybrid) STREETS=$(at 'Map"')
  press $FROM_ABOVE 0; map 'style=satellite loaded=true zoom=16.0 centre=41\.3000,69\.2000 drawn=[12] rings=0 colours=[0-9]{2,} .*Esri ' "satellite: the same place, its pin, other makers"; shot mp2
  press $MORE; press $NAMES 0; map 'style=hybrid loaded=true zoom=16.0 centre=41\.3000,69\.2000 drawn=[12] rings=0 colours=[0-9]{2,} .*Esri ' "hybrid"; shot mp3
  press $MORE; press $STREETS 0; night yes; map "style=dark loaded=true zoom=16.0 centre=41\.3000,69\.2000 drawn=[12] rings=0 $NIGHT" "it becomes night while the page is open"; shot mp4
  drag 300; map 'zoom=16.0 centre=41\.301[0-9],69\.(1999|2000|2001) ' "a finger moves the map and does not zoom"
  t twice >/dev/null; map 'zoom=17.0 centre=41\.301[0-9],69\.(1999|2000|2001) ' "two taps zoom in, the middle stays"
  tests flick 1.5; back; S=$(t); like 'none, threads 0' "left, and nothing goes on drawing"; alive "a received place"
  S=$(t asked); like "asked \[server.arcgisonline.com, tiles.openfreemap.org\], Google started: false" "nobody but the two servers of the map was asked"; like 'kept [1-9]' "what was loaded is in the folder that Android may empty"
else
  night yes; chat; U=$(ui); PLACE=$(bubble Location) LIVE=$(bubble '[^"]*Live Location')
  A=$(at 'Attach media'); [ -n "$A" ] || { shot mp0; echo "FAIL no chat to attach something to: $(echo "$U" | grep -oE '(text|content-desc)="[^"]+"' | tail -9 | tr '\n' ' ')"; exit 1; }; press $A; U=$(ui); press $(at Location) 0
  map "style=dark loaded=true zoom=16.0 centre=41\.3010,69\.2010 drawn=1 rings=1 $NIGHT.*pins=41\.3010,69\.2010$" "the attach menu by night: my own place with its circle" 14; shot mp5; like 'sends=41\.3010,69\.2010 ' "and that is what would be sent"
  here 41.302 69.203; map 'zoom=16.0 centre=41\.3020,69\.2030 drawn=1 rings=1 .*pins=41\.3020,69\.2030$' "I go on, and the map goes with me"
  drag 200; map 'zoom=16.0 centre=41\.30(29|3[0-9]),69\.20(29|30|31) ' "a finger chooses another place"; [[ $S =~ centre=([^ ]+) ]]; like "sends=${BASH_REMATCH[1]} " "and that is what would be sent"
  tests caught 1.5; S=$(t); [[ $S =~ centre=([^ ]+) ]]; like "sends=${BASH_REMATCH[1]} " "and where it stopped is what would be sent"
  night no; map "style=liberty loaded=true .*$DAY" "it becomes day while the page is open"
  back; S=$(t); like 'none, threads 0' "left, and nothing goes on drawing"
  press $PLACE 0; map 'zoom=16.0 centre=41\.3000,69\.2000 drawn=2 .*pins=41\.3000,69\.2000 41\.3020,69\.2030$' "a received place, and mine beside it"; shot mp6
  here 41.301 69.202; map 'zoom=16.0 centre=41\.3000,69\.2000 drawn=2 .*pins=41\.3000,69\.2000 41\.3010,69\.2020$' "I go on, and only my pin goes with me"
  leave; $ADB shell am start -n $P/org.telegram.messenger.DefaultIcon </dev/null >/dev/null; sleep 1
  map "centre=41\.3000,69\.2000 drawn=2 rings=0 $DAY" "still drawn after the app was in the background"
  tap 'My location' 0; map 'zoom=16.0 centre=41\.3010,69\.2020 ' "the button for my own place goes there"; back
  press $LIVE 0; map 'zoom=16.0 centre=41\.3100,69\.2100 drawn=2 .*pins=41\.3100,69\.2100 41\.3100,69\.2100' "a live place: who it is, and where they look"
  tap 'Show All' 0; map 'zoom=1[45]\.[0-9] centre=41\.3055,69\.2060 drawn=3 ' "Show All: both of us are in the picture"; shot mp7; back; alive "a live place"
  S=$(t asked); like "asked \[tiles.openfreemap.org\], Google started: false" "nobody but the server of the streets was asked"
fi
echo "MAPS DONE"
