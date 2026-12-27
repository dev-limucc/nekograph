# For the tests of restricted chats. Source it after home_lib.sh.
C=-990003
media() { fresh; $ADB shell mkdir -p /sdcard/Android/data/$P/files </dev/null; for f in qr.jpg clip.mp4; do MSYS_NO_PATHCONV=1 $ADB push C:/dev/tg-next/test-media/$f /sdcard/Android/data/$P/files/$f </dev/null >/dev/null 2>&1; done; }
waiting() { bash tools/t.sh waiting ${1:-0} | sed 's/^.*NekoTest: waiting//'; }
count() { echo "$1" | grep -o '\[' | wc -l; }
# plays the server: all uploads, or so many, are done
server() { local i r=; bash tools/t.sh uploaded 0 ${1:-0} >/dev/null; for i in $(seq 24); do r=$($ADB logcat -d -s NekoTest:V </dev/null | grep -a 'NekoTest: uploaded' | sed 's/^.*NekoTest: //'); [ -n "$r" ] && break; sleep .5; done; echo "${r:-FAIL no answer}"; }
# what was sent since the last call, by the names of the requests: "Media Message "
requests() { local r; r=$(bash tools/t.sh sends x 0 | sed -n 's/^.*NekoTest: sends *//p' | tr -d '\r'); [ -z "$r" ] || echo "${r% } "; }
net() { $ADB shell "svc wifi $1; svc data $1" </dev/null; }
# opens one of the eight kinds with a finger: photo 0, video 1, round video 2, voice 3
touch_kind() { local p; p=$(W=2 bash tools/t.sh where 0 $1 | grep -oE 'at [0-9]+ [0-9]+' | cut -c4-); [ -n "$p" ] && $ADB shell input tap $p </dev/null || echo "FAIL $1 is not on the screen"; sleep ${2:-1.5}; }
# the first chat of the sheet, then Send
pick() { $ADB shell input tap 500 1727 </dev/null; sleep .8; shot ${1:-prs}; U=$(ui); set -- $(at 'Share in|Send"'); [ -n "${1:-}" ] && $ADB shell input tap 1003 $2 </dev/null || echo "NOT FOUND: Send"; sleep 1.5; }
# opens the chat until its messages are there: the first time it waits for a server
show() { bash tools/t.sh protect $C $1; local i; for i in 1 2 3; do sleep 1.5; ui | grep -q 'Protected text 8' && return; back; bash tools/t.sh protect $C $1; done; echo "no messages"; }
kinds() { fresh; $ADB shell mkdir -p /sdcard/Android/data/$P/files </dev/null; MSYS_NO_PATHCONV=1 $ADB push C:/dev/tg-next/test-media/kinds/. /sdcard/Android/data/$P/files/ </dev/null 2>&1 | tail -1 | cut -c1-80; }
# opens the chat with one message of every kind until they are there: the first time it waits for a server
filled() { local i; for i in 1 2 3 4; do bash tools/t.sh kinds $C $1; sleep 1.5; bash tools/t.sh save 0 0 | grep -q 'not in the chat' || return 0; back; done; echo "FAIL no messages"; }
# a picture of the screen that is black where the app forbids photographs
seen() { shot $1; local n; n=$(stat -c %s shots/$1.png); [ $n -gt ${3:-60000} ] && echo "ok: $2 can be photographed ($((n / 1024)) KB)" || echo "FAIL $2 is black ($((n / 1024)) KB)"; }
