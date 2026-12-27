# General page: status circles, seconds, no calls. Pictures: shots/ge1..ge5.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24; sleep 2; shot ge1; alive "circles in the list"
bash tools/t.sh chat -990003 30; sleep 2; shot ge2; alive "circles in a chat"
bash tools/t.sh set time_seconds 1; bash tools/t.sh set status_dot 0; bash tools/t.sh set no_calls 1
start; bash tools/t.sh home 24; sleep 2; shot ge3; alive "no circles"
bash tools/t.sh chat -990003 30; sleep 2; shot ge4; echo "times: $(texts 12)"; alive "seconds"
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/general" -p app.nekograph.beta </dev/null >/dev/null; sleep 2; $ADB shell input swipe 540 1900 540 500 300 </dev/null; sleep 1; shot ge5; echo "page: $(texts 30)"
for k in time_seconds=0 status_dot=1 no_calls=0; do bash tools/t.sh set ${k%=*} ${k#*=}; done; echo "GENERAL DONE"
