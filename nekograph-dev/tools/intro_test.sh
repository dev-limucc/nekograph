# The first pages of the app: start page and login, light and dark, colours to the very edge. Pictures: shots/intro1..4.
. "$(dirname "$0")/home_lib.sh"
fresh; shot intro1; tap 'Start Messaging' 2; shot intro2; alive "light"; echo "login: $(texts 14)"
# the moon and the sun on the start page: the same two themes as the buttons inside the app
theme() { $ADB shell "su 0 grep -oE 'name=.theme.>[^<]+' /data/data/$P/shared_prefs/mainconfig.xml" </dev/null | tr -d '\r' | cut -d'>' -f2; }
fresh; for want in 'Dark Blue' Telegraph; do $ADB shell input tap 985 230 </dev/null; sleep 2; [ "$(theme | sed 's/\.attheme$//')" = "$want" ] && echo "ok: the start page changes to $want" || echo "FAIL the start page changes to $(theme) instead of $want"; done
$ADB shell cmd uimode night yes </dev/null >/dev/null; fresh; shot intro3; tap 'Start Messaging' 2; shot intro4; alive "dark"
$ADB shell cmd uimode night no </dev/null >/dev/null; crash; echo "INTRO DONE"
