# Nothing may draw while nobody touches the phone: frames in four seconds on the main screens. A cursor blinks twice in a second, anything more moves for ever and empties the battery.
. "$(dirname "$0")/home_lib.sh"
rest() { sleep ${2:-3}; $ADB shell dumpsys gfxinfo $P reset </dev/null >/dev/null; sleep 4; local n; n=$($ADB shell dumpsys gfxinfo $P </dev/null | grep -a 'Total frames rendered' | head -1 | grep -oE '[0-9]+'); [ "${n:-99}" -le 10 ] && echo "ok: $1 rests ($n frames)" || echo "FAIL $1 draws all the time: ${n:-?} frames"; alive "$1"; }
fresh; bash tools/t.sh home 24; rest "chat list"; bash tools/t.sh chat 880000001 60; rest "chat"; back; bash tools/t.sh page neko; rest "settings"; back
bash tools/t.sh files 0 12; bash tools/t.sh page qpage; rest "download queue"; back; bash tools/t.sh glass; rest "controls"; back; bash tools/t.sh page passcode; rest "code page"
echo "REST DONE"
