# The painting button, its four tools, drawing, both ways out. Nothing is sent (not logged in). Pictures: shots/n1..n9.
. "$(dirname "$0")/home_lib.sh"
q() { $ADB shell input tap $1 $2 </dev/null; sleep ${3:-1.2}; }
draw() { $ADB shell input swipe 300 900 800 1400 400 </dev/null; sleep .8; }
fresh; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive chat; shot n1
tap 'Painting' 3; shot n2; alive canvas; echo "canvas: $(texts 14)"
tap 'Shape' 1; shot n3; echo "shape: $(texts 8)"; tap '4:3' 2.5; shot n4; alive "4:3"
tap 'Background' 1; echo "ground: $(texts 8)"; tap 'Select color' 1.5; q 700 1700 .6; back; sleep 1
tap 'Background' 1; tap 'Select gradient' 1.5; shot n9; alive gradient; tap 'Turn the colours' .8; tap 'Set' 1.2; draw; shot n5; alive "gradient and a line"
tap 'Send as sticker' .6; back; sleep 1; echo "back asks: $(texts 6)"; tap 'Cancel' 1
$ADB shell input tap 985 2284 </dev/null; sleep 2; shot n6; alive "done"; echo "viewer: $(texts 12)"
q 985 2269 1.8; shot n7; echo "where to: $(texts 6)"; tap 'Send to several chats' 2; shot n8; alive "chats"; echo "PAINT DONE"
