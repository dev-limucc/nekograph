# A tap on a picture, own fonts, notification icons. Pictures: shots/tp1..tp8.
. "$(dirname "$0")/home_lib.sh"
pic() { $ADB shell input tap 97 $1 </dev/null; sleep ${2:-1.2}; }
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p app.nekograph.beta </dev/null >/dev/null; sleep 2; }
fresh; bash tools/t.sh home 24; sleep 2; pic 618; shot tp1; echo "person: $(texts 8)"; alive "menu of a person"; back
pic 990; shot tp2; echo "group: $(texts 8)"; alive "menu of a group"; back
bash tools/t.sh set touch_user_picture 2; pic 618 1.8; shot tp3; echo "profile: $(texts 8)"; alive "profile"; back
bash tools/t.sh set touch_user_picture 3; bash tools/t.sh font font_normal 2; bash tools/t.sh font font_mono 3
start; bash tools/t.sh home 24; sleep 2; shot tp4; alive "own font in the list"; bash tools/t.sh chat -990003 30; sleep 2; shot tp5; alive "own font in a chat"
page general; shot tp6; tap 'Bold font' 1; shot tp7; echo "fonts: $(texts 6)"; back; tap 'Cat plane' 1; shot tp8; echo "icons: $(texts 8)"; back
bash tools/t.sh font font_normal 0; bash tools/t.sh font font_mono 0; echo "TOUCH DONE"
