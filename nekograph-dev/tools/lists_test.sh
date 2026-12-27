# Favorites, Timeline and Hashtags+ with made-up messages. Pictures: shots/g1..g8.
. "$(dirname "$0")/home_lib.sh"
posts() { local t="$(ui)"; echo "timeline $1: own $(grep -oE 'Mine: ' <<<"$t" | wc -l), other $(grep -oE '(text|content-desc)="[^"]*(Message|Short) [0-9]+' <<<"$t" | grep -vc Mine)"; }
fresh; bash tools/t.sh home; sleep 2
bash tools/t.sh chat 880000001 30; sleep 4; bash tools/t.sh stars x 4; sleep 1.2
tap 'More options' 1; tap 'Favorite messages' 1.8; shot g1; alive "favorites of the chat"; echo "favorites: $(texts 12)"
bash tools/t.sh page favorites; sleep 1.5; shot g2; alive "chats with favorites"; echo "chats: $(texts 8)"
tap 'Show all messages' 1.8; shot g3; alive "all favorites"; back
bash tools/t.sh posts x 6; bash tools/t.sh page timeline; sleep 2; shot g4; alive timeline; posts all
tap 'Default Type Of Channels' 1; shot g5; tap 'Your channels' 1.5; shot g6; alive "own channels"; posts own
bash tools/t.sh page hashtags; sleep 1.2; tap 'Add' 1; $ADB shell input text neko </dev/null; sleep .4; tap 'Add"' 1; shot g7; alive hashtags; echo "hashtags: $(texts 6)"
tap '#neko' 1.5; shot g8; alive "hashtag messages"; echo "LISTS DONE"
