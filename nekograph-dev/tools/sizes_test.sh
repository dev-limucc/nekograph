# Sizes of photos and text, tab bar at the bottom, extra icon, Special forward. Pictures: shots/sz1..sz7.
. "$(dirname "$0")/home_lib.sh"
list() { start; bash tools/t.sh home 24; sleep 2; }
put() { bash tools/t.sh set $1 $2; }
fresh; bash tools/t.sh home 24; sleep 2; shot sz1; alive "usual sizes"
put tabs_place 1; put list_avatar_radius 12; put list_avatar_size 44; put list_avatar_margin 16
list; shot sz2; alive "tabs at the bottom, small photos"; $ADB shell input swipe 540 1700 540 700 300 </dev/null; sleep 1; shot sz3; alive "scrolled"
put chat_avatar_radius 8; put chat_avatar_size 30; put chat_avatar_margin 10; put chat_input_size 24
bash tools/t.sh chat -990003 30; sleep 2; shot sz4; alive "chat with small photos"
msg '[^"]*Short 30' 1; shot sz5; echo "menu: $(texts 24)"; alive "message menu"; back
for k in tabs_place=0 list_avatar_radius=28 list_avatar_size=52 list_avatar_margin=11 chat_avatar_radius=21 chat_avatar_size=42 chat_avatar_margin=6 chat_input_size=18; do put ${k%=*} ${k#*=}; done
list; bash tools/t.sh chat -990003 30; sleep 2; shot sz6; alive "usual sizes again"; echo "SIZES DONE"
