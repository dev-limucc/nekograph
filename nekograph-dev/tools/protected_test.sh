# A chat that forbids saving: menu, copy, forward one message, selection. First switched off, then on. protected3_test.sh: only the messages are restricted, not the chat. Nothing leaves the phone. Pictures: shots/pr1, pr20, pr21, pr3.
. "$(dirname "$0")/home_lib.sh"; . tools/protected_lib.sh
whole=${WHOLE:-1}; media; bash tools/t.sh home 24; sleep 1
bash tools/t.sh set protected_saving 0; show $whole; msg 'Protected text 8' 1; shot pr1; t=$(texts 14); hasnt "$t" ",Copy," "off: no copy"; hasnt "$t" ",Forward," "off: no forward"; back; alive off
bash tools/t.sh set protected_saving 1; back; show $whole; alive opened; seen pr2$whole "the chat"
msg 'Protected text 8' 1; t=$(texts 14); has "$t" ",Copy," "copy"; has "$t" ",Forward," "forward"; echo "menu: $t"; tap 'Copy"' .8
msg 'Protected text 8' 1; tap 'Forward"' 1.5; pick pr3; [ "$(waiting)" = " [text Protected text 8]" ] && echo "ok: text forwarded" || echo "FAIL text forwarded: $(waiting)"; alive "text forwarded"
hold 'Protected text 8'; t=$(texts 12); has "$t" ",Copy," "selection: copy"; has "$t" "Forward," "selection: forward"; back
echo "PROTECTED DONE"
