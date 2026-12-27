# What another alphabet makes longer: an edited message and an edited caption stay under the limit, a long token does not hold the app up, no name of a setting is cut off.
# Before that the tables of words, addresses and app names, between them the questions before links. Not logged in, nothing leaves the phone; the language pack is made up. Pictures: shots/uz21..uz23.
. "$(dirname "$0")/home_lib.sh"
said() { $ADB logcat -d -s NekoTest:V </dev/null | tr -d '\r' | grep -oE 'NekoTest: .*' | cut -c11-; }
t() { bash tools/t.sh "$@" | tr -d '\r' | sed 's/^I NekoTest: //'; }
# a part of Uzbek2Test says ok or FAIL for every claim and at its end that it is through
part() {
  local i; W=.2 bash tools/t.sh uzbek2 $1 ${2:-0} >/dev/null
  for i in $(seq 60); do said | grep -q "^$1 finished" && break; sleep .4; done
  said | grep -E '^(ok|FAIL)'; said | grep -q "^$1 finished" || echo "FAIL $1 does not come to its end"; alive "$1"
}
page() { $ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/$1" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; }

fresh; bash tools/t.sh home 24 >/dev/null; sleep 1
echo "- tables"; for p in words links texts; do t uzbek $p; done
r=$(t checks); has "$r" "wrong 0 links" "names of app files: my photos, greetings, Click with everyday words"; has "${r#*links}" "wrong 0" "addresses: the same bait, a login with a dot is no disguise"; alive "tables"
echo "- long texts"; part pasted
bash tools/t.sh chat 880000001 30 >/dev/null; sleep 1.8; part edit; shot uz21

echo "- questions before links"; bash tools/t.sh doors >/dev/null
for i in $(seq 40); do r=$(t asked | tail -1); case "$r" in *still*) sleep .6;; *) break;; esac; done
has "$r" "questions 10 wrong 0" "every way asks once, Recent actions too, and a long address is cut before an emoji"; alive "questions"
# only one: it closes the keyboard or the chat, a second one could leave the app
back

echo "- names of the settings"; W=2.5 bash tools/t.sh uzbek pack >/dev/null
for n in 0 1 2; do part names $n; done
W=1.5 bash tools/t.sh set uzbek_interface 1 >/dev/null; page link_check; shot uz22; back; page keep_deleted; shot uz23; alive "pages in Cyrillic"
echo "UZBEK2 DONE"
