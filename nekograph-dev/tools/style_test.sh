# Bubble shapes and ticks: both pages, a choice by tap, then the chat and the chat list. Pictures: shots/r1..r9.
. "$(dirname "$0")/home_lib.sh"
chat() { bash tools/t.sh set bubble_style $1; bash tools/t.sh set tick_style $2; bash tools/t.sh home; bash tools/t.sh chat 880000001 30; sleep 1.5; alive "chat $1 $2"; shot $3; }
fresh; bash tools/t.sh home; bash tools/t.sh page bubbles; sleep 1.5; shot r1; alive bubbles
$ADB shell input swipe 540 1900 540 700 400 </dev/null; sleep 1; shot r2
tap 'Square' .8; bash tools/t.sh get bubble_style; shot r3; alive "square"; back
bash tools/t.sh page ticks; sleep 1.2; tap 'Hearts' .8; bash tools/t.sh get tick_style; shot r4; alive ticks; back; shot r5
chat 7 2 r6; chat 6 8 r7; chat 4 11 r8; chat 13 3 r9
bash tools/t.sh set bubble_style 0; bash tools/t.sh set tick_style 0; echo "STYLE DONE"
