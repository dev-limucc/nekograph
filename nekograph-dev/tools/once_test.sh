# What can be seen once, in a private chat: it opens, can be photographed, closes without a question, is still there and opens again; also when the chat is opened anew and when the server sends it without its file.
# Then both switches off: as in Telegram. Pictures: shots/on0..on3 (photo, video, round video, voice), on4 again, on5 after the server, on6 switched off.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
C=880000002
there() { local r; r=$(W=1.5 bash tools/t.sh once $C | sed 's/^.*NekoTest: //' | grep -v '^once$'); [ "$(echo "$r" | grep -o ' here' | wc -l)" = 8 ] && echo "ok: $1, all here" || echo "FAIL $1: $r"; }
kinds; bash tools/t.sh home 24; sleep 1; bash tools/t.sh set keep_view_once 1; filled 2; alive opened; there "before"
i=0; for what in photo video "round video" voice; do touch_kind $i 1; seen on$i "$what"; alive "$what"; back; i=$((i + 1)); done
sleep 5; there "seen"; touch_kind 0 1; seen on4 "photo, again"; back; back
bash tools/t.sh reopen $C; sleep 1.5; there "chat opened again"
bash tools/t.sh emptied $C 1; bash tools/t.sh emptied $C 0; back; bash tools/t.sh reopen $C; sleep 1.5; there "the server has emptied them"; touch_kind 0 1; seen on5 "photo, after that"; alive "emptied"; back; back
bash tools/t.sh set keep_view_once 0; bash tools/t.sh set protected_saving 0; filled 2; touch_kind 0 1; shot on6; [ $(stat -c %s shots/on6.png) -lt 60000 ] && echo "ok: switched off, black" || echo "FAIL switched off, not black"; back; sleep 1
has "$(W=1.5 bash tools/t.sh once $C | tr '\n' ' ')" "stored: photo gone" "switched off, the photo goes"
echo "ONCE DONE"
