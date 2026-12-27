# Made-up files in the main queue, the page of the queue and the list of queues. Pictures: shots/u1..u3.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh files x 6; sleep 1.5
bash tools/t.sh page qpage; sleep 2.5; shot u1; alive "queue page"; echo "queue: $(ui | grep -oE '(text|content-desc)="[^"]*\.(pdf|mp4|zip|mp3|apk)' | wc -l) files, $(texts 6)"
$ADB shell input swipe 420 1700 421 1700 800 </dev/null; sleep 1.2; shot u2; alive selecting; echo "selection: $(texts 10)"; back
bash tools/t.sh page queues; sleep 1.5; shot u3; alive queues; echo "queues: $(texts 10)"; echo "QUEUE DONE"
