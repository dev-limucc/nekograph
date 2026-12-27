# Our screens in the order of theirs_test.sh. Pictures: shots/oa..ok.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home; sleep 2; alive home
page() { bash tools/t.sh page $1; sleep 1.5; shot $2; alive $1; }
page neko oa; back; page forward ol; back; page dialogs ob; back; page chat oc; $ADB shell input swipe 540 1900 540 500 400 </dev/null; sleep 1; shot od; back
page bubbles oe; back; page ticks of; back; page queues og; back; page qpage oh; back
bash tools/t.sh chat -990003 30; sleep 2.5; shot oi
msg '[^"]*Short 30' 1; shot oj; echo "menu: $(texts 20)"; back
tap 'More options' 1; shot ok; echo "chat menu: $(texts 20)"; echo "OURS DONE"
