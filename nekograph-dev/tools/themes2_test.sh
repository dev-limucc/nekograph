# LIMIT 400
# Nothing of ours breaks a theme: the files of Telegram's themes are whole, glass and title bars keep their look under them and can be read under made-up ones
# (a strong title bar, pure black, five colours only, a strong window), a page that is open while the theme changes looks as when it is opened again, and import,
# preview, delete and the two Material themes do what they should. The pages are measured inside the app (CareTest).
# usage: themes2_test.sh [official|accents|others] [page ...]: the pages in Telegram's themes, in these with another accent, or in all others that come with the app, instead of
# the made-up ones; only these pages: home chat menu chatmenu attach emoji dialog settings profile queue passcode. Pictures: shots/tc-<theme>-<page>.png
. "$(dirname "$0")/home_lib.sh"
export MSYS_NO_PATHCONV=1
night() { $ADB shell cmd uimode night $1 </dev/null >/dev/null; }
trap 'night no; $ADB shell cmd connectivity airplane-mode disable </dev/null' EXIT
kind=0; pages=; for a; do case $a in official) kind=1;; accents) kind=2;; others) kind=3;; *) pages="$pages $a";; esac; done
night no; fresh
bash tools/t.sh home tabs 24 >/dev/null; bash tools/t.sh files x 6 >/dev/null; bash tools/t.sh chat 880000001 30 >/dev/null; sleep 1; back
# the title of the list tells how the connection goes
offline
[ $kind = 0 ] && [ -z "$pages" ] && { proof care 0 40; proof care 1 60; proof care 2 40; }
n=3; for page in home chat menu chatmenu attach emoji dialog settings profile queue passcode; do
  case " ${pages:-$page} " in *" $page "*) echo "-- $page"; proof care $((kind * 100 + n)) $((40 + kind * 50));; esac; n=$((n + 1))
done
proof care 99 10
mkdir -p shots; $ADB pull /sdcard/Android/data/$P/files/care/. shots/ </dev/null 2>&1 | tail -1
echo "THEMES2 DONE"
